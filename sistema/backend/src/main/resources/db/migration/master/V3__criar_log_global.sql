-- V3__criar_log_global.sql
-- Auditoria global (eventos cross-tenant ou pre-tenant: login, onboarding, etc)

CREATE TABLE IF NOT EXISTS log_auditoria_global (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    organizacao_id  UUID         NULL REFERENCES organizacoes(id) ON DELETE SET NULL,
    evento          VARCHAR(80)  NOT NULL,
    ip              VARCHAR(64),
    detalhes        JSONB,
    criado_em       TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_log_global_evento    ON log_auditoria_global (evento);
CREATE INDEX IF NOT EXISTS idx_log_global_org       ON log_auditoria_global (organizacao_id);
CREATE INDEX IF NOT EXISTS idx_log_global_criado_em ON log_auditoria_global (criado_em DESC);
