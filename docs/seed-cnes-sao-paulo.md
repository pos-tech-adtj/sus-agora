# Seed CNES da demonstração — São Paulo/SP

O conjunto de demonstração usa quatro estabelecimentos reais do município de São Paulo (código IBGE `3550308`):

| Estabelecimento | CNES | Tipo | Porte persistido | Endereço | Latitude / longitude |
|---|---:|---|---|---|---|
| UPA III 21 de Junho | `2029189` | UPA | III | Av. João Paulo I, 421 — Freguesia do Ó, CEP 02738-000 | `-23.473575, -46.683729` |
| UPA III Jardim Peri | `6148344` | UPA | III | Rua Afonso Lopes Vieira, 35 — Vila Dionísia, CEP 02671-100 | `-23.467110, -46.667430` |
| UBS Vila Santana | `4050215` | UBS | III* | Rua Vitor José de Castro, 084 — Vila Santana, CEP 08240-300 | `-23.525480, -46.445930` |
| UBS Vila Pirituba | `2789183` | UBS | II* | Rua Ribeirão Vermelho, 501 — Vila Pirituba, CEP 05170-000 | `-23.482526, -46.749559` |

As fichas consultadas exibem nome, CNES, endereço e coordenadas das unidades. As coordenadas foram armazenadas com seis casas decimais, conforme a precisão da coluna `numeric(9,6)` do banco. O status `ABERTA` e o uso de `funciona_24h` são valores iniciais de demonstração; não são uma consulta de operação em tempo real.

`*` O porte das UBSs é derivado dos quantitativos de equipes de Saúde da Família (eSF) e Saúde Bucal (eSB) publicados para os estabelecimentos: Vila Santana (5 eSF / 3 eSB) foi classificada como Porte III; Vila Pirituba (8 eSF / 2 eSB), como Porte II. A classificação aplica os quantitativos mínimos descritos na Portaria GM/MS nº 6.185/2024. É uma classificação demonstrativa derivada da composição de equipes, não um campo textual de porte diretamente extraído da ficha CNES nem uma avaliação da capacidade física da unidade.

As fichas CNES também informam os horários das UBSs: Vila Santana, segunda a sexta das 07:00 às 19:00; Vila Pirituba, segunda a sexta das 06:00 às 19:00. As UPAs constam como “Sempre aberto”.

As especialidades são um conjunto demonstrativo de vínculos com ocupações/serviços do CNES. UPA 21 de Junho: clínico, pediatra, cirurgião geral, ortopedista/traumatologista e psiquiatra. UPA Jardim Peri: essas ocupações e também generalistas. UBS Vila Santana: ginecologista/obstetra, médico da Estratégia de Saúde da Família, clínico, pediatra e serviço de Saúde Bucal. UBS Vila Pirituba: generalista, médico da Estratégia de Saúde da Família e Saúde Bucal. Não representam uma lista completa ou uma garantia de agenda disponível em tempo real.

## Migrations e idempotência

- `ms-unidades/src/main/resources/db/migration/V5__permit_porte_ubs_v.sql`: atualiza a constraint para permitir UBS Porte V, conforme a classificação nacional vigente.
- `ms-unidades/src/main/resources/db/migration/V6__seed_especialidade.sql`: inclui as especialidades de referência usadas pelo serviço.
- `ms-unidades/src/main/resources/db/devmigration/V7__seed_unidades_sao_paulo.sql`: inclui especialidades, unidades e vínculos com `ON CONFLICT DO NOTHING`. A migration valida os UUIDs estáveis compartilhados com `ms-auth`; se um CNES preexistente tiver UUID diferente, interrompe a inicialização com mensagem explícita.
- `ms-auth/src/main/java/db/devmigration/V2__SeedUsuariosDemonstracao.java`: gera hashes BCrypt a partir de variáveis de ambiente e inclui um gestor e quatro operadores, todos associados aos UUIDs estáveis das unidades.
- `ms-lotacao/src/main/resources/db/migration/V1__unidade_replica.sql` cria o read model que recebe a réplica por RabbitMQ.
- As migrations das localizações adicionais `db/devmigration` só são carregadas quando `SPRING_PROFILES_ACTIVE=dev`.

## Usuários demonstrativos

| Perfil | Username | Unidade |
|---|---|---|
| GESTOR | `gestor.demo` | Global (`unidade_id` nulo) |
| OPERADOR | `operador.upa-21-junho` | UPA III 21 de Junho |
| OPERADOR | `operador.upa-jardim-peri` | UPA III Jardim Peri |
| OPERADOR | `operador.ubs-vila-santana` | UBS Vila Santana |
| OPERADOR | `operador.ubs-vila-pirituba` | UBS Vila Pirituba |

As senhas vêm de `DEMO_GESTOR_PASSWORD` e `DEMO_OPERADOR_PASSWORD`, nunca do repositório. A senha dos quatro operadores é a mesma variável de demonstração; use valores fortes e exclusivos do ambiente local. Docker Compose lê essas variáveis do `.env`; ao executar pelo IntelliJ, configure-as diretamente na seção **Environment variables** da Run Configuration, pois o IntelliJ não carrega `.env` automaticamente.

Flyway executa cada migration apenas uma vez. Alterar as variáveis depois que a V2 foi aplicada não troca as senhas existentes. Para refazer a base local, use `docker compose down -v` (isso apaga os dados locais dos bancos) e suba novamente com `docker compose up --build`.

## Mensageria

O `ms-unidades` declara o exchange durável `sus-agora.eventos`, a routing key `unidade.criada` e a fila durável `sus-agora.lotacao.unidade-criada`. No profile `dev`, o `CommandLineRunner` publica todas as unidades já existentes depois das migrations. O `ms-lotacao` consome o evento e faz upsert de unidade, especialidades e horários. A publicação é repetida a cada inicialização `dev`; o consumidor é idempotente.

## Fontes consultadas

- Portal CNES/DATASUS: https://cnes.datasus.gov.br/
- Base legal do porte das UBSs: Portaria GM/MS nº 6.185/2024, texto oficial na BVS do Ministério da Saúde: https://bvsms.saude.gov.br/bvs/saudelegis/gm/2024/prt6185_23_12_2024.html
- CNES oficial — UPA III 21 de Junho, CNES 2029189: https://cnes2.datasus.gov.br/Mod_Conjunto.asp?VCo_Unidade=3550302029189
- CNES oficial — UPA III Jardim Peri, CNES 6148344: https://cnes2.datasus.gov.br/Mod_Ambulatorial.asp?VCo_Unidade=3550306148344
- CNES oficial — UBS Vila Santana, CNES 4050215: https://cnes2.datasus.gov.br/Mod_Conjunto.asp?VCo_Unidade=3550304050215
- CNES oficial — UBS Vila Pirituba, CNES 2789183: https://cnes2.datasus.gov.br/Mod_Ambulatorial.asp?VCo_Unidade=3550302789183
- CNES — equipes ESF e ESB da UBS Vila Pirituba: https://cnes2.datasus.gov.br/Mod_Equipes.asp?VCo_Unidade=3550302789183
- CNES — equipes ESB da UBS Vila Santana: https://cnes2.datasus.gov.br/Mod_Status_Carga_Equipes.asp?nom_arq=CNES3550300210202320201020234530.BCK
- Complemento das ocupações/serviços listados por CNES: https://bula.com.br/estabelecimento/upa-iii-21-de-junho-2029189
- Complemento das ocupações/serviços UPA Jardim Peri: https://td.med.br/estabelecimento/upa-iii-jardim-peri-6148344
- Complemento das ocupações/serviços UBS Vila Santana: https://bula.com.br/estabelecimento/ubs-vila-santana-4050215
- Complemento das ocupações/serviços UBS Vila Pirituba: https://bula.com.br/estabelecimento/ubs-vila-pirituba-2789183
- Consulta oficial dos critérios de porte: Portaria GM/MS nº 6.185, de 20 de dezembro de 2024.
