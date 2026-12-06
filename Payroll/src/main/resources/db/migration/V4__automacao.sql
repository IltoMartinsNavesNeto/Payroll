-- =====================================================================
-- V4 - Motor de automação: gatilhos (triggers), botões personalizados,
--      ações agendadas, log de execuções, notificações, tarefas e
--      fila de e-mails.
--
-- O campo "acoes" guarda uma lista JSON de ações, por exemplo:
--   [{"tipo":"NOTIFICAR","destino":"PAPEL","papel":"RH",
--     "titulo":"Novo colaborador","mensagem":"{{nome}} foi admitido"}]
-- =====================================================================

CREATE TABLE gatilho (
    id                 BIGSERIAL PRIMARY KEY,
    empresa_id         BIGINT REFERENCES empresa (id),
    nome               VARCHAR(120) NOT NULL,
    descricao          TEXT,
    entidade           VARCHAR(30)  NOT NULL,
    evento             VARCHAR(30)  NOT NULL,
    momento            VARCHAR(10)  NOT NULL,
    condicao           TEXT,
    campos_monitorados TEXT,
    acoes              TEXT         NOT NULL DEFAULT '[]',
    ordem              INTEGER      NOT NULL DEFAULT 0,
    ativo              BOOLEAN      NOT NULL DEFAULT TRUE,
    criado_em          TIMESTAMP    NOT NULL DEFAULT now(),
    atualizado_em      TIMESTAMP,
    criado_por         VARCHAR(150),
    atualizado_por     VARCHAR(150)
);
CREATE INDEX ix_gatilho_busca ON gatilho (entidade, evento, momento) WHERE ativo;

CREATE TABLE botao_personalizado (
    id                     BIGSERIAL PRIMARY KEY,
    empresa_id             BIGINT REFERENCES empresa (id),
    nome                   VARCHAR(60)  NOT NULL,
    descricao              TEXT,
    entidade               VARCHAR(30)  NOT NULL,
    icone                  VARCHAR(40),
    cor                    VARCHAR(20),
    condicao_visibilidade  TEXT,
    papeis                 TEXT,
    mensagem_confirmacao   TEXT,
    acoes                  TEXT         NOT NULL DEFAULT '[]',
    ordem                  INTEGER      NOT NULL DEFAULT 0,
    ativo                  BOOLEAN      NOT NULL DEFAULT TRUE,
    criado_em              TIMESTAMP    NOT NULL DEFAULT now(),
    atualizado_em          TIMESTAMP,
    criado_por             VARCHAR(150),
    atualizado_por         VARCHAR(150)
);

CREATE TABLE acao_agendada (
    id                BIGSERIAL PRIMARY KEY,
    empresa_id        BIGINT REFERENCES empresa (id),
    nome              VARCHAR(120) NOT NULL,
    descricao         TEXT,
    cron              VARCHAR(60)  NOT NULL,
    operacao_sistema  VARCHAR(40),
    entidade          VARCHAR(30),
    filtro            TEXT,
    acoes             TEXT         NOT NULL DEFAULT '[]',
    ativo             BOOLEAN      NOT NULL DEFAULT TRUE,
    sistema           BOOLEAN      NOT NULL DEFAULT FALSE,
    ultima_execucao   TIMESTAMP,
    proxima_execucao  TIMESTAMP,
    ultimo_status     VARCHAR(20),
    ultima_mensagem   TEXT,
    criado_em         TIMESTAMP    NOT NULL DEFAULT now(),
    atualizado_em     TIMESTAMP,
    criado_por        VARCHAR(150),
    atualizado_por    VARCHAR(150),
    CONSTRAINT ck_acao_agendada_alvo CHECK (operacao_sistema IS NOT NULL OR entidade IS NOT NULL)
);

CREATE TABLE execucao_automacao (
    id             BIGSERIAL PRIMARY KEY,
    empresa_id     BIGINT,
    origem         VARCHAR(20)  NOT NULL,
    origem_id      BIGINT,
    origem_nome    VARCHAR(120),
    entidade       VARCHAR(30),
    registro_id    BIGINT,
    status         VARCHAR(20)  NOT NULL,
    mensagem       TEXT,
    usuario        VARCHAR(150),
    iniciado_em    TIMESTAMP    NOT NULL,
    duracao_ms     BIGINT
);
CREATE INDEX ix_execucao_automacao_data ON execucao_automacao (iniciado_em DESC);

CREATE TABLE notificacao (
    id           BIGSERIAL PRIMARY KEY,
    usuario_id   BIGINT       NOT NULL REFERENCES usuario (id) ON DELETE CASCADE,
    titulo       VARCHAR(150) NOT NULL,
    mensagem     TEXT,
    entidade     VARCHAR(30),
    registro_id  BIGINT,
    lida         BOOLEAN      NOT NULL DEFAULT FALSE,
    criada_em    TIMESTAMP    NOT NULL DEFAULT now()
);
CREATE INDEX ix_notificacao_usuario ON notificacao (usuario_id, lida);

CREATE TABLE tarefa (
    id             BIGSERIAL PRIMARY KEY,
    empresa_id     BIGINT REFERENCES empresa (id),
    titulo         VARCHAR(150) NOT NULL,
    descricao      TEXT,
    usuario_id     BIGINT REFERENCES usuario (id),
    papel          VARCHAR(20),
    entidade       VARCHAR(30),
    registro_id    BIGINT,
    prazo          DATE,
    status         VARCHAR(20)  NOT NULL DEFAULT 'ABERTA',
    concluida_em   TIMESTAMP,
    concluida_por  VARCHAR(150),
    criada_em      TIMESTAMP    NOT NULL DEFAULT now()
);
CREATE INDEX ix_tarefa_status ON tarefa (status, empresa_id);

CREATE TABLE email_saida (
    id          BIGSERIAL PRIMARY KEY,
    para        VARCHAR(300) NOT NULL,
    assunto     VARCHAR(200) NOT NULL,
    corpo       TEXT,
    status      VARCHAR(20)  NOT NULL DEFAULT 'PENDENTE',
    erro        TEXT,
    tentativas  INTEGER      NOT NULL DEFAULT 0,
    criado_em   TIMESTAMP    NOT NULL DEFAULT now(),
    enviado_em  TIMESTAMP
);
CREATE INDEX ix_email_saida_status ON email_saida (status);
