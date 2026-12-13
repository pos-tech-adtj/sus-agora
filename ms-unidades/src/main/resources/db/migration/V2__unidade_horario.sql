-- Horário de funcionamento por dia da semana. Unidades 24 h usam funciona_24h e não precisam de linhas aqui.
CREATE TABLE unidade_horario (
    id         uuid     PRIMARY KEY DEFAULT gen_random_uuid(),
    unidade_id uuid     NOT NULL,
    dia_semana smallint NOT NULL,
    abre       time     NOT NULL,
    fecha      time     NOT NULL,

    CONSTRAINT fk_unidade_horario_unidade FOREIGN KEY (unidade_id) REFERENCES unidade (id) ON DELETE CASCADE,
    -- ISO 8601: 1 = segunda-feira ... 7 = domingo.
    CONSTRAINT ck_unidade_horario_dia_semana CHECK (dia_semana BETWEEN 1 AND 7),
    -- Turno que vira a noite não é suportado: use funciona_24h.
    CONSTRAINT ck_unidade_horario_intervalo CHECK (fecha > abre),
    CONSTRAINT uk_unidade_horario_turno UNIQUE (unidade_id, dia_semana, abre)
);
