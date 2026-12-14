-- Especialidades atendidas. Servem só como filtro na consulta, não entram no cálculo de espera.
CREATE TABLE especialidade (
    id     uuid         PRIMARY KEY DEFAULT gen_random_uuid(),
    codigo varchar(40)  NOT NULL,
    nome   varchar(100) NOT NULL,
    ativa  boolean      NOT NULL DEFAULT true,

    CONSTRAINT uk_especialidade_codigo UNIQUE (codigo),
    CONSTRAINT ck_especialidade_codigo CHECK (codigo ~ '^[A-Z][A-Z0-9_]*$')
);
