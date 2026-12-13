-- Unidade de saúde (UPA, UBS ou pronto-socorro), identificada pelo código CNES.
CREATE TABLE unidade (
    id              uuid          PRIMARY KEY DEFAULT gen_random_uuid(),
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
    status_operacao varchar(10)   NOT NULL DEFAULT 'ABERTA',
    funciona_24h    boolean       NOT NULL DEFAULT false,
    origem_dado     varchar(8)    NOT NULL DEFAULT 'MANUAL',
    created_at      timestamptz   NOT NULL DEFAULT now(),
    updated_at      timestamptz   NOT NULL DEFAULT now(),

    CONSTRAINT uk_unidade_codigo_cnes UNIQUE (codigo_cnes),
    CONSTRAINT ck_unidade_codigo_cnes CHECK (codigo_cnes ~ '^[0-9]{7}$'),
    CONSTRAINT ck_unidade_codigo_ibge CHECK (codigo_ibge ~ '^[0-9]{7}$'),
    CONSTRAINT ck_unidade_uf CHECK (uf ~ '^[A-Z]{2}$'),
    CONSTRAINT ck_unidade_cep CHECK (cep IS NULL OR cep ~ '^[0-9]{8}$'),
    CONSTRAINT ck_unidade_tipo CHECK (tipo IN ('UPA', 'UBS', 'PS')),
    -- Porte oficial do Ministério da Saúde: UPA de I a III, UBS de I a IV. Pronto-socorro não tem porte.
    CONSTRAINT ck_unidade_porte CHECK (
        (tipo = 'UPA' AND porte IN ('I', 'II', 'III'))
        OR (tipo = 'UBS' AND porte IN ('I', 'II', 'III', 'IV'))
        OR (tipo = 'PS' AND porte IS NULL)
    ),
    CONSTRAINT ck_unidade_latitude CHECK (latitude BETWEEN -90 AND 90),
    CONSTRAINT ck_unidade_longitude CHECK (longitude BETWEEN -180 AND 180),
    CONSTRAINT ck_unidade_status_operacao CHECK (status_operacao IN ('ABERTA', 'FECHADA', 'MANUTENCAO')),
    CONSTRAINT ck_unidade_origem_dado CHECK (origem_dado IN ('CNES', 'MANUAL', 'SIMULADO'))
);

-- Busca por proximidade (pré-filtro por faixa de latitude e longitude).
CREATE INDEX ix_unidade_latitude_longitude ON unidade (latitude, longitude);
-- Filtros da listagem.
CREATE INDEX ix_unidade_tipo_status_operacao ON unidade (tipo, status_operacao);
CREATE INDEX ix_unidade_codigo_ibge ON unidade (codigo_ibge);
