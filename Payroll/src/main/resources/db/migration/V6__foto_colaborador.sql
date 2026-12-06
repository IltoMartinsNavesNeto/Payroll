-- Foto do colaborador: bytes em tabela própria (não pesam nas consultas do cadastro)
-- e uma "versão" no colaborador para saber se há foto e invalidar o cache do navegador.
ALTER TABLE colaborador ADD COLUMN foto_versao BIGINT;

CREATE TABLE colaborador_foto (
    colaborador_id BIGINT PRIMARY KEY REFERENCES colaborador (id) ON DELETE CASCADE,
    conteudo       BYTEA        NOT NULL,
    tipo           VARCHAR(30)  NOT NULL,
    tamanho        INTEGER      NOT NULL,
    atualizado_em  TIMESTAMP    NOT NULL,
    atualizado_por VARCHAR(150)
);
