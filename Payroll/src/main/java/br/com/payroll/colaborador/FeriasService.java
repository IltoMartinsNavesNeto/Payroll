package br.com.payroll.colaborador;

import br.com.payroll.automacao.EntidadeAutomacao;
import br.com.payroll.automacao.EventoGatilho;
import br.com.payroll.automacao.MotorAutomacao;
import br.com.payroll.colaborador.ColaboradorDto.FeriasResposta;
import br.com.payroll.colaborador.ColaboradorDto.PeriodoResposta;
import br.com.payroll.colaborador.ColaboradorDto.ProgramacaoFerias;
import br.com.payroll.common.NaoEncontradoException;
import br.com.payroll.common.RegraNegocioException;
import br.com.payroll.common.Texto;
import br.com.payroll.organizacao.EmpresaParametros;
import br.com.payroll.organizacao.Feriado;
import br.com.payroll.organizacao.FeriadoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.*;

/**
 * Férias (CLT arts. 129 a 145): períodos aquisitivos, programação com fracionamento,
 * abono pecuniário, restrição de início e pagamento em dobro.
 */
@Service
public class FeriasService {

    private static final DateTimeFormatter BR = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final Colaboradores colaboradores;
    private final PeriodoAquisitivoRepository periodos;
    private final FeriasRepository ferias;
    private final AfastamentoRepository afastamentos;
    private final FeriadoRepository feriados;
    private final SituacaoService situacao;
    private final MotorAutomacao motor;

    public FeriasService(Colaboradores colaboradores, PeriodoAquisitivoRepository periodos, FeriasRepository ferias,
                         AfastamentoRepository afastamentos, FeriadoRepository feriados, SituacaoService situacao,
                         MotorAutomacao motor) {
        this.colaboradores = colaboradores;
        this.periodos = periodos;
        this.ferias = ferias;
        this.afastamentos = afastamentos;
        this.feriados = feriados;
        this.situacao = situacao;
        this.motor = motor;
    }

    @Transactional(readOnly = true)
    public List<PeriodoResposta> periodos(Long colaboradorId) {
        colaboradores.carregar(colaboradorId);
        return periodos.findByColaboradorIdOrderByInicio(colaboradorId).stream().map(PeriodoResposta::de).toList();
    }

    @Transactional(readOnly = true)
    public List<FeriasResposta> ferias(Long colaboradorId) {
        colaboradores.carregar(colaboradorId);
        return ferias.findByColaboradorIdOrderByDataInicioDesc(colaboradorId).stream().map(FeriasResposta::de).toList();
    }

    // ------------------------------------------------------------------ períodos aquisitivos

    /** Cria os períodos aquisitivos até a data de hoje (ou do desligamento) e atualiza o status de cada um. */
    public void gerarPeriodos(Colaborador c, LocalDate hoje) {
        if (!c.getTipoContrato().regidoPelaClt()) return;
        List<PeriodoAquisitivo> lista = new ArrayList<>(periodos.findByColaboradorIdOrderByInicio(c.getId()));
        LocalDate limite = c.getDataDesligamento() != null && c.getDataDesligamento().isBefore(hoje) ? c.getDataDesligamento() : hoje;
        LocalDate inicio = lista.isEmpty() ? c.getDataAdmissao() : lista.getLast().getFim().plusDays(1);
        while (lista.isEmpty() || !inicio.isAfter(limite)) {
            PeriodoAquisitivo p = novoPeriodo(c.getId(), inicio);
            lista.add(periodos.save(p));
            inicio = p.getFim().plusDays(1);
        }
        lista.forEach(p -> atualizarStatus(p, hoje));
    }

    private PeriodoAquisitivo novoPeriodo(Long colaboradorId, LocalDate inicio) {
        PeriodoAquisitivo p = new PeriodoAquisitivo();
        p.setColaboradorId(colaboradorId);
        p.setInicio(inicio);
        p.setFim(inicio.plusYears(1).minusDays(1));
        p.setLimiteConcessao(p.getFim().plusYears(1)); // período concessivo: 12 meses (CLT art. 134)
        p.setStatus(StatusPeriodoAquisitivo.EM_AQUISICAO);
        return p;
    }

    void atualizarStatus(PeriodoAquisitivo p, LocalDate hoje) {
        if (p.getStatus() == StatusPeriodoAquisitivo.CANCELADO) return;
        if (!hoje.isAfter(p.getFim())) p.setStatus(StatusPeriodoAquisitivo.EM_AQUISICAO);
        else if (p.saldo() == 0) p.setStatus(StatusPeriodoAquisitivo.QUITADO);
        else if (hoje.isAfter(p.getLimiteConcessao())) p.setStatus(StatusPeriodoAquisitivo.VENCIDO);
        else p.setStatus(StatusPeriodoAquisitivo.ABERTO);
    }

    /** Faltas injustificadas reduzem os dias de direito (CLT art. 130). */
    @Transactional
    public PeriodoResposta registrarFaltas(Long periodoId, int faltas) {
        PeriodoAquisitivo p = periodos.findById(periodoId).orElseThrow(() -> new NaoEncontradoException("Período aquisitivo", periodoId));
        colaboradores.carregar(p.getColaboradorId());
        int direito = RegrasTrabalhistas.diasFeriasPorFaltas(faltas);
        if (direito < p.getDiasProgramados() + p.getDiasAbono()) {
            throw new RegraNegocioException("Com " + faltas + " faltas o direito cai para " + direito
                    + " dias, menos do que já foi programado (" + (p.getDiasProgramados() + p.getDiasAbono()) + "). Cancele férias antes.");
        }
        p.setFaltasInjustificadas(faltas);
        p.setDiasDireito(direito);
        atualizarStatus(p, LocalDate.now());
        return PeriodoResposta.de(p);
    }

    /**
     * Afastamento previdenciário por mais de 6 meses dentro do período aquisitivo faz perder o direito
     * às férias; novo período começa no retorno (CLT art. 133, IV e §2º).
     */
    public void aplicarPerdaPorAfastamento(Colaborador c, LocalDate hoje) {
        for (PeriodoAquisitivo p : periodos.findByColaboradorIdOrderByInicio(c.getId())) {
            if (p.getStatus() != StatusPeriodoAquisitivo.EM_AQUISICAO && p.getStatus() != StatusPeriodoAquisitivo.ABERTO) continue;
            long dias = 0;
            LocalDate retorno = null;
            for (Afastamento a : afastamentos.sobrepostos(c.getId(), p.getInicio(), p.getFim(), null)) {
                if (!a.getTipo().previdenciario() || a.getDataFim() == null) continue;
                LocalDate ini = a.getDataInicio().isBefore(p.getInicio()) ? p.getInicio() : a.getDataInicio();
                LocalDate fim = a.getDataFim().isAfter(p.getFim()) ? p.getFim() : a.getDataFim();
                dias += ChronoUnit.DAYS.between(ini, fim) + 1;
                if (retorno == null || a.getDataFim().isAfter(retorno)) retorno = a.getDataFim();
            }
            if (dias > 180 && p.getDiasProgramados() == 0) {
                p.setStatus(StatusPeriodoAquisitivo.CANCELADO);
                p.setDiasDireito(0);
                p.setFim(retorno.isBefore(p.getFim()) ? retorno : p.getFim());
                p.setLimiteConcessao(p.getFim());
                // descarta períodos posteriores ainda não usados e recomeça a contagem no retorno
                for (PeriodoAquisitivo seguinte : periodos.findByColaboradorIdOrderByInicio(c.getId())) {
                    if (seguinte.getInicio().isAfter(p.getInicio()) && seguinte.getDiasProgramados() == 0 && seguinte.getDiasAbono() == 0) {
                        periodos.delete(seguinte);
                    }
                }
                periodos.flush();
                PeriodoAquisitivo novo = novoPeriodo(c.getId(), retorno.plusDays(1));
                periodos.save(novo);
                gerarPeriodos(c, hoje);
                return;
            }
        }
    }

    // ------------------------------------------------------------------ programação

    @Transactional
    public FeriasResposta programar(Long colaboradorId, ProgramacaoFerias req) {
        Colaborador c = colaboradores.carregarAtivo(colaboradorId);
        if (!c.getTipoContrato().regidoPelaClt()) {
            throw new RegraNegocioException("Férias se aplicam a contratos CLT/aprendiz. Para estágio, registre o recesso como afastamento OUTRO.");
        }
        EmpresaParametros par = colaboradores.parametros(c.getEmpresa().getId());
        LocalDate hoje = LocalDate.now();
        gerarPeriodos(c, hoje);

        PeriodoAquisitivo p = escolherPeriodo(c, req.periodoAquisitivoId());
        int dias = req.dias();
        int abono = req.diasAbono() == null ? 0 : req.diasAbono();
        int saldo = p.saldo();
        LocalDate inicio = req.dataInicio();
        LocalDate fim = inicio.plusDays(dias - 1L);

        if (!p.getFim().isBefore(inicio)) {
            throw new RegraNegocioException("As férias só podem começar após o período aquisitivo completo (termina em "
                    + p.getFim().format(BR) + ").");
        }
        if (dias + abono > saldo) {
            throw new RegraNegocioException("Saldo insuficiente: o período tem " + saldo + " dia(s) disponível(is).");
        }
        if (abono > 0) {
            if (p.getDiasAbono() > 0) throw new RegraNegocioException("O abono pecuniário deste período já foi concedido.");
            if (abono > p.getDiasDireito() / 3) {
                throw new RegraNegocioException("O abono pecuniário é de no máximo 1/3 das férias (" + p.getDiasDireito() / 3 + " dias) - CLT art. 143.");
            }
        }
        List<Ferias> partes = ferias.findByPeriodoAquisitivoIdAndStatusNot(p.getId(), StatusFerias.CANCELADA);
        int restante = saldo - dias - abono;
        if (!par.isPermitirFeriasFracionadas() && restante > 0) {
            throw new RegraNegocioException("A empresa não permite fracionar férias: programe os " + (saldo - abono) + " dias de uma vez.");
        }
        validarFracionamento(partes, dias, restante);

        List<Feriado> lista = feriados.daEmpresa(c.getEmpresa().getId());
        if (!RegrasTrabalhistas.inicioDeFeriasPermitido(inicio, d -> lista.stream().anyMatch(f -> f.cai(d)))) {
            throw new RegraNegocioException("As férias não podem começar no domingo/feriado nem nos 2 dias que os antecedem (CLT art. 134, §3º).");
        }
        if (par.isBloquearFeriasSemAntecedencia() && inicio.isBefore(hoje.plusDays(par.getAntecedenciaMinimaFeriasDias()))) {
            throw new RegraNegocioException("As férias devem ser comunicadas com " + par.getAntecedenciaMinimaFeriasDias()
                    + " dias de antecedência (CLT art. 135).");
        }
        if (!ferias.sobrepostas(c.getId(), inicio, fim).isEmpty()) {
            throw new RegraNegocioException("Já existem férias programadas nesse intervalo.");
        }
        if (!afastamentos.sobrepostos(c.getId(), inicio, fim, null).isEmpty()) {
            throw new RegraNegocioException("O colaborador tem afastamento nesse intervalo.");
        }
        if (c.getDataDesligamento() != null && !fim.isBefore(c.getDataDesligamento())) {
            throw new RegraNegocioException("As férias terminam após a data de desligamento.");
        }

        Ferias f = new Ferias();
        f.setColaboradorId(c.getId());
        f.setPeriodoAquisitivoId(p.getId());
        f.setDataInicio(inicio);
        f.setDataFim(fim);
        f.setDias(dias);
        f.setDiasAbono(abono);
        f.setAdiantarDecimoTerceiro(req.adiantarDecimoTerceiro());
        f.setEmDobro(fim.isAfter(p.getLimiteConcessao())); // CLT art. 137
        f.setStatus(StatusFerias.PROGRAMADA);
        f.setObservacao(Texto.limpo(req.observacao()));

        Map<String, Object> dados = new LinkedHashMap<>();
        dados.put("dataInicio", inicio);
        dados.put("dataFim", fim);
        dados.put("dias", dias);
        dados.put("diasAbono", abono);
        dados.put("emDobro", f.isEmDobro());
        dados.put("periodoInicio", p.getInicio());
        dados.put("periodoFim", p.getFim());
        motor.antes(EntidadeAutomacao.COLABORADOR, EventoGatilho.PROGRAMAR_FERIAS, c, null, dados);

        ferias.save(f);
        p.setDiasProgramados(p.getDiasProgramados() + dias);
        p.setDiasAbono(p.getDiasAbono() + abono);
        atualizarStatus(p, hoje);
        situacao.recalcular(c, hoje);
        motor.depois(EntidadeAutomacao.COLABORADOR, EventoGatilho.PROGRAMAR_FERIAS, c.getId(), c.getEmpresa().getId(), null, dados);
        return FeriasResposta.de(f);
    }

    /** Até 3 períodos; um deles com 14+ dias e os demais com 5+ dias (CLT art. 134, §1º). */
    static void validarFracionamento(List<Ferias> partesExistentes, int dias, int restante) {
        if (dias < 5) throw new RegraNegocioException("Cada período de férias deve ter no mínimo 5 dias corridos.");
        if (partesExistentes.size() >= 3) throw new RegraNegocioException("As férias podem ser divididas em no máximo 3 períodos.");
        if (restante > 0 && restante < 5) {
            throw new RegraNegocioException("O saldo restante ficaria com " + restante + " dia(s); cada período precisa de no mínimo 5.");
        }
        if (partesExistentes.size() == 2 && restante > 0) {
            throw new RegraNegocioException("Este é o 3º período: use todo o saldo restante.");
        }
        boolean temQuatorze = dias >= 14 || partesExistentes.stream().anyMatch(f -> f.getDias() >= 14);
        if (!temQuatorze && restante < 14) {
            throw new RegraNegocioException("Um dos períodos de férias deve ter no mínimo 14 dias corridos.");
        }
    }

    private PeriodoAquisitivo escolherPeriodo(Colaborador c, Long periodoId) {
        List<PeriodoAquisitivo> lista = periodos.findByColaboradorIdOrderByInicio(c.getId());
        if (periodoId != null) {
            return lista.stream().filter(p -> p.getId().equals(periodoId)).findFirst()
                    .orElseThrow(() -> new NaoEncontradoException("Período aquisitivo", periodoId));
        }
        // o mais antigo com saldo (evita pagamento em dobro)
        return lista.stream()
                .filter(p -> p.getStatus() == StatusPeriodoAquisitivo.ABERTO || p.getStatus() == StatusPeriodoAquisitivo.VENCIDO)
                .filter(p -> p.saldo() > 0)
                .findFirst()
                .orElseThrow(() -> new RegraNegocioException("Não há período aquisitivo completo com saldo de férias."));
    }

    @Transactional
    public FeriasResposta cancelar(Long feriasId) {
        Ferias f = ferias.findById(feriasId).orElseThrow(() -> new NaoEncontradoException("Férias", feriasId));
        Colaborador c = colaboradores.carregar(f.getColaboradorId());
        LocalDate hoje = LocalDate.now();
        if (f.getStatus() != StatusFerias.PROGRAMADA || !f.getDataInicio().isAfter(hoje)) {
            throw new RegraNegocioException("Só é possível cancelar férias programadas que ainda não começaram.");
        }
        cancelarInterno(f, hoje);
        situacao.recalcular(c, hoje);
        return FeriasResposta.de(f);
    }

    void cancelarInterno(Ferias f, LocalDate hoje) {
        f.setStatus(StatusFerias.CANCELADA);
        periodos.findById(f.getPeriodoAquisitivoId()).ifPresent(p -> {
            p.setDiasProgramados(Math.max(0, p.getDiasProgramados() - f.getDias()));
            p.setDiasAbono(Math.max(0, p.getDiasAbono() - f.getDiasAbono()));
            atualizarStatus(p, hoje);
        });
    }

    /** Usado pela rotina diária: PROGRAMADA -> EM_GOZO -> CONCLUIDA. */
    public int atualizarStatusFerias(LocalDate hoje) {
        int alterados = 0;
        for (Ferias f : ferias.findByStatusInAndDataInicioLessThanEqual(List.of(StatusFerias.PROGRAMADA, StatusFerias.EM_GOZO), hoje)) {
            StatusFerias novo = f.getDataFim().isBefore(hoje) ? StatusFerias.CONCLUIDA : StatusFerias.EM_GOZO;
            if (novo != f.getStatus()) {
                f.setStatus(novo);
                alterados++;
            }
        }
        return alterados;
    }

    /** Cancela férias programadas que começariam após o desligamento; bloqueia se estiver em gozo. */
    public void ajustarParaDesligamento(Colaborador c, LocalDate dataDesligamento) {
        LocalDate hoje = LocalDate.now();
        for (Ferias f : ferias.findByColaboradorIdAndStatusIn(c.getId(), List.of(StatusFerias.PROGRAMADA, StatusFerias.EM_GOZO))) {
            if (!f.getDataInicio().isAfter(dataDesligamento) && !f.getDataFim().isBefore(dataDesligamento)) {
                throw new RegraNegocioException("O colaborador estará em férias em " + dataDesligamento.format(BR)
                        + ". Ajuste a data do desligamento para depois do retorno.");
            }
            if (f.getDataInicio().isAfter(dataDesligamento)) cancelarInterno(f, hoje);
        }
    }
}
