-- =====================================================================
-- V3 - Férias (períodos aquisitivos e programações), afastamentos
--      e desligamentos.
-- =====================================================================

CREATE TABLE periodo_aquisitivo (
    id                     BIGSERIAL PRIMARY KEY,
    colaborador_id         BIGINT      NOT NULL REFERENCES colaborador (id) ON DELETE CASCADE,
    inicio                 DATE        NOT NULL,
    fim                    DATE        NOT NULL,
    limite_concessao       DATE        NOT NULL,
    faltas_injustificadas  INTEGER     NOT NULL DEFAULT 0,
    dias_direito           INTEGER     NOT NULL DEFAULT 30,
    dias_programados       INTEGER     NOT NULL DEFAULT 0,
    dias_abono             INTEGER     NOT NULL DEFAULT 0,
    status                 VARCHAR(20) NOT NULL,
    criado_em              TIMESTAMP   NOT NULL DEFAULT now(),
    atualizado_em          TIMESTAMP,
    criado_por             VARCHAR(150),
    atualizado_por         VARCHAR(150),
    CONSTRAINT uk_periodo_aquisitivo UNIQUE (colaborador_id, inicio)
);

CREATE TABLE ferias (
    id                        BIGSERIAL PRIMARY KEY,
    colaborador_id            BIGINT      NOT NULL REFERENCES colaborador (id) ON DELETE CASCADE,
    periodo_aquisitivo_id     BIGINT      NOT NULL REFERENCES periodo_aquisitivo (id),
    data_inicio               DATE        NOT NULL,
    data_fim                  DATE        NOT NULL,
    dias                      INTEGER     NOT NULL,
    dias_abono                INTEGER     NOT NULL DEFAULT 0,
    adiantar_decimo_terceiro  BOOLEAN     NOT NULL DEFAULT FALSE,
    em_dobro                  BOOLEAN     NOT NULL DEFAULT FALSE,
    status                    VARCHAR(20) NOT NULL,
    observacao                TEXT,
    criado_em                 TIMESTAMP   NOT NULL DEFAULT now(),
    atualizado_em             TIMESTAMP,
    criado_por                VARCHAR(150),
    atualizado_por            VARCHAR(150),
    CONSTRAINT ck_ferias_datas CHECK (data_fim >= data_inicio)
);
CREATE INDEX ix_ferias_colaborador ON ferias (colaborador_id, data_inicio);

CREATE TABLE afastamento (
    id                BIGSERIAL PRIMARY KEY,
    colaborador_id    BIGINT      NOT NULL REFERENCES colaborador (id) ON DELETE CASCADE,
    tipo              VARCHAR(30) NOT NULL,
    data_inicio       DATE        NOT NULL,
    data_fim          DATE,
    cid               VARCHAR(10),
    encaminhado_inss  BOOLEAN     NOT NULL DEFAULT FALSE,
    observacao        TEXT,
    criado_em         TIMESTAMP   NOT NULL DEFAULT now(),
    atualizado_em     TIMESTAMP,
    criado_por        VARCHAR(150),
    atualizado_por    VARCHAR(150),
    CONSTRAINT ck_afastamento_datas CHECK (data_fim IS NULL OR data_fim >= data_inicio)
);
CREATE INDEX ix_afastamento_colaborador ON afastamento (colaborador_id, data_inicio);

CREATE TABLE desligamento (
    id                BIGSERIAL PRIMARY KEY,
    colaborador_id    BIGINT      NOT NULL REFERENCES colaborador (id) ON DELETE CASCADE,
    data_desligamento DATE        NOT NULL,
    motivo            VARCHAR(30) NOT NULL,
    aviso_previo      VARCHAR(20) NOT NULL,
    dias_aviso        INTEGER     NOT NULL DEFAULT 0,
    data_projetada    DATE        NOT NULL,
    prazo_pagamento   DATE        NOT NULL,
    observacao        TEXT,
    cancelado         BOOLEAN     NOT NULL DEFAULT FALSE,
    criado_em         TIMESTAMP   NOT NULL DEFAULT now(),
    atualizado_em     TIMESTAMP,
    criado_por        VARCHAR(150),
    atualizado_por    VARCHAR(150)
);
CREATE INDEX ix_desligamento_colaborador ON desligamento (colaborador_id);
