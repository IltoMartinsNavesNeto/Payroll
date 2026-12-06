-- =====================================================================
-- V2 - Colaboradores, dependentes, histórico salarial, movimentações
--      e campos personalizados.
-- =====================================================================

CREATE TABLE colaborador (
    id                    BIGSERIAL PRIMARY KEY,
    empresa_id            BIGINT        NOT NULL REFERENCES empresa (id),
    filial_id             BIGINT        NOT NULL REFERENCES filial (id),
    departamento_id       BIGINT REFERENCES departamento (id),
    cargo_id              BIGINT        NOT NULL REFERENCES cargo (id),
    gestor_id             BIGINT REFERENCES colaborador (id),
    matricula             VARCHAR(20)   NOT NULL,
    nome                  VARCHAR(150)  NOT NULL,
    nome_social           VARCHAR(150),
    cpf                   VARCHAR(11)   NOT NULL,
    rg                    VARCHAR(20),
    pis                   VARCHAR(11),
    data_nascimento       DATE          NOT NULL,
    sexo                  VARCHAR(20),
    estado_civil          VARCHAR(20),
    email                 VARCHAR(150),
    telefone              VARCHAR(20),
    cep                   VARCHAR(8),
    logradouro            VARCHAR(150),
    numero                VARCHAR(20),
    complemento           VARCHAR(80),
    bairro                VARCHAR(80),
    cidade                VARCHAR(80),
    uf                    VARCHAR(2) REFERENCES estado (uf),
    data_admissao         DATE          NOT NULL,
    tipo_colaborador      VARCHAR(20)   NOT NULL,
    tipo_contrato         VARCHAR(30)   NOT NULL,
    contrato_experiencia  BOOLEAN       NOT NULL DEFAULT FALSE,
    fim_experiencia1      DATE,
    fim_experiencia2      DATE,
    jornada_semanal       NUMERIC(5, 2) NOT NULL,
    salario               NUMERIC(12, 2) NOT NULL,
    situacao              VARCHAR(20)   NOT NULL DEFAULT 'ATIVO',
    data_desligamento     DATE,
    banco                 VARCHAR(10),
    agencia               VARCHAR(10),
    conta                 VARCHAR(20),
    chave_pix             VARCHAR(150),
    campos_extras         TEXT,
    criado_em             TIMESTAMP     NOT NULL DEFAULT now(),
    atualizado_em         TIMESTAMP,
    criado_por            VARCHAR(150),
    atualizado_por        VARCHAR(150),
    CONSTRAINT uk_colaborador_matricula UNIQUE (empresa_id, matricula),
    CONSTRAINT ck_colaborador_salario CHECK (salario >= 0)
);
-- CPF não pode estar ativo duas vezes na mesma empresa (readmissão só após desligamento).
CREATE UNIQUE INDEX ux_colaborador_cpf_ativo ON colaborador (empresa_id, cpf) WHERE situacao <> 'DESLIGADO';
CREATE INDEX ix_colaborador_empresa ON colaborador (empresa_id, situacao);
CREATE INDEX ix_colaborador_gestor ON colaborador (gestor_id);

ALTER TABLE departamento
    ADD CONSTRAINT fk_departamento_responsavel FOREIGN KEY (responsavel_id) REFERENCES colaborador (id);
ALTER TABLE usuario
    ADD CONSTRAINT fk_usuario_colaborador FOREIGN KEY (colaborador_id) REFERENCES colaborador (id);

CREATE TABLE dependente (
    id                          BIGSERIAL PRIMARY KEY,
    colaborador_id              BIGINT       NOT NULL REFERENCES colaborador (id) ON DELETE CASCADE,
    nome                        VARCHAR(150) NOT NULL,
    cpf                         VARCHAR(11),
    data_nascimento             DATE         NOT NULL,
    parentesco                  VARCHAR(20)  NOT NULL,
    dependente_irrf             BOOLEAN      NOT NULL DEFAULT FALSE,
    dependente_salario_familia  BOOLEAN      NOT NULL DEFAULT FALSE,
    universitario               BOOLEAN      NOT NULL DEFAULT FALSE,
    ativo                       BOOLEAN      NOT NULL DEFAULT TRUE,
    criado_em                   TIMESTAMP    NOT NULL DEFAULT now(),
    atualizado_em               TIMESTAMP,
    criado_por                  VARCHAR(150),
    atualizado_por              VARCHAR(150)
);
CREATE INDEX ix_dependente_colaborador ON dependente (colaborador_id);

CREATE TABLE historico_salarial (
    id                BIGSERIAL PRIMARY KEY,
    colaborador_id    BIGINT         NOT NULL REFERENCES colaborador (id) ON DELETE CASCADE,
    salario_anterior  NUMERIC(12, 2),
    salario_novo      NUMERIC(12, 2) NOT NULL,
    percentual        NUMERIC(7, 2),
    data_vigencia     DATE           NOT NULL,
    motivo            VARCHAR(30)    NOT NULL,
    observacao        TEXT,
    status            VARCHAR(25)    NOT NULL,
    aprovado_por      VARCHAR(150),
    data_aprovacao    TIMESTAMP,
    motivo_rejeicao   TEXT,
    criado_em         TIMESTAMP      NOT NULL DEFAULT now(),
    atualizado_em     TIMESTAMP,
    criado_por        VARCHAR(150),
    atualizado_por    VARCHAR(150)
);
CREATE INDEX ix_historico_salarial_colaborador ON historico_salarial (colaborador_id, data_vigencia);

CREATE TABLE movimentacao (
    id                       BIGSERIAL PRIMARY KEY,
    colaborador_id           BIGINT      NOT NULL REFERENCES colaborador (id) ON DELETE CASCADE,
    tipo                     VARCHAR(30) NOT NULL,
    data_efetiva             DATE        NOT NULL,
    filial_anterior_id       BIGINT REFERENCES filial (id),
    filial_nova_id           BIGINT REFERENCES filial (id),
    departamento_anterior_id BIGINT REFERENCES departamento (id),
    departamento_novo_id     BIGINT REFERENCES departamento (id),
    cargo_anterior_id        BIGINT REFERENCES cargo (id),
    cargo_novo_id            BIGINT REFERENCES cargo (id),
    gestor_anterior_id       BIGINT REFERENCES colaborador (id),
    gestor_novo_id           BIGINT REFERENCES colaborador (id),
    observacao               TEXT,
    criado_em                TIMESTAMP   NOT NULL DEFAULT now(),
    atualizado_em            TIMESTAMP,
    criado_por               VARCHAR(150),
    atualizado_por           VARCHAR(150)
);
CREATE INDEX ix_movimentacao_colaborador ON movimentacao (colaborador_id, data_efetiva);

-- Campos personalizados (ficha do colaborador configurável por empresa).
CREATE TABLE campo_personalizado (
    id             BIGSERIAL PRIMARY KEY,
    empresa_id     BIGINT REFERENCES empresa (id),
    entidade       VARCHAR(30)  NOT NULL,
    chave          VARCHAR(50)  NOT NULL,
    rotulo         VARCHAR(100) NOT NULL,
    tipo           VARCHAR(20)  NOT NULL,
    opcoes         TEXT,
    obrigatorio    BOOLEAN      NOT NULL DEFAULT FALSE,
    ativo          BOOLEAN      NOT NULL DEFAULT TRUE,
    ordem          INTEGER      NOT NULL DEFAULT 0,
    criado_em      TIMESTAMP    NOT NULL DEFAULT now(),
    atualizado_em  TIMESTAMP,
    criado_por     VARCHAR(150),
    atualizado_por VARCHAR(150)
);
CREATE UNIQUE INDEX ux_campo_personalizado_chave ON campo_personalizado (COALESCE(empresa_id, 0), entidade, chave);
