# SUS Agora

Projeto em construção para consultar o tempo de espera em unidades de saúde.

## Estrutura

```text
sus-agora/
├── pom.xml                  # POM pai e agregador Maven
├── docker-compose.yml       # Infra (PostgreSQL, RabbitMQ) e os 4 serviços
├── .env.example             # Modelo de credenciais de desenvolvimento
├── docker/postgres/init.sql # Cria um banco e um usuário por serviço
├── commons/                 # Biblioteca de código compartilhado (não é um serviço)
├── ms-auth/                 # Autenticação (porta 8084)
├── ms-unidades/             # Cadastro e consulta de unidades (porta 8081)
├── ms-agendamento/          # Fichas de atendimento (porta 8082)
└── ms-lotacao/              # Consulta de lotação e tempo de espera (porta 8083)
```

O `commons` não é um serviço: é um módulo Java que poderá ser declarado como dependência pelos serviços quando necessário.
Cada serviço tem seu `Dockerfile` (build multi-stage com Maven e JDK 21; runtime com JRE 21).

## Tecnologias e build

- Java 21 e Maven multi-módulo.
- Spring Boot 4.2.0 e springdoc-openapi 3.2.1.
- PostgreSQL 16 e RabbitMQ 3 (management), sobem via Docker Compose.

Na raiz, com Java 21 e Maven instalados:

```bash
mvn clean install
```

O workflow de CI executa `mvn -B -ntp --fail-at-end clean verify` na raiz para testar e empacotar os módulos. Ele também depende da configuração de banco para os testes de inicialização.

## Subindo com Docker Compose

```bash
docker compose up --build     # sobe a infra e os 4 serviços
```

Copie `cp .env.example .env` e preencha `AUTH_JWT_SECRET` com uma chave própria gerada por `openssl rand -base64 32`. Preencha também `DEMO_GESTOR_PASSWORD` e `DEMO_OPERADOR_PASSWORD` com senhas de pelo menos 12 caracteres. O segredo JWT é compartilhado entre os quatro serviços.

| Serviço | Porta | Swagger UI | Health |
|---|---|---|---|
| ms-unidades | 8081 | http://localhost:8081/swagger-ui.html | http://localhost:8081/actuator/health |
| ms-agendamento | 8082 | http://localhost:8082/swagger-ui.html | http://localhost:8082/actuator/health |
| ms-lotacao | 8083 | http://localhost:8083/swagger-ui.html | http://localhost:8083/actuator/health |
| ms-auth | 8084 | http://localhost:8084/swagger-ui.html | http://localhost:8084/actuator/health |

Painel do RabbitMQ: http://localhost:15672 (usuário e senha `RABBITMQ_USERNAME` e `RABBITMQ_PASSWORD` do `.env`).

As portas ficam publicadas apenas em `127.0.0.1`. Os serviços só sobem depois que PostgreSQL e RabbitMQ estão saudáveis (`depends_on` com `service_healthy`).

### Variáveis de ambiente

| Variável | Serviços | Padrão | Observação |
|---|---|---|---|
| `<SERVIÇO>_DB_URL` | todos | `jdbc:postgresql://localhost:5432/<banco>` | No compose aponta para o host `postgres` |
| `<SERVIÇO>_DB_USERNAME` | todos | nome do serviço | Usuário do banco |
| `<SERVIÇO>_DB_PASSWORD` | todos | **sem padrão** | Obrigatória |
| `RABBITMQ_HOST` / `RABBITMQ_PORT` | unidades, agendamento, lotação | `localhost` / `5672` | No compose, `rabbitmq` |
| `RABBITMQ_USERNAME` / `RABBITMQ_PASSWORD` | unidades, agendamento, lotação | **sem padrão** | Obrigatórias |
| `SPRING_PROFILES_ACTIVE` | containers | `dev` | Perfil `dev` ativado no compose |
| `AUTH_JWT_SECRET` | todos | **sem padrão** | Chave HS256 em Base64, com pelo menos 32 bytes decodificados |
| `DEMO_GESTOR_PASSWORD` | ms-auth | **sem padrão** | Obrigatória em `dev`; mínimo de 12 caracteres |
| `DEMO_OPERADOR_PASSWORD` | ms-auth | **sem padrão** | Obrigatória em `dev`; mínimo de 12 caracteres |

O compose traz valores padrão de desenvolvimento para as credenciais de infraestrutura, iguais aos de `.env.example`. Eles servem só para o ambiente local; em qualquer outro ambiente, defina as variáveis reais. O `.env` sobrescreve esses padrões e é ignorado pelo Git. O segredo JWT e as senhas dos usuários demo não possuem valor padrão no compose.

### Perfis

- **`dev`**: ativado nos containers. É onde entram os seeds da demo.
- **`test`**: usado pelos testes. A infraestrutura vem do Testcontainers (`@ServiceConnection`).

## Organização do código

Pacote base de cada serviço: `br.gov.sus.agora.<servico>` (`auth`, `unidades`, `agendamento`, `lotacao`).

| Pacote | Conteúdo |
|---|---|
| `api` | Controllers REST |
| `application` | Serviços de aplicação (casos de uso) |
| `domain` | Entidades, regras de negócio e máquinas de estado |
| `infra` | Repositórios JPA, mensageria e integrações |

O `commons` (`br.gov.sus.agora.commons`) contém:

- `erro`: `GlobalExceptionHandler` e exceções de negócio. Todas as respostas de erro saem como ProblemDetail (RFC 7807).
- `configuracao`: bean `Clock` em UTC, injetável em qualquer regra de tempo.
- `seguranca`: cadeia compartilhada de validação local de JWT e autorização.
- `constantes`: prefixo `/api/v1`, base dos tipos de erro e perfis (`OPERADOR`, `GESTOR`).

Os beans do `commons` são registrados por autoconfiguração. Um serviço sobrescreve qualquer um deles declarando um bean do mesmo tipo.

### Erros

| Situação | Status | Exceção |
|---|---|---|
| Recurso inexistente | 404 | `RecursoNaoEncontradoException` |
| Duplicidade ou transição inválida | 409 | `ConflitoException` |
| Regra de negócio violada | 422 | `RegraNegocioException` |
| Requisição malformada ou inválida | 400 | tratado pelo Spring MVC (Bean Validation) |
| Não autenticado | 401 | `AuthenticationException` |
| Sem permissão | 403 | `AccessDeniedException` |
| Erro inesperado | 500 | mensagem genérica; o detalhe vai para o log |

O campo `type` segue `https://sus-agora/erros/<slug>`, por exemplo `https://sus-agora/erros/regra-negocio`.

## Documentação

As informações abaixo são uma visão inicial; a implementação e as decisões da equipe ainda serão detalhadas.

### Arquitetura

- `ms-auth`: autenticação e emissão de tokens.
- `ms-unidades`: escrita e consulta de unidades.
- `ms-agendamento`: gestão de fichas de atendimento.
- `ms-lotacao`: modelo de leitura para consultas de lotação e tempo de espera.
- `commons`: código compartilhado, sem execução independente.

A proposta é usar um banco por serviço. `ms-unidades` e `ms-agendamento` publicarão eventos no RabbitMQ; `ms-lotacao` os consumirá para atualizar seu modelo de leitura, com consistência eventual. Não há API Gateway ou cache no MVP planejado.

### Modelo de dados

O modelo inicial está sujeito às decisões da equipe e à implementação das migrations:

- Autenticação: usuários e seus perfis.
- Unidades: unidades de saúde e suas especialidades.
- Agendamento: fichas de atendimento e seus estados.
- Lotação: modelo de leitura de unidades e fichas usado para calcular o tempo de espera.

Cada serviço terá seu próprio banco. O detalhamento de entidades, relacionamentos e campos será acrescentado conforme os respectivos cards forem implementados.

#### Banco `unidades` (ms-unidades)

Migrations em `ms-unidades/src/main/resources/db/migration` (Flyway).

```mermaid
erDiagram
    UNIDADE ||--o{ UNIDADE_HORARIO : "funciona em"
    UNIDADE ||--o{ UNIDADE_ESPECIALIDADE : "atende"
    ESPECIALIDADE ||--o{ UNIDADE_ESPECIALIDADE : "atendida em"

    UNIDADE {
        uuid id PK
        varchar codigo_cnes UK "7 digitos"
        varchar nome
        varchar tipo "UPA | UBS | PS"
        varchar porte "UPA: I a III | UBS: I a V | PS: nulo"
        varchar logradouro
        varchar numero
        varchar bairro
        varchar municipio
        varchar codigo_ibge "7 digitos"
        varchar uf "2 letras"
        varchar cep "8 digitos"
        numeric latitude
        numeric longitude
        varchar telefone
        varchar status_operacao "ABERTA | FECHADA | MANUTENCAO"
        boolean funciona_24h
        varchar origem_dado "CNES | MANUAL | SIMULADO"
        timestamptz created_at
        timestamptz updated_at
    }

    UNIDADE_HORARIO {
        uuid id PK
        uuid unidade_id FK
        smallint dia_semana "1=seg ... 7=dom"
        time abre
        time fecha
    }

    ESPECIALIDADE {
        uuid id PK
        varchar codigo UK "ex.: PEDIATRIA"
        varchar nome
        boolean ativa
    }

    UNIDADE_ESPECIALIDADE {
        uuid unidade_id PK, FK
        uuid especialidade_id PK, FK
    }
```

- O banco valida formatos (CNES, IBGE, UF, CEP), coordenadas e a combinação de tipo e porte.
- Unidades 24 h usam `funciona_24h` e não precisam de horários. O fechamento precisa ser depois da abertura: turno que vira a noite não é suportado.
- Remover uma unidade remove seus horários e vínculos com especialidades. Especialidades em uso não podem ser removidas.
- Índices: `unidade(latitude, longitude)`, `unidade(tipo, status_operacao)`, `unidade(codigo_ibge)` e `unidade_especialidade(especialidade_id)`.

### API

As APIs usam endpoints REST com prefixo `/api/v1` e documentação OpenAPI/Swagger em cada serviço. O `ms-auth` já disponibiliza `POST /api/v1/auth/login`; os demais contratos serão documentados conforme os próximos cards forem implementados.
As permissões disponíveis e pendentes estão descritas em [docs/seguranca.md](docs/seguranca.md).

## Contribuição

- Crie branches no formato `<tipo>/<código-Jira>`, usando `feature`, `refactor` ou `fix` como tipo. Exemplo: `feature/TC-185`.
- Use mensagens de commit no formato `<código-Jira> <explicação>`, por exemplo `TC-185 Cria estrutura inicial do projeto`.
- Abra um pull request usando o template e solicite a revisão de outro membro antes de integrar à `main`.


## Autenticação (ms-auth)

O `ms-auth` atende na porta `8084` e usa o banco PostgreSQL `auth`, separado dos bancos dos demais serviços. A tabela `usuario` é criada pela migration `V1__usuario.sql`; `unidade_id` é uma referência lógica ao `ms-unidades` (não há chave estrangeira entre bancos).

### Login

`POST http://localhost:8084/api/v1/auth/login`

Requisição:

```json
{
  "username": "operador.upa-21-junho",
  "senha": "<valor de DEMO_OPERADOR_PASSWORD>"
}
```

Resposta: `accessToken`, `expiresIn` (1800 segundos), `perfil` (`OPERADOR` ou `GESTOR`) e `unidadeId`. O token usa HS256 e contém `sub`, `perfil`, `unidadeId` e `exp`. Senha incorreta e usuário inativo retornam HTTP 401 em `ProblemDetail`, sem diferenciar os motivos.

### Usuários demonstrativos

No profile `dev`, o Flyway cria um gestor e um operador para cada unidade da demo. As senhas são lidas de `DEMO_GESTOR_PASSWORD` e `DEMO_OPERADOR_PASSWORD`, codificadas com BCrypt e nunca armazenadas em texto puro no banco. Os valores devem ter pelo menos 12 caracteres e ser configurados no `.env`.

| Perfil | Username | Unidade |
|---|---|---|
| GESTOR | `gestor.demo` | Global |
| OPERADOR | `operador.upa-21-junho` | UPA III 21 de Junho |
| OPERADOR | `operador.upa-jardim-peri` | UPA III Jardim Peri |
| OPERADOR | `operador.ubs-vila-santana` | UBS Vila Santana |
| OPERADOR | `operador.ubs-vila-pirituba` | UBS Vila Pirituba |

Os UUIDs de unidade são estáveis e iguais nos seeds de `ms-unidades` e `ms-auth`. O seed de usuários só é executado em `dev`; a migration não é reaplicada quando as variáveis de senha mudam. Portanto, alterar as variáveis depois da primeira execução não troca automaticamente os hashes já gravados no banco.

### Segredo JWT

`AUTH_JWT_SECRET` deve ser uma string Base64 que, após decodificada, tenha no mínimo 32 bytes. Para gerar uma chave própria, use `openssl rand -base64 32` e configure-a no `.env`/ambiente de todos os serviços. Nunca versione o segredo. Chaves anteriormente expostas devem ser consideradas comprometidas e substituídas; a remoção de arquivos atuais não apaga o histórico Git.

### Executar pelo IntelliJ IDEA (Windows)

1. Abra a pasta raiz `Git` como projeto Maven e aguarde a sincronização dos módulos.
2. Suba o PostgreSQL: `docker compose up -d postgres`. Na primeira inicialização, o `init.sql` cria o banco `auth` e o usuário de conexão.
3. Crie uma configuração **Spring Boot** para `br.gov.sus.agora.auth.MsAuthApplication`, com módulo `ms-auth`.
4. Defina `SPRING_PROFILES_ACTIVE=dev` e as variáveis `AUTH_DB_URL=jdbc:postgresql://localhost:5432/auth`, `AUTH_DB_USERNAME=auth`, `AUTH_DB_PASSWORD=auth-dev` e `AUTH_JWT_SECRET` com uma chave gerada localmente. Defina também `DEMO_GESTOR_PASSWORD` e `DEMO_OPERADOR_PASSWORD`.
5. Execute a configuração. O serviço ficará disponível em `http://localhost:8084`; o Swagger ficará em `http://localhost:8084/swagger-ui.html`.

Para testar no Postman, use `POST /api/v1/auth/login` com o JSON de exemplo da seção Login.

### Testes

Na raiz do repositório, com Java 21, execute no Windows PowerShell:

```powershell
.\ms-auth\mvnw.cmd -f pom.xml -pl ms-auth -am clean test
```

No Linux/WSL, execute `bash ms-auth/mvnw -f pom.xml -pl ms-auth -am clean test`. Os testes de integração usam Testcontainers e precisam de Docker em execução. Cobrem login de operador e gestor, assinatura/claims do token, senha incorreta e usuário inativo.

## Seed CNES e réplica de unidades

O recorte de demonstração utiliza UPAs e UBSs reais do município de São Paulo. Consulte [docs/seed-cnes-sao-paulo.md](docs/seed-cnes-sao-paulo.md) para os códigos CNES, critérios usados para porte das UBS, especialidades vinculadas, migrations, usuários demonstrativos e contrato de eventos RabbitMQ entre `ms-unidades` e `ms-lotacao`.
