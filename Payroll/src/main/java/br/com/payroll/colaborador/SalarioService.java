package br.com.payroll.colaborador;

import br.com.payroll.automacao.EntidadeAutomacao;
import br.com.payroll.automacao.EventoGatilho;
import br.com.payroll.automacao.MotorAutomacao;
import br.com.payroll.colaborador.ColaboradorDto.AlteracaoSalarial;
import br.com.payroll.colaborador.ColaboradorDto.HistoricoSalarialResposta;
import br.com.payroll.common.NaoEncontradoException;
import br.com.payroll.common.RegraNegocioException;
import br.com.payroll.common.Texto;
import br.com.payroll.organizacao.Cargo;
import br.com.payroll.organizacao.EmpresaParametros;
import br.com.payroll.seguranca.ContextoSeguranca;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

/**
 * Alterações salariais com histórico, irredutibilidade (CF art. 7º, VI), faixa do cargo,
 * salário mínimo proporcional e fluxo de aprovação acima do percentual configurado.
 */
@Service
public class SalarioService {

    private static final List<StatusAlteracaoSalarial> EM_ABERTO =
            List.of(StatusAlteracaoSalarial.PENDENTE_APROVACAO, StatusAlteracaoSalarial.APROVADO);

    private final Colaboradores colaboradores;
    private final HistoricoSalarialRepository historico;
    private final MotorAutomacao motor;
    private final ContextoSeguranca ctx;

    public SalarioService(Colaboradores colaboradores, HistoricoSalarialRepository historico, MotorAutomacao motor,
                          ContextoSeguranca ctx) {
        this.colaboradores = colaboradores;
        this.historico = historico;
        this.motor = motor;
        this.ctx = ctx;
    }

    /** Regras de valor do salário, usadas na admissão, movimentação e alteração salarial. */
    public static void validarValor(Cargo cargo, TipoContrato tipo, BigDecimal jornada, BigDecimal salario, EmpresaParametros p) {
        if (salario == null || salario.signum() <= 0) throw new RegraNegocioException("O salário deve ser maior que zero.");
        if (tipo.exigeSalarioMinimo()) {
            BigDecimal minimo = RegrasTrabalhistas.salarioMinimoProporcional(p.getSalarioMinimo(), jornada);
            if (salario.compareTo(minimo) < 0) {
                throw new RegraNegocioException("Salário abaixo do mínimo de R$ " + minimo + " para a jornada de " + jornada
                        + "h semanais (salário mínimo R$ " + p.getSalarioMinimo() + ").");
            }
        }
        if (p.isExigirSalarioNaFaixaDoCargo() && !cargo.isComissionado()) {
            if (cargo.getSalarioMinimo() != null) {
                BigDecimal piso = RegrasTrabalhistas.salarioMinimoProporcional(cargo.getSalarioMinimo(), jornada);
                if (salario.compareTo(piso) < 0) {
                    throw new RegraNegocioException("Salário abaixo do piso do cargo " + cargo.getNome() + " (R$ " + piso + ").");
                }
            }
            if (cargo.getSalarioMaximo() != null && salario.compareTo(cargo.getSalarioMaximo()) > 0) {
                throw new RegraNegocioException("Salário acima do teto do cargo " + cargo.getNome() + " (R$ " + cargo.getSalarioMaximo() + ").");
            }
        }
    }

    @Transactional(readOnly = true)
    public List<HistoricoSalarialResposta> historico(Long colaboradorId) {
        Colaborador c = colaboradores.carregar(colaboradorId);
        return historico.findByColaboradorIdOrderByDataVigenciaDescIdDesc(colaboradorId).stream()
                .map(h -> HistoricoSalarialResposta.de(h, c.getNome())).toList();
    }

    @Transactional(readOnly = true)
    public List<HistoricoSalarialResposta> pendentes(Long empresaId) {
        Long filtro = ctx.filtroEmpresa(empresaId);
        return historico.pendentes(filtro).stream()
                .map(h -> HistoricoSalarialResposta.de(h, colaboradores.repo().findById(h.getColaboradorId()).map(Colaborador::getNome).orElse("?")))
                .toList();
    }

    @Transactional
    public HistoricoSalarialResposta solicitar(Long colaboradorId, AlteracaoSalarial req) {
        Colaborador c = colaboradores.carregarAtivo(colaboradorId);
        HistoricoSalarial h = registrar(c, c.getCargo(), req.salarioNovo(), req.dataVigencia(), req.motivo(), req.observacao());
        return HistoricoSalarialResposta.de(h, c.getNome());
    }

    /** Registra a alteração (também usado pela movimentação/promoção). */
    public HistoricoSalarial registrar(Colaborador c, Cargo cargo, BigDecimal novo, LocalDate vigencia,
                                       MotivoDeSalario motivo, String observacao) {
        EmpresaParametros par = colaboradores.parametros(c.getEmpresa().getId());
        LocalDate hoje = LocalDate.now();
        BigDecimal atual = c.getSalario();
        if (novo.compareTo(atual) == 0) throw new RegraNegocioException("O novo salário é igual ao atual.");
        if (historico.existsByColaboradorIdAndStatusIn(c.getId(), EM_ABERTO)) {
            throw new RegraNegocioException("Já existe alteração salarial pendente ou aguardando vigência para este colaborador.");
        }
        if (vigencia.isBefore(c.getDataAdmissao())) throw new RegraNegocioException("A vigência não pode ser anterior à admissão.");
        historico.findFirstByColaboradorIdAndStatusOrderByDataVigenciaDescIdDesc(c.getId(), StatusAlteracaoSalarial.APLICADO)
                .filter(ultima -> vigencia.isBefore(ultima.getDataVigencia()))
                .ifPresent(ultima -> {
                    throw new RegraNegocioException("A vigência não pode ser anterior à última alteração (" + ultima.getDataVigencia() + ").");
                });
        if (vigencia.isBefore(hoje.minusDays(par.getDiasRetroativosAdmissao()))) {
            throw new RegraNegocioException("Vigência retroativa acima do limite de " + par.getDiasRetroativosAdmissao() + " dias.");
        }
        boolean reducao = novo.compareTo(atual) < 0;
        if (reducao && !par.isPermitirReducaoSalarial()) {
            throw new RegraNegocioException("Redução salarial é vedada (CF, art. 7º, VI). Só é possível por acordo/convenção coletiva - habilite nos parâmetros da empresa.");
        }
        if (reducao && Texto.vazio(observacao)) {
            throw new RegraNegocioException("Informe na observação o acordo/convenção coletiva que autoriza a redução.");
        }
        validarValor(cargo, c.getTipoContrato(), c.getJornadaSemanal(), novo, par);

        BigDecimal percentual = RegrasTrabalhistas.percentual(atual, novo);
        boolean precisaAprovacao = !ctx.isAdmin()
                && (reducao || (percentual != null && percentual.compareTo(par.getPercentualReajusteSemAprovacao()) > 0));

        HistoricoSalarial h = new HistoricoSalarial();
        h.setColaboradorId(c.getId());
        h.setSalarioAnterior(atual);
        h.setSalarioNovo(novo.setScale(2, RoundingMode.HALF_UP));
        h.setPercentual(percentual);
        h.setDataVigencia(vigencia);
        h.setMotivo(motivo);
        h.setObservacao(Texto.limpo(observacao));
        if (precisaAprovacao) {
            h.setStatus(StatusAlteracaoSalarial.PENDENTE_APROVACAO);
        } else {
            h.setAprovadoPor(ctx.login());
            h.setDataAprovacao(LocalDateTime.now());
            h.setStatus(vigencia.isAfter(hoje) ? StatusAlteracaoSalarial.APROVADO : StatusAlteracaoSalarial.APLICADO);
        }

        Map<String, Object> anterior = motor.retrato(EntidadeAutomacao.COLABORADOR, c);
        Map<String, Object> dados = dados(h);
        motor.antes(EntidadeAutomacao.COLABORADOR, EventoGatilho.ALTERAR_SALARIO, c, anterior, dados);
        if (h.getStatus() == StatusAlteracaoSalarial.APLICADO) c.setSalario(h.getSalarioNovo());
        historico.save(h);
        motor.depois(EntidadeAutomacao.COLABORADOR, EventoGatilho.ALTERAR_SALARIO, c.getId(), c.getEmpresa().getId(), anterior, dados);
        return h;
    }

    @Transactional
    public HistoricoSalarialResposta aprovar(Long historicoId) {
        HistoricoSalarial h = pendente(historicoId);
        Colaborador c = colaboradores.carregarAtivo(h.getColaboradorId());
        if (ctx.login().equalsIgnoreCase(h.getCriadoPor())) {
            throw new RegraNegocioException("Quem solicitou a alteração não pode aprová-la.");
        }
        h.setAprovadoPor(ctx.login());
        h.setDataAprovacao(LocalDateTime.now());
        LocalDate hoje = LocalDate.now();
        if (h.getDataVigencia().isAfter(hoje)) {
            h.setStatus(StatusAlteracaoSalarial.APROVADO);
        } else {
            aplicar(h, c);
        }
        return HistoricoSalarialResposta.de(h, c.getNome());
    }

    @Transactional
    public HistoricoSalarialResposta rejeitar(Long historicoId, String motivo) {
        HistoricoSalarial h = pendente(historicoId);
        Colaborador c = colaboradores.carregar(h.getColaboradorId());
        h.setStatus(StatusAlteracaoSalarial.REJEITADO);
        h.setAprovadoPor(ctx.login());
        h.setDataAprovacao(LocalDateTime.now());
        h.setMotivoRejeicao(motivo);
        return HistoricoSalarialResposta.de(h, c.getNome());
    }

    /** Rotina diária: aplica reajustes aprovados cuja vigência chegou. */
    public int aplicarProgramados(LocalDate hoje) {
        int n = 0;
        for (HistoricoSalarial h : historico.findByStatusAndDataVigenciaLessThanEqual(StatusAlteracaoSalarial.APROVADO, hoje)) {
            Colaborador c = colaboradores.repo().findById(h.getColaboradorId()).orElse(null);
            if (c == null || c.getSituacao() == Situacao.DESLIGADO) {
                h.setStatus(StatusAlteracaoSalarial.REJEITADO);
                h.setMotivoRejeicao("Colaborador desligado antes da vigência.");
            } else {
                aplicar(h, c);
                n++;
            }
        }
        return n;
    }

    private void aplicar(HistoricoSalarial h, Colaborador c) {
        h.setSalarioAnterior(c.getSalario());
        h.setPercentual(RegrasTrabalhistas.percentual(c.getSalario(), h.getSalarioNovo()));
        c.setSalario(h.getSalarioNovo());
        h.setStatus(StatusAlteracaoSalarial.APLICADO);
    }

    private HistoricoSalarial pendente(Long id) {
        HistoricoSalarial h = historico.findById(id).orElseThrow(() -> new NaoEncontradoException("Alteração salarial", id));
        if (h.getStatus() != StatusAlteracaoSalarial.PENDENTE_APROVACAO) {
            throw new RegraNegocioException("Esta alteração não está pendente de aprovação.");
        }
        return h;
    }

    private static Map<String, Object> dados(HistoricoSalarial h) {
        Map<String, Object> d = new LinkedHashMap<>();
        d.put("salarioAnterior", h.getSalarioAnterior());
        d.put("salarioNovo", h.getSalarioNovo());
        d.put("percentual", h.getPercentual());
        d.put("dataVigencia", h.getDataVigencia());
        d.put("motivo", h.getMotivo().name());
        d.put("status", h.getStatus().name());
        return d;
    }
}
