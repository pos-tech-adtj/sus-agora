CREATE TABLE usuario
(
    id         UUID         NOT NULL,
    username   VARCHAR(100) NOT NULL,
    senha_hash VARCHAR(100) NOT NULL,
    perfil     VARCHAR(20)  NOT NULL,
    unidade_id UUID,
    ativo      BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT pk_usuario PRIMARY KEY (id),
    CONSTRAINT uk_usuario_username UNIQUE (username),
    CONSTRAINT ck_usuario_perfil CHECK (perfil IN ('OPERADOR', 'GESTOR')),
    CONSTRAINT ck_usuario_unidade CHECK (
        (perfil = 'OPERADOR' AND unidade_id IS NOT NULL)
        OR (perfil = 'GESTOR' AND unidade_id IS NULL)
    )
);

CREATE INDEX idx_usuario_ativo ON usuario (ativo);
