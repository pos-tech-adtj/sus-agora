-- O contrato v1 de UnidadeEvento publica somente os campos funcionais definidos em docs/eventos.md.
ALTER TABLE unidade_replica ALTER COLUMN logradouro DROP NOT NULL;
ALTER TABLE unidade_replica ALTER COLUMN codigo_ibge DROP NOT NULL;
ALTER TABLE unidade_replica ALTER COLUMN origem_dado DROP NOT NULL;
ALTER TABLE unidade_replica ALTER COLUMN unidade_criada_em DROP NOT NULL;
ALTER TABLE unidade_replica ALTER COLUMN unidade_atualizada_em DROP NOT NULL;
ALTER TABLE unidade_replica_especialidade ALTER COLUMN nome DROP NOT NULL;
