package br.com.payroll.seguranca;

/**
 * ADMIN: tudo, em todas as empresas.
 * RH: cadastros, movimentações e automações da própria empresa.
 * GESTOR: consulta da própria empresa e uso de botões liberados.
 * COLABORADOR: apenas notificações/tarefas próprias.
 */
public enum Papel {
    ADMIN,
    RH,
    GESTOR,
    COLABORADOR
}
