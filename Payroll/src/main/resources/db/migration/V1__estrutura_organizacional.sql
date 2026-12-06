-- =====================================================================
-- V1 - Estrutura organizacional: estados, empresas, parâmetros de RH,
--      filiais, departamentos, cargos, feriados e usuários do sistema.
-- =====================================================================

CREATE TABLE estado (
    uf          VARCHAR(2)  PRIMARY KEY,
    nome        VARCHAR(60) NOT NULL,
    codigo_ibge INTEGER     NOT NULL
);

CREATE TABLE empresa (
    id                 BIGSERIAL PRIMARY KEY,
    razao_social       VARCHAR(150) NOT NULL,
    nome_fantasia      VARCHAR(150),
    cnpj               VARCHAR(14)  NOT NULL,
    inscricao_estadual VARCHAR(20),
    cnae               VARCHAR(10),
    regime_tributario  VARCHAR(30)  NOT NULL,
    email              VARCHAR(150),
    telefone           VARCHAR(20),
    cep                VARCHAR(8),
    logradouro         VARCHAR(150),
    numero             VARCHAR(20),
    complemento        VARCHAR(80),
    bairro             VARCHAR(80),
    cidade             VARCHAR(80),
    uf                 VARCHAR(2) REFERENCES estado (uf),
    status             VARCHAR(10)  NOT NULL DEFAULT 'ATIVO',
    criado_em          TIMESTAMP    NOT NULL DEFAULT now(),
    atualizado_em      TIMESTAMP,
    criado_por         VARCHAR(150),
    atualizado_por     VARCHAR(150),
    CONSTRAINT uk_empresa_cnpj UNIQUE (cnpj)
);

-- Parâmetros de RH por empresa: é aqui que a regra de negócio é calibrada.
CREATE TABLE empresa_parametro (
    empresa_id                         BIGINT PRIMARY KEY REFERENCES empresa (id) ON DELETE CASCADE,
    salario_minimo                     NUMERIC(12, 2) NOT NULL,
    jornada_semanal_padrao             NUMERIC(5, 2)  NOT NULL DEFAULT 44,
    jornada_maxima_clt                 NUMERIC(5, 2)  NOT NULL DEFAULT 44,
    jornada_maxima_estagio             NUMERIC(5, 2)  NOT NULL DEFAULT 30,
    jornada_maxima_aprendiz            NUMERIC(5, 2)  NOT NULL DEFAULT 30,
    idade_minima_admissao              INTEGER        NOT NULL DEFAULT 16,
    idade_minima_aprendiz              INTEGER        NOT NULL DEFAULT 14,
    idade_maxima_aprendiz              INTEGER        NOT NULL DEFAULT 24,
    dias_retroativos_admissao          INTEGER        NOT NULL DEFAULT 30,
    dias_experiencia1                  INTEGER        NOT NULL DEFAULT 45,
    dias_experiencia2                  INTEGER        NOT NULL DEFAULT 45,
    exigir_salario_na_faixa_do_cargo   BOOLEAN        NOT NULL DEFAULT TRUE,
    permitir_reducao_salarial          BOOLEAN        NOT NULL DEFAULT FALSE,
    percentual_reajuste_sem_aprovacao  NUMERIC(5, 2)  NOT NULL DEFAULT 20,
    empresa_cidada                     BOOLEAN        NOT NULL DEFAULT FALSE,
    antecedencia_minima_ferias_dias    INTEGER        NOT NULL DEFAULT 30,
    bloquear_ferias_sem_antecedencia   BOOLEAN        NOT NULL DEFAULT FALSE,
    permitir_ferias_fracionadas        BOOLEAN        NOT NULL DEFAULT TRUE,
    dias_alerta_fim_experiencia        INTEGER        NOT NULL DEFAULT 5,
    dias_alerta_ferias_vencendo        INTEGER        NOT NULL DEFAULT 60,
    prazo_pagamento_rescisao_dias      INTEGER        NOT NULL DEFAULT 10,
    dias_bloqueio_readmissao           INTEGER        NOT NULL DEFAULT 90,
    prefixo_matricula                  VARCHAR(10)    NOT NULL DEFAULT '',
    proxima_matricula                  BIGINT         NOT NULL DEFAULT 1,
    revisado                           BOOLEAN        NOT NULL DEFAULT FALSE,
    atualizado_em                      TIMESTAMP,
    atualizado_por                     VARCHAR(150)
);

CREATE TABLE filial (
    id                 BIGSERIAL PRIMARY KEY,
    empresa_id         BIGINT       NOT NULL REFERENCES empresa (id),
    nome               VARCHAR(150) NOT NULL,
    cnpj               VARCHAR(14)  NOT NULL,
    inscricao_estadual VARCHAR(20),
    matriz             BOOLEAN      NOT NULL DEFAULT FALSE,
    email              VARCHAR(150),
    telefone           VARCHAR(20),
    cep                VARCHAR(8),
    logradouro         VARCHAR(150),
    numero             VARCHAR(20),
    complemento        VARCHAR(80),
    bairro             VARCHAR(80),
    cidade             VARCHAR(80),
    uf                 VARCHAR(2) REFERENCES estado (uf),
    status             VARCHAR(10)  NOT NULL DEFAULT 'ATIVO',
    criado_em          TIMESTAMP    NOT NULL DEFAULT now(),
    atualizado_em      TIMESTAMP,
    criado_por         VARCHAR(150),
    atualizado_por     VARCHAR(150),
    CONSTRAINT uk_filial_cnpj UNIQUE (cnpj)
);
-- Só pode existir uma matriz por empresa.
CREATE UNIQUE INDEX ux_filial_matriz ON filial (empresa_id) WHERE matriz;
CREATE INDEX ix_filial_empresa ON filial (empresa_id);

CREATE TABLE departamento (
    id                   BIGSERIAL PRIMARY KEY,
    empresa_id           BIGINT       NOT NULL REFERENCES empresa (id),
    filial_id            BIGINT REFERENCES filial (id),
    departamento_pai_id  BIGINT REFERENCES departamento (id),
    responsavel_id       BIGINT,
    nome                 VARCHAR(120) NOT NULL,
    codigo               VARCHAR(30),
    centro_custo         VARCHAR(30),
    status               VARCHAR(10)  NOT NULL DEFAULT 'ATIVO',
    criado_em            TIMESTAMP    NOT NULL DEFAULT now(),
    atualizado_em        TIMESTAMP,
    criado_por           VARCHAR(150),
    atualizado_por       VARCHAR(150)
);
CREATE INDEX ix_departamento_empresa ON departamento (empresa_id);

CREATE TABLE cargo (
    id              BIGSERIAL PRIMARY KEY,
    empresa_id      BIGINT       NOT NULL REFERENCES empresa (id),
    departamento_id BIGINT REFERENCES departamento (id),
    nome            VARCHAR(120) NOT NULL,
    cbo             VARCHAR(6),
    descricao       TEXT,
    salario_minimo  NUMERIC(12, 2),
    salario_maximo  NUMERIC(12, 2),
    comissionado    BOOLEAN      NOT NULL DEFAULT FALSE,
    status          VARCHAR(10)  NOT NULL DEFAULT 'ATIVO',
    criado_em       TIMESTAMP    NOT NULL DEFAULT now(),
    atualizado_em   TIMESTAMP,
    criado_por      VARCHAR(150),
    atualizado_por  VARCHAR(150),
    CONSTRAINT ck_cargo_faixa CHECK (salario_minimo IS NULL OR salario_maximo IS NULL OR salario_minimo <= salario_maximo)
);
CREATE INDEX ix_cargo_empresa ON cargo (empresa_id);

-- empresa_id nulo = feriado nacional (vale para todas as empresas).
CREATE TABLE feriado (
    id             BIGSERIAL PRIMARY KEY,
    empresa_id     BIGINT REFERENCES empresa (id),
    data           DATE         NOT NULL,
    descricao      VARCHAR(120) NOT NULL,
    recorrente     BOOLEAN      NOT NULL DEFAULT FALSE,
    criado_em      TIMESTAMP    NOT NULL DEFAULT now(),
    atualizado_em  TIMESTAMP,
    criado_por     VARCHAR(150),
    atualizado_por VARCHAR(150)
);

CREATE TABLE usuario (
    id             BIGSERIAL PRIMARY KEY,
    nome           VARCHAR(150) NOT NULL,
    email          VARCHAR(150) NOT NULL,
    senha_hash     VARCHAR(100) NOT NULL,
    papel          VARCHAR(20)  NOT NULL,
    empresa_id     BIGINT REFERENCES empresa (id),
    colaborador_id BIGINT,
    ativo          BOOLEAN      NOT NULL DEFAULT TRUE,
    ultimo_acesso  TIMESTAMP,
    criado_em      TIMESTAMP    NOT NULL DEFAULT now(),
    atualizado_em  TIMESTAMP,
    criado_por     VARCHAR(150),
    atualizado_por VARCHAR(150),
    CONSTRAINT uk_usuario_email UNIQUE (email)
);
