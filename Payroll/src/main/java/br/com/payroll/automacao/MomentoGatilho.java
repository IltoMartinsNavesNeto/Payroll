package br.com.payroll.automacao;

/**
 * ANTES: roda dentro da transação, antes de gravar. Pode BLOQUEAR a operação ou ajustar campos.
 * DEPOIS: roda após a gravação confirmada (commit). Ideal para notificar, criar tarefas, e-mail e webhook.
 */
public enum MomentoGatilho {
    ANTES,
    DEPOIS
}
