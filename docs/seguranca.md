# Segurança e permissões

Cada serviço valida localmente tokens HS256 emitidos pelo `ms-auth`, sem consultar outro serviço. Todos usam a variável obrigatória `AUTH_JWT_SECRET`, uma chave Base64 com pelo menos 32 bytes decodificados. Gere uma chave com `openssl rand -base64 32`, configure-a no ambiente ou no `.env` ignorado pelo Git e use a mesma chave nos quatro serviços. Não registre tokens, senhas ou cabeçalhos de autorização nos logs.

O token precisa de assinatura válida, expiração e perfil `OPERADOR` ou `GESTOR`. Para `OPERADOR`, `unidadeId` deve ser um UUID válido; para `GESTOR`, pode ser nulo. O perfil é convertido em `ROLE_OPERADOR` ou `ROLE_GESTOR`. O código de negócio pode obter a claim autenticada pelo `Jwt` associado à autenticação; nunca deve confiar no `unidadeId` informado pelo cliente para autorizar uma operação.

## Matriz de permissões

Esta matriz distingue as regras já configuradas das regras previstas para os endpoints que ainda serão criados. Apenas o login é um endpoint de negócio atualmente existente; os dez contratos do MVP ainda não estão definidos neste repositório.

| Operação | Anônimo | OPERADOR | GESTOR | Situação |
|---|---|---|---|---|
| `POST /api/v1/auth/login` | Permitido | Permitido | Permitido | Implementado |
| GET em `/api/v1/unidades` e caminhos filhos | Permitido | Permitido | Permitido | Regra configurada; endpoints pendentes |
| GET em `/api/v1/lotacao` e caminhos filhos | Permitido | Permitido | Permitido | Regra configurada; endpoints pendentes |
| Cadastro e atualização de unidades | Não | Não | Permitido | Regra de perfil pendente nos endpoints |
| Criar, alterar e consultar fichas | Não | Somente própria unidade | Consulta de qualquer unidade | Endpoints e isolamento pendentes |
| Demais requisições | Não | Token exigido | Token exigido | Autenticação configurada; permissões específicas pendentes |

As demais operações de fichas para GESTOR e os caminhos e métodos exatos ainda precisam ser definidos. Não presumir que a autenticação genérica implemente a autorização das regras pendentes.

## Implementação dos endpoints futuros

Ativar `@PreAuthorize` nos métodos de unidades e fichas conforme a matriz acordada. Além da role, aplicar o isolamento da unidade no serviço e nas consultas ao banco: o `OPERADOR` só pode criar, alterar e visualizar fichas da unidade autenticada, inclusive ao consultar por identificador ou listar. O `GESTOR` pode consultar fichas de qualquer unidade e cadastrar ou atualizar unidades. Não receber uma unidade fornecida pelo cliente como prova de autorização.

Ao definir os dez endpoints reais, completar a matriz e testar cada endpoint protegido com token ausente ou expirado (401) e perfil sem permissão (403), bem como as rotas públicas sem token. Testar acesso, listagem, criação e alteração entre duas unidades diferentes e as consultas do gestor. Até esses testes existirem, o isolamento entre unidades não está comprovado.

Erros de autenticação e autorização retornam `application/problem+json` com status 401 e 403, respectivamente, sem incluir token ou detalhes internos.
