-- =====================================================================
-- V5 - Dados iniciais: UFs, feriados nacionais, rotinas do sistema
--      (ações agendadas) e exemplos de gatilhos e botões (inativos).
-- =====================================================================

INSERT INTO estado (uf, nome, codigo_ibge) VALUES
('RO', 'Rondônia', 11), ('AC', 'Acre', 12), ('AM', 'Amazonas', 13), ('RR', 'Roraima', 14),
('PA', 'Pará', 15), ('AP', 'Amapá', 16), ('TO', 'Tocantins', 17), ('MA', 'Maranhão', 21),
('PI', 'Piauí', 22), ('CE', 'Ceará', 23), ('RN', 'Rio Grande do Norte', 24), ('PB', 'Paraíba', 25),
('PE', 'Pernambuco', 26), ('AL', 'Alagoas', 27), ('SE', 'Sergipe', 28), ('BA', 'Bahia', 29),
('MG', 'Minas Gerais', 31), ('ES', 'Espírito Santo', 32), ('RJ', 'Rio de Janeiro', 33), ('SP', 'São Paulo', 35),
('PR', 'Paraná', 41), ('SC', 'Santa Catarina', 42), ('RS', 'Rio Grande do Sul', 43),
('MS', 'Mato Grosso do Sul', 50), ('MT', 'Mato Grosso', 51), ('GO', 'Goiás', 52), ('DF', 'Distrito Federal', 53);

-- Feriados nacionais de data fixa (recorrentes: vale dia/mês de qualquer ano).
-- Feriados móveis (Carnaval, Sexta-feira Santa, Corpus Christi) e locais devem ser cadastrados por ano.
INSERT INTO feriado (empresa_id, data, descricao, recorrente) VALUES
(NULL, DATE '2000-01-01', 'Confraternização Universal', TRUE),
(NULL, DATE '2000-04-21', 'Tiradentes', TRUE),
(NULL, DATE '2000-05-01', 'Dia do Trabalho', TRUE),
(NULL, DATE '2000-09-07', 'Independência do Brasil', TRUE),
(NULL, DATE '2000-10-12', 'Nossa Senhora Aparecida', TRUE),
(NULL, DATE '2000-11-02', 'Finados', TRUE),
(NULL, DATE '2000-11-15', 'Proclamação da República', TRUE),
(NULL, DATE '2000-11-20', 'Dia Nacional de Zumbi e da Consciência Negra', TRUE),
(NULL, DATE '2000-12-25', 'Natal', TRUE);

-- Rotinas do sistema. Podem ter o horário (cron) alterado ou ser desligadas, mas não excluídas.
-- Formato do cron: segundo minuto hora dia-do-mês mês dia-da-semana.
INSERT INTO acao_agendada (nome, descricao, cron, operacao_sistema, ativo, sistema) VALUES
('Atualizar situação dos colaboradores',
 'Coloca em FÉRIAS, AFASTADO, DESLIGADO ou ATIVO conforme as datas de férias, afastamentos e desligamentos programados.',
 '0 5 0 * * *', 'ATUALIZAR_SITUACOES', TRUE, TRUE),
('Aplicar reajustes salariais programados',
 'Aplica ao cadastro os reajustes aprovados cuja data de vigência chegou.',
 '0 10 0 * * *', 'APLICAR_REAJUSTES', TRUE, TRUE),
('Gerar períodos aquisitivos de férias',
 'Fecha períodos aquisitivos completos, abre o próximo e marca como VENCIDO o que passou do limite de concessão.',
 '0 15 0 * * *', 'GERAR_PERIODOS_AQUISITIVOS', TRUE, TRUE),
('Alertar fim de contrato de experiência',
 'Notifica o RH e o gestor quando faltar o número de dias configurado nos parâmetros da empresa.',
 '0 0 8 * * *', 'ALERTA_FIM_EXPERIENCIA', TRUE, TRUE),
('Alertar férias a vencer',
 'Notifica o RH sobre períodos aquisitivos com saldo próximo do limite de concessão (risco de pagamento em dobro).',
 '0 0 8 * * MON', 'ALERTA_FERIAS_VENCENDO', TRUE, TRUE),
('Enviar e-mails pendentes',
 'Envia a fila de e-mails gerada pelas automações (exige SMTP configurado).',
 '0 */5 * * * *', 'ENVIAR_EMAILS', TRUE, TRUE);

-- Exemplo de ação agendada por registro (personalizável).
INSERT INTO acao_agendada (nome, descricao, cron, entidade, filtro, acoes, ativo, sistema) VALUES
('Aniversariantes do dia',
 'Exemplo: avisa o RH sobre os aniversariantes ativos do dia.',
 '0 0 7 * * *', 'COLABORADOR', 'aniversarioHoje and situacao != ''DESLIGADO''',
 '[{"tipo":"NOTIFICAR","destino":"PAPEL","papel":"RH","titulo":"Aniversário","mensagem":"Hoje é aniversário de {{nome}} ({{cargoNome}} - {{filialNome}})."}]',
 FALSE, FALSE);

-- Exemplos de gatilhos (inativos: ative e ajuste pela tela de Automações).
INSERT INTO gatilho (nome, descricao, entidade, evento, momento, condicao, acoes, ordem, ativo) VALUES
('Checklist de admissão',
 'Cria as tarefas padrão do RH sempre que um colaborador é admitido.',
 'COLABORADOR', 'ADMITIR', 'DEPOIS', NULL,
 '[{"tipo":"CRIAR_TAREFA","titulo":"Exame admissional de {{nome}}","papel":"RH","prazoDias":0},
   {"tipo":"CRIAR_TAREFA","titulo":"Enviar evento S-2200 (eSocial) de {{nome}}","papel":"RH","prazoDias":1},
   {"tipo":"CRIAR_TAREFA","titulo":"Coletar assinatura do contrato de {{nome}}","papel":"RH","prazoDias":2}]',
 10, FALSE),
('Aviso ao RH sobre reajuste alto',
 'Notifica o RH quando um reajuste passa de 15%.',
 'COLABORADOR', 'ALTERAR_SALARIO', 'DEPOIS', 'dados.percentual != null and dados.percentual > 15',
 '[{"tipo":"NOTIFICAR","destino":"PAPEL","papel":"RH","titulo":"Reajuste acima de 15%","mensagem":"{{nome}}: reajuste de {{dados.percentual}}% para R$ {{dados.salarioNovo}} ({{dados.status}})."}]',
 20, FALSE),
('Exigir e-mail na admissão CLT',
 'Bloqueia a admissão de CLT sem e-mail cadastrado.',
 'COLABORADOR', 'ADMITIR', 'ANTES', 'tipoContrato.startsWith(''CLT'') and (email == null or email == '''')',
 '[{"tipo":"BLOQUEAR","mensagem":"Informe o e-mail do colaborador CLT antes de admitir."}]',
 5, FALSE),
('Avisar gestor sobre desligamento',
 'Notifica o gestor imediato quando um colaborador é desligado.',
 'COLABORADOR', 'DESLIGAR', 'DEPOIS', NULL,
 '[{"tipo":"NOTIFICAR","destino":"GESTOR","titulo":"Desligamento","mensagem":"{{nome}} foi desligado em {{dados.dataDesligamento}} ({{dados.motivo}})."}]',
 30, FALSE);

-- Exemplos de botões personalizados (inativos).
INSERT INTO botao_personalizado (nome, descricao, entidade, icone, cor, condicao_visibilidade, papeis, mensagem_confirmacao, acoes, ordem, ativo) VALUES
('Solicitar exame periódico',
 'Cria uma tarefa para o RH agendar o exame periódico do colaborador.',
 'COLABORADOR', 'medical', 'primary', 'situacao == ''ATIVO''', 'ADMIN,RH,GESTOR',
 'Criar a tarefa de exame periódico para este colaborador?',
 '[{"tipo":"CRIAR_TAREFA","titulo":"Agendar exame periódico de {{nome}}","papel":"RH","prazoDias":15}]',
 10, FALSE),
('Avisar gestor',
 'Envia uma notificação ao gestor imediato do colaborador.',
 'COLABORADOR', 'notify', 'secondary', 'gestorId != null', 'ADMIN,RH',
 NULL,
 '[{"tipo":"NOTIFICAR","destino":"GESTOR","titulo":"Atenção ao colaborador","mensagem":"O RH pediu sua atenção para {{nome}} ({{matricula}})."}]',
 20, FALSE);
