-- V1__criar_organizacoes.sql
-- Schema master: cadastro de organizacoes (tenants)

CREATE TABLE IF NOT EXISTS organizacoes (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    nome          VARCHAR(255) NOT NULL,
    slug          VARCHAR(63)  NOT NULL UNIQUE,
    schema_name   VARCHAR(80)  NOT NULL UNIQUE,
    plano         VARCHAR(32)  NOT NULL DEFAULT 'BASICO',
    ativo         BOOLEAN      NOT NULL DEFAULT TRUE,
    criado_em     TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_slug_format CHECK (slug ~ '^[a-z0-9][a-z0-9-]{1,62}$')
);

CREATE INDEX IF NOT EXISTS idx_organizacoes_slug  ON organizacoes (slug);
CREATE INDEX IF NOT EXISTS idx_organizacoes_ativo ON organizacoes (ativo);
