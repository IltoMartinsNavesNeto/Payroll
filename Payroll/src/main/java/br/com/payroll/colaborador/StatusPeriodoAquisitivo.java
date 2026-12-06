package br.com.payroll.colaborador;

/** EM_AQUISICAO: ainda correndo; ABERTO: completo com saldo; QUITADO: saldo zero; VENCIDO: passou do limite de concessão com saldo; CANCELADO: perdido (CLT art. 133). */
public enum StatusPeriodoAquisitivo {
    EM_AQUISICAO,
    ABERTO,
    QUITADO,
    VENCIDO,
    CANCELADO
}
