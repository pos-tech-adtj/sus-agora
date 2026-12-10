-- Database per service: um banco e um usuário dono por serviço.
--
-- Executado pelo entrypoint da imagem postgres somente na primeira subida (volume vazio).
-- Para reexecutar depois de mudar senhas: docker compose down -v
--
-- As senhas vêm do ambiente do container (docker-compose.yml, com override pelo .env),
-- nunca deste arquivo.
\getenv AUTH_DB_PASSWORD AUTH_DB_PASSWORD
\getenv UNIDADES_DB_PASSWORD UNIDADES_DB_PASSWORD
\getenv AGENDAMENTO_DB_PASSWORD AGENDAMENTO_DB_PASSWORD
\getenv LOTACAO_DB_PASSWORD LOTACAO_DB_PASSWORD

-- Usuários sem superuser, sem CREATEDB e sem CREATEROLE.
CREATE USER auth WITH PASSWORD :'AUTH_DB_PASSWORD' NOSUPERUSER NOCREATEDB NOCREATEROLE;
CREATE USER unidades WITH PASSWORD :'UNIDADES_DB_PASSWORD' NOSUPERUSER NOCREATEDB NOCREATEROLE;
CREATE USER agendamento WITH PASSWORD :'AGENDAMENTO_DB_PASSWORD' NOSUPERUSER NOCREATEDB NOCREATEROLE;
CREATE USER lotacao WITH PASSWORD :'LOTACAO_DB_PASSWORD' NOSUPERUSER NOCREATEDB NOCREATEROLE;

-- Cada banco pertence ao seu usuário. Por padrão, todo banco dá CONNECT a PUBLIC,
-- então a revogação abaixo é o que impede um serviço de abrir o banco de outro.
CREATE DATABASE auth OWNER auth;
CREATE DATABASE unidades OWNER unidades;
CREATE DATABASE agendamento OWNER agendamento;
CREATE DATABASE lotacao OWNER lotacao;

REVOKE ALL ON DATABASE auth FROM PUBLIC;
REVOKE ALL ON DATABASE unidades FROM PUBLIC;
REVOKE ALL ON DATABASE agendamento FROM PUBLIC;
REVOKE ALL ON DATABASE lotacao FROM PUBLIC;

-- Schema public: sem acesso para PUBLIC. O dono do banco continua com acesso total.
\connect auth
REVOKE ALL ON SCHEMA public FROM PUBLIC;

\connect unidades
REVOKE ALL ON SCHEMA public FROM PUBLIC;

\connect agendamento
REVOKE ALL ON SCHEMA public FROM PUBLIC;

\connect lotacao
REVOKE ALL ON SCHEMA public FROM PUBLIC;
