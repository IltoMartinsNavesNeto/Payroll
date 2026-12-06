package br.com.payroll.automacao;

import br.com.payroll.colaborador.*;
import br.com.payroll.organizacao.EmpresaParametros;
import br.com.payroll.organizacao.EmpresaParametrosRepository;
import br.com.payroll.seguranca.Papel;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Implementação das rotinas do sistema chamadas pelas ações agendadas. */
@Component
public class OperacoesSistema {

    private static final DateTimeFormatter BR = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final ColaboradorRepository colaboradores;
    private final PeriodoAquisitivoRepository periodos;
    private final EmpresaParametrosRepository parametros;
    private final FeriasService ferias;
    private final SalarioService salarios;
    private final SituacaoService situacao;
    private final NotificacaoService notificacoes;
    private final TarefaService tarefas;
    private final EmailService emails;

    public OperacoesSistema(ColaboradorRepository colaboradores, PeriodoAquisitivoRepository periodos,
                            EmpresaParametrosRepository parametros, FeriasService ferias, SalarioService salarios,
                            SituacaoService situacao, NotificacaoService notificacoes, TarefaService tarefas,
                            EmailService emails) {
        this.colaboradores = colaboradores;
        this.periodos = periodos;
        this.parametros = parametros;
        this.ferias = ferias;
        this.salarios = salarios;
        this.situacao = situacao;
        this.notificacoes = notificacoes;
        this.tarefas = tarefas;
        this.emails = emails;
    }

    /** Executa dentro da transação do agendador e devolve um resumo. */
    public String executar(OperacaoSistema op, LocalDate hoje) {
        return switch (op) {
            case ATUALIZAR_SITUACOES -> atualizarSituacoes(hoje);
            case APLICAR_REAJUSTES -> salarios.aplicarProgramados(hoje) + " reajuste(s) aplicado(s)";
            case GERAR_PERIODOS_AQUISITIVOS -> gerarPeriodos(hoje);
            case ALERTA_FIM_EXPERIENCIA -> alertarExperiencia(hoje);
            case ALERTA_FERIAS_VENCENDO -> alertarFerias(hoje);
            case ENVIAR_EMAILS -> emails.enviarPendentes();
        };
    }

    private String atualizarSituacoes(LocalDate hoje) {
        int ferias = this.ferias.atualizarStatusFerias(hoje);
        int alterados = 0;
        for (Long id : colaboradores.idsParaRecalculo(hoje.minusDays(1))) {
            Colaborador c = colaboradores.findById(id).orElseThrow();
            if (situacao.recalcular(c, hoje)) alterados++;
        }
        return ferias + " férias atualizadas; " + alterados + " situação(ões) alterada(s)";
    }

    private String gerarPeriodos(LocalDate hoje) {
        int n = 0;
        for (Long id : colaboradores.idsParaRecalculo(hoje.minusDays(1))) {
            Colaborador c = colaboradores.findById(id).orElseThrow();
            if (c.getTipoContrato().regidoPelaClt()) {
                ferias.gerarPeriodos(c, hoje);
                n++;
            }
        }
        return n + " colaborador(es) processado(s)";
    }

    private Map<Long, EmpresaParametros> parametrosPorEmpresa() {
        return parametros.findAll().stream().collect(Collectors.toMap(EmpresaParametros::getEmpresaId, Function.identity()));
    }

    private String alertarExperiencia(LocalDate hoje) {
        Map<Long, EmpresaParametros> pars = parametrosPorEmpresa();
        int max = pars.values().stream().mapToInt(EmpresaParametros::getDiasAlertaFimExperiencia).max().orElse(0);
        int avisos = 0;
        for (Colaborador c : colaboradores.experienciasVencendo(hoje, hoje.plusDays(max))) {
            EmpresaParametros p = pars.get(c.getEmpresa().getId());
            if (p == null) continue;
            LocalDate alvo = hoje.plusDays(p.getDiasAlertaFimExperiencia());
            String fase = alvo.equals(c.getFimExperiencia1()) ? "1º período" : alvo.equals(c.getFimExperiencia2()) ? "prorrogação" : null;
            if (fase == null) continue;
            String titulo = "Fim de experiência: " + c.getNome();
            String msg = c.getMatricula() + " - " + c.getNome() + ": " + fase + " da experiência termina em " + alvo.format(BR)
                    + ". Decida entre prorrogar/efetivar ou encerrar o contrato.";
            notificacoes.notificarPapel(Papel.RH, c.getEmpresa().getId(), titulo, msg, EntidadeAutomacao.COLABORADOR, c.getId());
            if (c.getGestor() != null) {
                tarefas.criar(c.getEmpresa().getId(), "Avaliar experiência de " + c.getNome(), msg, null, Papel.GESTOR,
                        EntidadeAutomacao.COLABORADOR, c.getId(), alvo);
            }
            avisos++;
        }
        return avisos + " alerta(s) de experiência";
    }

    private String alertarFerias(LocalDate hoje) {
        Map<Long, EmpresaParametros> pars = parametrosPorEmpresa();
        int max = pars.values().stream().mapToInt(EmpresaParametros::getDiasAlertaFeriasVencendo).max().orElse(0);
        int avisos = 0;
        for (Object[] linha : periodos.vencendoAte(hoje.plusDays(max))) {
            PeriodoAquisitivo p = (PeriodoAquisitivo) linha[0];
            Colaborador c = (Colaborador) linha[1];
            EmpresaParametros par = pars.get(c.getEmpresa().getId());
            if (par == null || p.getLimiteConcessao().isAfter(hoje.plusDays(par.getDiasAlertaFeriasVencendo()))) continue;
            String vencido = p.getLimiteConcessao().isBefore(hoje) ? "VENCIDAS (pagamento em dobro)" : "vencem em " + p.getLimiteConcessao().format(BR);
            notificacoes.notificarPapel(Papel.RH, c.getEmpresa().getId(), "Férias a vencer: " + c.getNome(),
                    c.getMatricula() + " - " + c.getNome() + ": saldo de " + p.saldo() + " dia(s) do período "
                            + p.getInicio().format(BR) + " a " + p.getFim().format(BR) + " - " + vencido + ".",
                    EntidadeAutomacao.COLABORADOR, c.getId());
            avisos++;
        }
        return avisos + " alerta(s) de férias";
    }
}
