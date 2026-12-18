-- Modelo de leitura das unidades replicadas pelo evento unidade.criada.
CREATE TABLE unidade_replica (
    id              uuid          PRIMARY KEY,
    codigo_cnes     varchar(7)    NOT NULL,
    nome            varchar(150)  NOT NULL,
    tipo            varchar(3)    NOT NULL,
    porte           varchar(3),
    logradouro      varchar(150)  NOT NULL,
    numero          varchar(10),
    bairro          varchar(80),
    municipio       varchar(80)   NOT NULL,
    codigo_ibge     varchar(7)    NOT NULL,
    uf              varchar(2)    NOT NULL,
    cep             varchar(8),
    latitude        numeric(9, 6) NOT NULL,
    longitude       numeric(9, 6) NOT NULL,
    telefone        varchar(20),
    status_operacao varchar(10)   NOT NULL,
    funciona_24h    boolean       NOT NULL,
    origem_dado     varchar(8)    NOT NULL,
    unidade_criada_em timestamptz NOT NULL,
    unidade_atualizada_em timestamptz NOT NULL,
    recebido_em     timestamptz   NOT NULL DEFAULT now(),

    CONSTRAINT uk_unidade_replica_codigo_cnes UNIQUE (codigo_cnes),
    CONSTRAINT ck_unidade_replica_tipo CHECK (tipo IN ('UPA', 'UBS', 'PS')),
    CONSTRAINT ck_unidade_replica_latitude CHECK (latitude BETWEEN -90 AND 90),
    CONSTRAINT ck_unidade_replica_longitude CHECK (longitude BETWEEN -180 AND 180)
);

CREATE TABLE unidade_replica_especialidade (
    unidade_id uuid NOT NULL REFERENCES unidade_replica (id) ON DELETE CASCADE,
    codigo     varchar(40) NOT NULL,
    nome       varchar(100) NOT NULL,
    PRIMARY KEY (unidade_id, codigo)
);

CREATE TABLE unidade_replica_horario (
    unidade_id uuid NOT NULL REFERENCES unidade_replica (id) ON DELETE CASCADE,
    dia_semana smallint NOT NULL,
    abre       time NOT NULL,
    fecha      time NOT NULL,
    PRIMARY KEY (unidade_id, dia_semana, abre),
    CONSTRAINT ck_unidade_replica_horario_dia CHECK (dia_semana BETWEEN 1 AND 7),
    CONSTRAINT ck_unidade_replica_horario_intervalo CHECK (fecha > abre)
);

CREATE INDEX ix_unidade_replica_tipo_status ON unidade_replica (tipo, status_operacao);
CREATE INDEX ix_unidade_replica_codigo_ibge ON unidade_replica (codigo_ibge);
