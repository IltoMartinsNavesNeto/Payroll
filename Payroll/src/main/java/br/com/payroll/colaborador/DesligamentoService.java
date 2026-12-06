package br.com.payroll.colaborador;

import br.com.payroll.automacao.EntidadeAutomacao;
import br.com.payroll.automacao.EventoGatilho;
import br.com.payroll.automacao.MotorAutomacao;
import br.com.payroll.colaborador.ColaboradorDto.DesligamentoRequisicao;
import br.com.payroll.colaborador.ColaboradorDto.DesligamentoResposta;
import br.com.payroll.common.NaoEncontradoException;
import br.com.payroll.common.RegraNegocioException;
import br.com.payroll.common.Status;
import br.com.payroll.common.Texto;
import br.com.payroll.organizacao.DepartamentoRepository;
import br.com.payroll.organizacao.EmpresaParametros;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * Desligamento: aviso prévio proporcional, prazo de pagamento das verbas (CLT art. 477, §6º),
 * estabilidades provisórias e pendências organizacionais.
 */
@Service
public class DesligamentoService {

    private static final DateTimeFormatter BR = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final Set<MotivoDesligamento> SEM_AVISO = Set.of(MotivoDesligamento.JUSTA_CAUSA,
            MotivoDesligamento.FALECIMENTO, MotivoDesligamento.TERMINO_CONTRATO, MotivoDesligamento.TERMINO_EXPERIENCIA,
            MotivoDesligamento.APOSENTADORIA);

    private final Colaboradores colaboradores;
    private final DesligamentoRepository repo;
    private final MovimentacaoRepository movimentacoes;
    private final AfastamentoRepository afastamentos;
    private final DepartamentoRepository departamentos;
    private final FeriasService ferias;
    private final SituacaoService situacao;
    private final MotorAutomacao motor;

    public DesligamentoService(Colaboradores colaboradores, DesligamentoRepository repo, MovimentacaoRepository movimentacoes,
                               AfastamentoRepository afastamentos, DepartamentoRepository departamentos,
                               FeriasService ferias, SituacaoService situacao, MotorAutomacao motor) {
        this.colaboradores = colaboradores;
        this.repo = repo;
        this.movimentacoes = movimentacoes;
        this.afastamentos = afastamentos;
        this.departamentos = departamentos;
        this.ferias = ferias;
        this.situacao = situacao;
        this.motor = motor;
    }

    @Transactional(readOnly = true)
    public DesligamentoResposta buscar(Long colaboradorId) {
        colaboradores.carregar(colaboradorId);
        return repo.findFirstByColaboradorIdAndCanceladoFalseOrderByIdDesc(colaboradorId).map(DesligamentoResposta::de).orElse(null);
    }

    @Transactional
    public DesligamentoResposta desligar(Long colaboradorId, DesligamentoRequisicao req) {
        Colaborador c = colaboradores.carregarAtivo(colaboradorId);
        if (repo.findFirstByColaboradorIdAndCanceladoFalseOrderByIdDesc(c.getId()).isPresent()) {
            throw new RegraNegocioException("Já existe desligamento registrado para este colaborador. Cancele-o para registrar outro.");
        }
        EmpresaParametros par = colaboradores.parametros(c.getEmpresa().getId());
        LocalDate hoje = LocalDate.now();
        LocalDate data = req.dataDesligamento();
        MotivoDesligamento motivo = req.motivo();

        if (data.isBefore(c.getDataAdmissao())) throw new RegraNegocioException("O desligamento não pode ser anterior à admissão.");
        if (data.isAfter(hoje.plusDays(30))) throw new RegraNegocioException("O desligamento pode ser programado para no máximo 30 dias à frente.");
        movimentacoes.findFirstByColaboradorIdOrderByDataEfetivaDescIdDesc(c.getId())
                .filter(m -> data.isBefore(m.getDataEfetiva()))
                .ifPresent(m -> {
                    throw new RegraNegocioException("Existe movimentação em " + m.getDataEfetiva().format(BR) + ", posterior ao desligamento.");
                });
        validarMotivo(c, motivo, data);
        validarEstabilidade(c, motivo, data);
        validarPendencias(c);
        ferias.ajustarParaDesligamento(c, data);

        AvisoPrevio aviso = SEM_AVISO.contains(motivo) ? AvisoPrevio.NAO_APLICAVEL : req.avisoPrevio();
        int diasAviso = switch (motivo) {
            case SEM_JUSTA_CAUSA, ACORDO_MUTUO, RESCISAO_INDIRETA -> RegrasTrabalhistas.diasAvisoPrevio(c.getDataAdmissao(), data);
            case PEDIDO_DEMISSAO -> 30; // aviso do empregado é sempre de 30 dias
            default -> 0;
        };
        if (aviso == AvisoPrevio.NAO_APLICAVEL) diasAviso = 0;

        Desligamento d = new Desligamento();
        d.setColaboradorId(c.getId());
        d.setDataDesligamento(data);
        d.setMotivo(motivo);
        d.setAvisoPrevio(aviso);
        d.setDiasAviso(diasAviso);
        // O aviso indenizado projeta o contrato (CLT art. 487, §1º)
        d.setDataProjetada(aviso == AvisoPrevio.INDENIZADO ? data.plusDays(diasAviso) : data);
        d.setPrazoPagamento(data.plusDays(par.getPrazoPagamentoRescisaoDias()));
        d.setObservacao(Texto.limpo(req.observacao()));

        Map<String, Object> anterior = motor.retrato(EntidadeAutomacao.COLABORADOR, c);
        Map<String, Object> dados = new LinkedHashMap<>();
        dados.put("dataDesligamento", data);
        dados.put("motivo", motivo.name());
        dados.put("avisoPrevio", aviso.name());
        dados.put("diasAviso", diasAviso);
        dados.put("dataProjetada", d.getDataProjetada());
        dados.put("prazoPagamento", d.getPrazoPagamento());
        motor.antes(EntidadeAutomacao.COLABORADOR, EventoGatilho.DESLIGAR, c, anterior, dados);

        repo.save(d);
        c.setDataDesligamento(data);
        Movimentacao m = new Movimentacao();
        m.setColaboradorId(c.getId());
        m.setTipo(TipoMovimentacao.DESLIGAMENTO);
        m.setDataEfetiva(data);
        m.setFilialAnteriorId(c.getFilial().getId());
        m.setCargoAnteriorId(c.getCargo().getId());
        m.setDepartamentoAnteriorId(c.getDepartamento() == null ? null : c.getDepartamento().getId());
        m.setObservacao(motivo + (d.getObservacao() == null ? "" : " - " + d.getObservacao()));
        movimentacoes.save(m);
        situacao.recalcular(c, hoje);
        motor.depois(EntidadeAutomacao.COLABORADOR, EventoGatilho.DESLIGAR, c.getId(), c.getEmpresa().getId(), anterior, dados);
        return DesligamentoResposta.de(d);
    }

    /** Reverte um desligamento lançado por engano. */
    @Transactional
    public void cancelar(Long colaboradorId) {
        Colaborador c = colaboradores.carregar(colaboradorId);
        Desligamento d = repo.findFirstByColaboradorIdAndCanceladoFalseOrderByIdDesc(colaboradorId)
                .orElseThrow(() -> new NaoEncontradoException("Desligamento do colaborador", colaboradorId));
        if (colaboradores.repo().cpfAtivoEmUso(c.getEmpresa().getId(), c.getCpf(), c.getId())) {
            throw new RegraNegocioException("Já existe outro colaborador ativo com este CPF (readmitido). Não é possível reverter.");
        }
        d.setCancelado(true);
        c.setDataDesligamento(null);
        Movimentacao m = new Movimentacao();
        m.setColaboradorId(c.getId());
        m.setTipo(TipoMovimentacao.REVERSAO_DESLIGAMENTO);
        m.setDataEfetiva(LocalDate.now().isBefore(d.getDataDesligamento()) ? d.getDataDesligamento() : LocalDate.now());
        m.setObservacao("Reversão do desligamento de " + d.getDataDesligamento().format(BR));
        movimentacoes.save(m);
        situacao.recalcular(c, LocalDate.now());
    }

    private void validarMotivo(Colaborador c, MotivoDesligamento motivo, LocalDate data) {
        if (motivo == MotivoDesligamento.TERMINO_EXPERIENCIA) {
            LocalDate fim = c.getFimExperiencia2() != null ? c.getFimExperiencia2() : c.getFimExperiencia1();
            if (!c.isContratoExperiencia() || fim == null || data.isAfter(fim)) {
                throw new RegraNegocioException("Término de experiência só vale para contrato de experiência até " + (fim == null ? "-" : fim.format(BR)) + ".");
            }
        }
        if (motivo == MotivoDesligamento.TERMINO_CONTRATO && !c.getTipoContrato().temPrazoDeterminado()) {
            throw new RegraNegocioException("Término de contrato só se aplica a contratos por prazo determinado, estágio, aprendiz ou temporário.");
        }
        if ((motivo == MotivoDesligamento.ACORDO_MUTUO || motivo == MotivoDesligamento.RESCISAO_INDIRETA)
                && !c.getTipoContrato().regidoPelaClt()) {
            throw new RegraNegocioException(motivo + " só se aplica a contratos CLT.");
        }
    }

    /** Estabilidades provisórias que impedem a dispensa sem justa causa. */
    private void validarEstabilidade(Colaborador c, MotivoDesligamento motivo, LocalDate data) {
        if (motivo != MotivoDesligamento.SEM_JUSTA_CAUSA) return;
        for (Afastamento a : afastamentos.findByColaboradorIdOrderByDataInicioDesc(c.getId())) {
            if (a.ativoEm(data)) {
                throw new RegraNegocioException("O colaborador está afastado (" + a.getTipo() + ") nesta data: o contrato está suspenso/interrompido.");
            }
            if (a.getTipo() == TipoAfastamento.ACIDENTE_TRABALHO && a.isEncaminhadoInss() && a.getDataFim() != null
                    && data.isBefore(a.getDataFim().plusMonths(12))) {
                throw new RegraNegocioException("Estabilidade acidentária até " + a.getDataFim().plusMonths(12).format(BR)
                        + " (Lei 8.213/91, art. 118).");
            }
            if (a.getTipo() == TipoAfastamento.LICENCA_MATERNIDADE && data.isBefore(a.getDataInicio().plusMonths(5))) {
                throw new RegraNegocioException("Estabilidade da gestante até " + a.getDataInicio().plusMonths(5).format(BR)
                        + " (5 meses após o parto - ADCT, art. 10, II, b).");
            }
        }
    }

    private void validarPendencias(Colaborador c) {
        long subordinados = colaboradores.repo().contarSubordinadosAtivos(c.getId());
        if (subordinados > 0) {
            throw new RegraNegocioException("O colaborador é gestor de " + subordinados + " pessoa(s). Reatribua o gestor delas antes do desligamento.");
        }
        if (departamentos.countByResponsavelIdAndStatus(c.getId(), Status.ATIVO) > 0) {
            throw new RegraNegocioException("O colaborador é responsável por departamento ativo. Troque o responsável antes do desligamento.");
        }
    }
}
