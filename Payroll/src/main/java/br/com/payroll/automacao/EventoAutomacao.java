package br.com.payroll.automacao;

import java.util.Map;

/** Publicado pelos serviços; os gatilhos DEPOIS rodam após o commit. */
public record EventoAutomacao(EntidadeAutomacao entidade, EventoGatilho evento, Long registroId, Long empresaId,
                              Map<String, Object> anterior, Map<String, Object> dados) {
}
