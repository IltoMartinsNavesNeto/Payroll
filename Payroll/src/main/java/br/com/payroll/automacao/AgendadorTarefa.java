package br.com.payroll.automacao;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Relógio do agendador. Desligue com payroll.agendador.habilitado=false (ex.: em testes ou réplicas extras). */
@Component
@ConditionalOnProperty(name = "payroll.agendador.habilitado", havingValue = "true", matchIfMissing = true)
public class AgendadorTarefa {

    private final AgendadorService agendador;

    public AgendadorTarefa(AgendadorService agendador) {
        this.agendador = agendador;
    }

    @Scheduled(fixedDelayString = "${payroll.agendador.intervalo-ms:60000}", initialDelay = 15000)
    public void tick() {
        agendador.executarVencidas();
    }
}
