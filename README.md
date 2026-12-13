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

Não é preciso criar `.env`: sem ele, o compose usa os valores de desenvolvimento. Para sobrescrevê-los, copie `cp .env.example .env` e edite.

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

O compose traz valores padrão de desenvolvimento (`${VAR:-valor}`), iguais aos de `.env.example`. Eles servem só para o ambiente local; em qualquer outro ambiente, defina as variáveis reais. O `.env` sobrescreve esses padrões e é ignorado pelo Git. Os serviços não têm senha padrão: a execução fora do compose exige as variáveis exportadas.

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
- `seguranca`: cadeia de segurança base (ver abaixo).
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
        varchar porte "UPA: I a III | UBS: I a IV | PS: nulo"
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

A API ainda está em construção. Estão previstos endpoints REST com prefixo `/api/v1` e documentação OpenAPI/Swagger em cada serviço.

As rotas, contratos, autenticação e exemplos serão documentados quando implementados. A configuração de segurança e a liberação das rotas públicas também serão definidas nos próximos cards.

## Contribuição

- Crie branches no formato `<tipo>/<código-Jira>`, usando `feature`, `refactor` ou `fix` como tipo. Exemplo: `feature/TC-185`.
- Use mensagens de commit no formato `<código-Jira> <explicação>`, por exemplo `TC-185 Cria estrutura inicial do projeto`.
- Abra um pull request usando o template e solicite a revisão de outro membro antes de integrar à `main`.
