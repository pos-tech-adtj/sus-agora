-- Quais especialidades cada unidade atende.
CREATE TABLE unidade_especialidade (
    unidade_id       uuid NOT NULL,
    especialidade_id uuid NOT NULL,

    CONSTRAINT pk_unidade_especialidade PRIMARY KEY (unidade_id, especialidade_id),
    CONSTRAINT fk_unidade_especialidade_unidade FOREIGN KEY (unidade_id) REFERENCES unidade (id) ON DELETE CASCADE,
    CONSTRAINT fk_unidade_especialidade_especialidade FOREIGN KEY (especialidade_id) REFERENCES especialidade (id)
);

-- A PK já cobre buscas por unidade; este índice cobre o filtro "unidades que atendem a especialidade X".
CREATE INDEX ix_unidade_especialidade_especialidade ON unidade_especialidade (especialidade_id);
