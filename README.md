# SUS Agora

Projeto em construção para consultar o tempo de espera em unidades de saúde.

## Estrutura

```text
sus-agora/
├── pom.xml             # POM pai e agregador Maven
├── commons/            # Biblioteca para código compartilhado
├── ms-auth/            # Autenticação
├── ms-unidades/        # Cadastro e consulta de unidades
├── ms-agendamento/     # Fichas de atendimento
└── ms-lotacao/         # Consulta de lotação e tempo de espera
```

O `commons` não é um serviço: é um módulo Java que poderá ser declarado como dependência pelos serviços quando necessário.

## Tecnologias e build

- Java 21 e Maven multi-módulo.
- Spring Boot 4.2.0 e springdoc-openapi 3.2.1.
- PostgreSQL e RabbitMQ previstos para a infraestrutura local.

Na raiz, usando Java 21 e Maven instalado:

```bash
mvn clean install
```

Alternativamente, use o wrapper existente: `./ms-auth/mvnw -f pom.xml clean install`. Os testes de inicialização dos serviços com JPA/Flyway precisam de um banco configurado; a infraestrutura local e os perfis serão definidos nos próximos cards.

## Documentação

As informações abaixo são uma visão inicial; a implementação e as decisões da equipe ainda serão detalhadas.

### Arquitetura

- `ms-auth`: autenticação e emissão de tokens.
- `ms-unidades`: escrita e consulta de unidades.
- `ms-agendamento`: gestão de fichas de atendimento.
- `ms-lotacao`: modelo de leitura para consultas de lotação e tempo de espera.
- `commons`: código compartilhado, sem execução independente.

A proposta é usar um banco por serviço. `ms-unidades` e `ms-agendamento` publicarão eventos no RabbitMQ; `ms-lotacao` os consumirá para atualizar seu modelo de leitura, com consistência eventual. Não há API Gateway ou cache no MVP planejado.

As portas previstas são 8081 para unidades, 8082 para agendamento, 8083 para lotação e 8084 para autenticação. Elas ainda precisam ser configuradas nos serviços.

### Modelo de dados

O modelo inicial está sujeito às decisões da equipe e à implementação das migrations:

- Autenticação: usuários e seus perfis.
- Unidades: unidades de saúde e suas especialidades.
- Agendamento: fichas de atendimento e seus estados.
- Lotação: modelo de leitura de unidades e fichas usado para calcular o tempo de espera.

Cada serviço terá seu próprio banco. O detalhamento de entidades, relacionamentos e campos será acrescentado conforme os respectivos cards forem implementados.

### API

A API ainda está em construção. Estão previstos endpoints REST com prefixo `/api/v1` e documentação OpenAPI/Swagger em cada serviço.

As rotas, contratos, autenticação e exemplos serão documentados quando implementados. A configuração de segurança e a liberação das rotas públicas também serão definidas nos próximos cards.

## Contribuição

- Crie branches no formato `<tipo>/<código-Jira>`, usando `feature`, `refactor` ou `fix` como tipo. Exemplo: `feature/TC-185`.
- Use mensagens de commit no formato `<código-Jira> <explicação>`, por exemplo `TC-185 Cria estrutura inicial do projeto`.
- Abra um pull request usando o template e solicite a revisão de outro membro antes de integrar à `main`.
