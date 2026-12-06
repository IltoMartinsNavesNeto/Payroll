package br.com.payroll.automacao;

import br.com.payroll.common.JsonUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.support.CronExpression;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/** Executa as ações agendadas cujo horário (cron) chegou. */
@Service
public class AgendadorService {

    private static final Logger log = LoggerFactory.getLogger(AgendadorService.class);

    private final AcaoAgendadaRepository repo;
    private final OperacoesSistema operacoes;
    private final Adaptadores adaptadores;
    private final AvaliadorExpressao avaliador;
    private final ExecutorAcoes executor;
    private final RegistroExecucao registro;
    private final JsonUtil json;
    private final TransactionTemplate tx;

    public AgendadorService(AcaoAgendadaRepository repo, OperacoesSistema operacoes, Adaptadores adaptadores,
                            AvaliadorExpressao avaliador, ExecutorAcoes executor, RegistroExecucao registro,
                            JsonUtil json, PlatformTransactionManager tm) {
        this.repo = repo;
        this.operacoes = operacoes;
        this.adaptadores = adaptadores;
        this.avaliador = avaliador;
        this.executor = executor;
        this.registro = registro;
        this.json = json;
        this.tx = new TransactionTemplate(tm);
    }

    public static LocalDateTime proxima(String cron, LocalDateTime depoisDe) {
        return CronExpression.parse(cron).next(depoisDe);
    }

    /** Chamado a cada minuto pelo {@link AgendadorTarefa}. */
    public void executarVencidas() {
        LocalDateTime agora = LocalDateTime.now();
        for (AcaoAgendada a : repo.findByAtivoTrue()) {
            if (a.getProximaExecucao() == null) {
                tx.executeWithoutResult(s -> repo.findById(a.getId()).ifPresent(x -> x.setProximaExecucao(proxima(x.getCron(), agora))));
            } else if (!a.getProximaExecucao().isAfter(agora)) {
                executar(a.getId());
            }
        }
    }

    /** Executa agora (também usado pelo botão "Executar agora" da tela). */
    public AcaoAgendada executar(Long id) {
        long t0 = System.nanoTime();
        AcaoAgendada a = repo.findById(id).orElseThrow();
        StatusExecucao status = StatusExecucao.SUCESSO;
        String mensagem;
        try {
            mensagem = a.getOperacaoSistema() != null
                    ? tx.execute(s -> operacoes.executar(a.getOperacaoSistema(), LocalDate.now()))
                    : porRegistro(a);
        } catch (RuntimeException e) {
            log.error("Ação agendada '{}' falhou", a.getNome(), e);
            status = StatusExecucao.ERRO;
            mensagem = e.getMessage();
        }
        final StatusExecucao st = status;
        final String msg = mensagem;
        registro.registrar(OrigemExecucao.AGENDAMENTO, a.getId(), a.getNome(), a.getEntidade(), null, a.getEmpresaId(), st, msg, t0);
        return tx.execute(s -> {
            AcaoAgendada x = repo.findById(id).orElseThrow();
            LocalDateTime agora = LocalDateTime.now();
            x.setUltimaExecucao(agora);
            x.setUltimoStatus(st);
            x.setUltimaMensagem(msg);
            x.setProximaExecucao(proxima(x.getCron(), agora));
            return x;
        });
    }

    /** Aplica filtro e ações a cada registro da entidade, cada um na sua transação. */
    private String porRegistro(AcaoAgendada a) {
        List<Map<String, Object>> acoes = json.lista(a.getAcoes());
        AdaptadorEntidade<Object> ad = adaptadores.de(a.getEntidade());
        List<Long> ids = tx.execute(s -> ad.ids(a.getEmpresaId()));
        int executados = 0, erros = 0;
        String ultimoErro = null;
        for (Long id : ids) {
            try {
                Boolean rodou = tx.execute(s -> {
                    Object obj = ad.carregar(id).orElse(null);
                    if (obj == null) return false;
                    Map<String, Object> raiz = MotorAutomacao.raiz(ad.mapa(obj), null, null, null);
                    if (!avaliador.condicao(a.getFiltro(), raiz)) return false;
                    executor.executar(acoes, new Execucao(OrigemExecucao.AGENDAMENTO, null, a.getEntidade(), id,
                            ad.empresaId(obj), obj, raiz));
                    return true;
                });
                if (Boolean.TRUE.equals(rodou)) executados++;
            } catch (RuntimeException e) {
                erros++;
                ultimoErro = e.getMessage();
            }
        }
        String resumo = ids.size() + " registro(s) avaliado(s), " + executados + " executado(s), " + erros + " erro(s)";
        if (erros > 0) throw new IllegalStateException(resumo + ". Último erro: " + ultimoErro);
        return resumo;
    }
}
