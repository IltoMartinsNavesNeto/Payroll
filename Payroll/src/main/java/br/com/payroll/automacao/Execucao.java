package br.com.payroll.automacao;

import java.util.Map;

/**
 * Contexto de uma execução de ações.
 * objeto: entidade em memória (gatilho ANTES) - quando nulo, ATUALIZAR_CAMPO carrega pelo id.
 */
public record Execucao(OrigemExecucao origem, MomentoGatilho momento, EntidadeAutomacao entidade, Long registroId,
                       Long empresaId, Object objeto, Map<String, Object> raiz) {
}
