-- V2__criar_diretorio_usuarios.sql
-- Lookup global de email -> organizacao (usado no login)

CREATE TABLE IF NOT EXISTS usuario_diretorio (
    email           VARCHAR(255) PRIMARY KEY,
    organizacao_id  UUID         NOT NULL REFERENCES organizacoes(id) ON DELETE CASCADE,
    ativo           BOOLEAN      NOT NULL DEFAULT TRUE,
    criado_em       TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_usuario_diretorio_org ON usuario_diretorio (organizacao_id);
