package br.com.payroll.automacao;

import br.com.payroll.common.JsonUtil;
import br.com.payroll.common.RegraNegocioException;
import br.com.payroll.common.Texto;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionalEventListener;

import java.util.*;

/**
 * Motor de gatilhos. Os serviços chamam:
 * <ul>
 *   <li>{@link #antes} antes de gravar: executa gatilhos ANTES (podem bloquear ou ajustar campos);</li>
 *   <li>{@link #depois} após gravar: os gatilhos DEPOIS rodam quando a transação confirma.</li>
 * </ul>
 * O contexto das expressões tem os campos do registro, {@code anterior} (valores antes da alteração)
 * e {@code dados} (informações do evento, ex.: percentual do reajuste).
 */
@Service
public class MotorAutomacao {

    private static final Logger log = LoggerFactory.getLogger(MotorAutomacao.class);

    private final GatilhoRepository gatilhos;
    private final Adaptadores adaptadores;
    private final AvaliadorExpressao avaliador;
    private final ExecutorAcoes executor;
    private final RegistroExecucao registro;
    private final ApplicationEventPublisher publisher;
    private final JsonUtil json;

    public MotorAutomacao(GatilhoRepository gatilhos, Adaptadores adaptadores, AvaliadorExpressao avaliador,
                          ExecutorAcoes executor, RegistroExecucao registro, ApplicationEventPublisher publisher, JsonUtil json) {
        this.gatilhos = gatilhos;
        this.adaptadores = adaptadores;
        this.avaliador = avaliador;
        this.executor = executor;
        this.registro = registro;
        this.publisher = publisher;
        this.json = json;
    }

    /** Fotografia dos campos antes da alteração (vira {@code anterior} no contexto). */
    public Map<String, Object> retrato(EntidadeAutomacao entidade, Object obj) {
        return new LinkedHashMap<>(adaptadores.mapa(entidade, obj));
    }

    public void antes(EntidadeAutomacao entidade, EventoGatilho evento, Object obj, Map<String, Object> anterior,
                      Map<String, Object> dados) {
        Long empresaId = adaptadores.empresaId(entidade, obj);
        List<Gatilho> lista = gatilhos.ativos(entidade, evento, MomentoGatilho.ANTES, empresaId);
        if (lista.isEmpty()) return;
        Long registroId = adaptadores.<Object>de(entidade).id(obj);
        for (Gatilho g : lista) {
            Map<String, Object> raiz = raiz(adaptadores.mapa(entidade, obj), anterior, dados, evento);
            if (!deveDisparar(g, raiz, anterior)) continue;
            long t0 = System.nanoTime();
            try {
                List<String> feitas = executor.executar(json.lista(g.getAcoes()),
                        new Execucao(OrigemExecucao.GATILHO, MomentoGatilho.ANTES, entidade, registroId, empresaId, obj, raiz));
                registro.registrar(OrigemExecucao.GATILHO, g.getId(), g.getNome(), entidade, registroId, empresaId,
                        StatusExecucao.SUCESSO, String.join("; ", feitas), t0);
            } catch (RegraNegocioException e) {
                boolean bloqueio = "AUTOMACAO".equals(e.getCodigo());
                registro.registrar(OrigemExecucao.GATILHO, g.getId(), g.getNome(), entidade, registroId, empresaId,
                        bloqueio ? StatusExecucao.BLOQUEADO : StatusExecucao.ERRO, e.getMessage(), t0);
                if (bloqueio) throw e;
                log.warn("Gatilho {} falhou: {}", g.getNome(), e.getMessage());
            } catch (RuntimeException e) {
                registro.registrar(OrigemExecucao.GATILHO, g.getId(), g.getNome(), entidade, registroId, empresaId,
                        StatusExecucao.ERRO, e.getMessage(), t0);
                log.warn("Gatilho {} falhou", g.getNome(), e);
            }
        }
    }

    public void depois(EntidadeAutomacao entidade, EventoGatilho evento, Long registroId, Long empresaId,
                       Map<String, Object> anterior, Map<String, Object> dados) {
        publisher.publishEvent(new EventoAutomacao(entidade, evento, registroId, empresaId, anterior, dados));
    }

    @TransactionalEventListener(fallbackExecution = true)
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void aoConfirmar(EventoAutomacao ev) {
        List<Gatilho> lista = gatilhos.ativos(ev.entidade(), ev.evento(), MomentoGatilho.DEPOIS, ev.empresaId());
        if (lista.isEmpty()) return;
        Object obj = adaptadores.de(ev.entidade()).carregar(ev.registroId()).orElse(null);
        if (obj == null) return;
        for (Gatilho g : lista) {
            Map<String, Object> raiz = raiz(adaptadores.mapa(ev.entidade(), obj), ev.anterior(), ev.dados(), ev.evento());
            long t0 = System.nanoTime();
            try {
                if (!deveDisparar(g, raiz, ev.anterior())) continue;
                List<String> feitas = executor.executar(json.lista(g.getAcoes()),
                        new Execucao(OrigemExecucao.GATILHO, MomentoGatilho.DEPOIS, ev.entidade(), ev.registroId(),
                                ev.empresaId(), null, raiz));
                registro.registrar(OrigemExecucao.GATILHO, g.getId(), g.getNome(), ev.entidade(), ev.registroId(),
                        ev.empresaId(), StatusExecucao.SUCESSO, String.join("; ", feitas), t0);
            } catch (RuntimeException e) {
                log.warn("Gatilho {} (DEPOIS) falhou: {}", g.getNome(), e.getMessage());
                registro.registrar(OrigemExecucao.GATILHO, g.getId(), g.getNome(), ev.entidade(), ev.registroId(),
                        ev.empresaId(), StatusExecucao.ERRO, e.getMessage(), t0);
            }
        }
    }

    /** Campos monitorados: o gatilho só dispara se algum deles mudou. Depois avalia a condição. */
    private boolean deveDisparar(Gatilho g, Map<String, Object> raiz, Map<String, Object> anterior) {
        Set<String> monitorados = Texto.lista(g.getCamposMonitorados());
        if (!monitorados.isEmpty() && anterior != null) {
            boolean mudou = monitorados.stream().anyMatch(c -> !Objects.equals(normalizar(anterior.get(c)), normalizar(raiz.get(c))));
            if (!mudou) return false;
        }
        return avaliador.condicao(g.getCondicao(), raiz);
    }

    private static Object normalizar(Object v) {
        return v instanceof java.math.BigDecimal b ? b.stripTrailingZeros() : v;
    }

    static Map<String, Object> raiz(Map<String, Object> campos, Map<String, Object> anterior, Map<String, Object> dados,
                                    EventoGatilho evento) {
        Map<String, Object> raiz = new LinkedHashMap<>(campos);
        raiz.put("anterior", anterior);
        raiz.put("dados", dados == null ? new LinkedHashMap<>() : dados);
        raiz.put("evento", evento == null ? null : evento.name());
        raiz.put("hoje", java.time.LocalDate.now());
        return raiz;
    }
}
