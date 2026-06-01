-- V1__schema_inicial.sql
-- Schema inicial de cada tenant (organizacao)
-- Roda dentro de tenant_<slug> via Flyway programatico

-- ===== USUARIOS =====
CREATE TABLE IF NOT EXISTS usuarios (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    email               VARCHAR(255) NOT NULL UNIQUE,
    senha_hash          VARCHAR(255) NOT NULL,
    nome                VARCHAR(255) NOT NULL,
    nivel               VARCHAR(32)  NOT NULL,  -- ADMINISTRADOR | GERENTE | LIDER | MEMBRO
    equipe_id           UUID         NULL,      -- FK adicionada abaixo (forward ref)
    ativo               BOOLEAN      NOT NULL DEFAULT TRUE,
    reset_token         VARCHAR(255) NULL,
    reset_token_expiry  TIMESTAMP    NULL,
    criado_em           TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    atualizado_em       TIMESTAMP    NULL,
    CONSTRAINT chk_nivel CHECK (nivel IN ('ADMINISTRADOR','GERENTE','LIDER','MEMBRO'))
);

CREATE INDEX IF NOT EXISTS idx_usuarios_nivel  ON usuarios (nivel);
CREATE INDEX IF NOT EXISTS idx_usuarios_equipe ON usuarios (equipe_id);

-- ===== DEPARTAMENTOS =====
CREATE TABLE IF NOT EXISTS departamentos (
    id        UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    nome      VARCHAR(255) NOT NULL,
    ativo     BOOLEAN      NOT NULL DEFAULT TRUE,
    criado_em TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- ===== EQUIPES =====
CREATE TABLE IF NOT EXISTS equipes (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    nome            VARCHAR(255) NOT NULL,
    lider_id        UUID         NOT NULL REFERENCES usuarios(id),
    gerente_id      UUID         NOT NULL REFERENCES usuarios(id),
    departamento_id UUID         NULL     REFERENCES departamentos(id) ON DELETE SET NULL,
    ativo           BOOLEAN      NOT NULL DEFAULT TRUE,
    criado_em       TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_equipes_lider   ON equipes (lider_id);
CREATE INDEX IF NOT EXISTS idx_equipes_gerente ON equipes (gerente_id);

ALTER TABLE usuarios
    ADD CONSTRAINT fk_usuarios_equipe
    FOREIGN KEY (equipe_id) REFERENCES equipes(id) ON DELETE SET NULL;

-- ===== SEGMENTOS DE SERVICO =====
CREATE TABLE IF NOT EXISTS segmentos_servico (
    id        UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    nome      VARCHAR(255) NOT NULL,
    descricao TEXT,
    ativo     BOOLEAN      NOT NULL DEFAULT TRUE,
    criado_em TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- ===== TAREFAS PADRAO (templates de recorrencia) =====
CREATE TABLE IF NOT EXISTS tarefas_padrao (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    segmento_id     UUID         NOT NULL REFERENCES segmentos_servico(id) ON DELETE CASCADE,
    titulo          VARCHAR(255) NOT NULL,
    descricao       TEXT,
    dia_referencia  INTEGER,                       -- mensal: 1-31; anual: 1-365
    periodicidade   VARCHAR(16)  NOT NULL,         -- MENSAL | ANUAL | SOB_DEMANDA
    ativo           BOOLEAN      NOT NULL DEFAULT TRUE,
    criado_em       TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_periodicidade CHECK (periodicidade IN ('MENSAL','ANUAL','SOB_DEMANDA'))
);

CREATE INDEX IF NOT EXISTS idx_tarefas_padrao_segmento ON tarefas_padrao (segmento_id);
CREATE INDEX IF NOT EXISTS idx_tarefas_padrao_ativo    ON tarefas_padrao (ativo);

-- ===== TAREFAS =====
CREATE TABLE IF NOT EXISTS tarefas (
    id                UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    titulo            VARCHAR(255) NOT NULL,
    descricao         TEXT,
    segmento_id       UUID         NOT NULL REFERENCES segmentos_servico(id),
    tarefa_padrao_id  UUID         NULL     REFERENCES tarefas_padrao(id) ON DELETE SET NULL,
    equipe_id         UUID         NOT NULL REFERENCES equipes(id),
    criada_por        UUID         NOT NULL REFERENCES usuarios(id),
    prioridade        VARCHAR(16)  NOT NULL,  -- ALTA | MEDIA | BAIXA
    status            VARCHAR(32)  NOT NULL DEFAULT 'PENDENTE',
    atrasada          BOOLEAN      NOT NULL DEFAULT FALSE,
    prazo             DATE         NOT NULL,
    recorrencia       VARCHAR(16)  NOT NULL DEFAULT 'UNICA',
    observacoes       TEXT,
    criado_em         TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    atualizado_em     TIMESTAMP    NULL,
    CONSTRAINT chk_prioridade  CHECK (prioridade IN ('ALTA','MEDIA','BAIXA')),
    CONSTRAINT chk_status      CHECK (status IN ('PENDENTE','EM_ANDAMENTO','AGUARDANDO_APROVACAO','REPROVADA','CONCLUIDA')),
    CONSTRAINT chk_recorrencia CHECK (recorrencia IN ('UNICA','MENSAL','ANUAL'))
);

CREATE INDEX IF NOT EXISTS idx_tarefas_equipe   ON tarefas (equipe_id);
CREATE INDEX IF NOT EXISTS idx_tarefas_status   ON tarefas (status);
CREATE INDEX IF NOT EXISTS idx_tarefas_prazo    ON tarefas (prazo);
CREATE INDEX IF NOT EXISTS idx_tarefas_atrasada ON tarefas (atrasada) WHERE atrasada = TRUE;

-- ===== TAREFA_RESPONSAVEIS (N:M) =====
CREATE TABLE IF NOT EXISTS tarefa_responsaveis (
    tarefa_id  UUID NOT NULL REFERENCES tarefas(id)  ON DELETE CASCADE,
    usuario_id UUID NOT NULL REFERENCES usuarios(id) ON DELETE CASCADE,
    PRIMARY KEY (tarefa_id, usuario_id)
);

CREATE INDEX IF NOT EXISTS idx_tarefa_resp_usuario ON tarefa_responsaveis (usuario_id);

-- ===== HISTORICO DE APROVACOES =====
CREATE TABLE IF NOT EXISTS historico_aprovacoes (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tarefa_id   UUID         NOT NULL REFERENCES tarefas(id) ON DELETE CASCADE,
    acao        VARCHAR(32)  NOT NULL,  -- ENVIADA_APROVACAO | APROVADA | REPROVADA
    ator_id     UUID         NOT NULL REFERENCES usuarios(id),
    comentario  TEXT,
    criado_em   TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_acao CHECK (acao IN ('ENVIADA_APROVACAO','APROVADA','REPROVADA'))
);

CREATE INDEX IF NOT EXISTS idx_hist_aprov_tarefa ON historico_aprovacoes (tarefa_id);

-- ===== NOTIFICACOES =====
CREATE TABLE IF NOT EXISTS notificacoes (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    usuario_id      UUID         NOT NULL REFERENCES usuarios(id) ON DELETE CASCADE,
    tipo            VARCHAR(32)  NOT NULL,
    tarefa_id       UUID         NULL     REFERENCES tarefas(id) ON DELETE SET NULL,
    titulo          VARCHAR(255) NOT NULL,
    mensagem        TEXT,
    lida            BOOLEAN      NOT NULL DEFAULT FALSE,
    enviada_email   BOOLEAN      NOT NULL DEFAULT FALSE,
    criado_em       TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_tipo_notificacao CHECK (tipo IN (
        'NOVA_TAREFA','PRAZO_PROXIMO','ATRASADA',
        'ENVIADA_APROVACAO','APROVADA','REPROVADA',
        'NOVA_DEMANDA','RECORRENTE_GERADA'
    ))
);

CREATE INDEX IF NOT EXISTS idx_notif_usuario_lida ON notificacoes (usuario_id, lida);
CREATE INDEX IF NOT EXISTS idx_notif_criado_em    ON notificacoes (criado_em DESC);

-- ===== PREFERENCIAS DE NOTIFICACAO =====
CREATE TABLE IF NOT EXISTS preferencias_notificacao (
    usuario_id                UUID PRIMARY KEY REFERENCES usuarios(id) ON DELETE CASCADE,
    email_nova_tarefa         BOOLEAN NOT NULL DEFAULT TRUE,
    email_prazo_proximo       BOOLEAN NOT NULL DEFAULT TRUE,
    email_atrasada            BOOLEAN NOT NULL DEFAULT TRUE,
    email_enviada_aprovacao   BOOLEAN NOT NULL DEFAULT TRUE,
    email_aprovada            BOOLEAN NOT NULL DEFAULT TRUE,
    email_reprovada           BOOLEAN NOT NULL DEFAULT TRUE,
    email_nova_demanda        BOOLEAN NOT NULL DEFAULT TRUE
);

-- ===== AUDITORIA POR TENANT =====
CREATE TABLE IF NOT EXISTS log_auditoria (
    id           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    usuario_id   UUID         NULL REFERENCES usuarios(id) ON DELETE SET NULL,
    ip           VARCHAR(64),
    acao         VARCHAR(80)  NOT NULL,
    entidade     VARCHAR(80),
    entidade_id  UUID,
    detalhes     JSONB,
    criado_em    TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_log_acao      ON log_auditoria (acao);
CREATE INDEX IF NOT EXISTS idx_log_criado_em ON log_auditoria (criado_em DESC);
