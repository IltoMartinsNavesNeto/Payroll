package br.com.payroll.colaborador;

import br.com.payroll.automacao.EntidadeAutomacao;
import br.com.payroll.automacao.EventoGatilho;
import br.com.payroll.automacao.MotorAutomacao;
import br.com.payroll.colaborador.ColaboradorDto.AfastamentoRequisicao;
import br.com.payroll.colaborador.ColaboradorDto.AfastamentoResposta;
import br.com.payroll.common.NaoEncontradoException;
import br.com.payroll.common.RegraNegocioException;
import br.com.payroll.common.Texto;
import br.com.payroll.organizacao.EmpresaParametros;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Afastamentos: licenças legais com duração padrão, encaminhamento ao INSS após 15 dias
 * (Lei 8.213/91, art. 60) e perda de férias por afastamento longo (CLT art. 133).
 */
@Service
public class AfastamentoService {

    private final Colaboradores colaboradores;
    private final AfastamentoRepository repo;
    private final FeriasRepository ferias;
    private final FeriasService feriasService;
    private final SituacaoService situacao;
    private final MotorAutomacao motor;

    public AfastamentoService(Colaboradores colaboradores, AfastamentoRepository repo, FeriasRepository ferias,
                              FeriasService feriasService, SituacaoService situacao, MotorAutomacao motor) {
        this.colaboradores = colaboradores;
        this.repo = repo;
        this.ferias = ferias;
        this.feriasService = feriasService;
        this.situacao = situacao;
        this.motor = motor;
    }

    @Transactional(readOnly = true)
    public List<AfastamentoResposta> listar(Long colaboradorId) {
        colaboradores.carregar(colaboradorId);
        return repo.findByColaboradorIdOrderByDataInicioDesc(colaboradorId).stream().map(AfastamentoResposta::de).toList();
    }

    @Transactional
    public AfastamentoResposta registrar(Long colaboradorId, AfastamentoRequisicao req) {
        Colaborador c = colaboradores.carregarAtivo(colaboradorId);
        EmpresaParametros par = colaboradores.parametros(c.getEmpresa().getId());
        LocalDate inicio = req.dataInicio();
        LocalDate fim = req.dataFim() != null ? req.dataFim() : fimPadrao(req.tipo(), inicio, par);

        if (inicio.isBefore(c.getDataAdmissao())) throw new RegraNegocioException("O afastamento não pode começar antes da admissão.");
        if (fim != null && fim.isBefore(inicio)) throw new RegraNegocioException("A data final é anterior à inicial.");
        if (fim == null && !(req.tipo().previdenciario() || req.tipo() == TipoAfastamento.SERVICO_MILITAR
                || req.tipo() == TipoAfastamento.LICENCA_NAO_REMUNERADA)) {
            throw new RegraNegocioException("Informe a data final para afastamentos do tipo " + req.tipo() + ".");
        }
        if (c.getDataDesligamento() != null && !inicio.isBefore(c.getDataDesligamento())) {
            throw new RegraNegocioException("O afastamento começa depois do desligamento.");
        }
        validarSobreposicao(c.getId(), inicio, fim, null);

        Afastamento a = new Afastamento();
        a.setColaboradorId(c.getId());
        a.setTipo(req.tipo());
        a.setDataInicio(inicio);
        a.setDataFim(fim);
        a.setCid(Texto.limpo(req.cid()));
        a.setObservacao(Texto.limpo(req.observacao()));
        a.setEncaminhadoInss(encaminharInss(a));

        Map<String, Object> dados = dados(a);
        motor.antes(EntidadeAutomacao.COLABORADOR, EventoGatilho.AFASTAR, c, null, dados);
        repo.save(a);
        LocalDate hoje = LocalDate.now();
        feriasService.aplicarPerdaPorAfastamento(c, hoje);
        situacao.recalcular(c, hoje);
        motor.depois(EntidadeAutomacao.COLABORADOR, EventoGatilho.AFASTAR, c.getId(), c.getEmpresa().getId(), null, dados);
        return AfastamentoResposta.de(a);
    }

    /** Informa o retorno (data final) de um afastamento em aberto ou corrige a data final. */
    @Transactional
    public AfastamentoResposta encerrar(Long afastamentoId, LocalDate dataFim) {
        Afastamento a = repo.findById(afastamentoId).orElseThrow(() -> new NaoEncontradoException("Afastamento", afastamentoId));
        Colaborador c = colaboradores.carregar(a.getColaboradorId());
        if (dataFim.isBefore(a.getDataInicio())) throw new RegraNegocioException("A data final é anterior à inicial.");
        validarSobreposicao(c.getId(), a.getDataInicio(), dataFim, a.getId());
        a.setDataFim(dataFim);
        a.setEncaminhadoInss(encaminharInss(a));
        LocalDate hoje = LocalDate.now();
        feriasService.aplicarPerdaPorAfastamento(c, hoje);
        situacao.recalcular(c, hoje);
        return AfastamentoResposta.de(a);
    }

    @Transactional
    public void excluir(Long afastamentoId) {
        Afastamento a = repo.findById(afastamentoId).orElseThrow(() -> new NaoEncontradoException("Afastamento", afastamentoId));
        Colaborador c = colaboradores.carregar(a.getColaboradorId());
        if (!a.getDataInicio().isAfter(LocalDate.now())) {
            throw new RegraNegocioException("Só é possível excluir afastamentos futuros. Para os demais, ajuste a data final.");
        }
        repo.delete(a);
        repo.flush();
        situacao.recalcular(c, LocalDate.now());
    }

    private void validarSobreposicao(Long colaboradorId, LocalDate inicio, LocalDate fim, Long ignorar) {
        LocalDate ate = fim == null ? LocalDate.of(9999, 12, 31) : fim;
        if (!repo.sobrepostos(colaboradorId, inicio, ate, ignorar).isEmpty()) {
            throw new RegraNegocioException("Já existe afastamento nesse intervalo.");
        }
        if (!ferias.sobrepostas(colaboradorId, inicio, ate).isEmpty()) {
            throw new RegraNegocioException("Existem férias programadas no intervalo. Cancele ou ajuste as férias primeiro.");
        }
    }

    /** Duração legal padrão das licenças quando a data final não é informada. */
    static LocalDate fimPadrao(TipoAfastamento tipo, LocalDate inicio, EmpresaParametros par) {
        return switch (tipo) {
            // 120 dias (CF art. 7º, XVIII) ou 180 na Empresa Cidadã (Lei 11.770/2008)
            case LICENCA_MATERNIDADE -> inicio.plusDays((par.isEmpresaCidada() ? 180 : 120) - 1L);
            // 5 dias (ADCT art. 10, §1º) ou 20 na Empresa Cidadã
            case LICENCA_PATERNIDADE -> inicio.plusDays((par.isEmpresaCidada() ? 20 : 5) - 1L);
            default -> null;
        };
    }

    /** A partir do 16º dia de afastamento por doença/acidente o pagamento passa ao INSS. */
    private static boolean encaminharInss(Afastamento a) {
        if (!a.getTipo().previdenciario()) return false;
        return a.getDataFim() == null || ChronoUnit.DAYS.between(a.getDataInicio(), a.getDataFim()) + 1 > 15;
    }

    private static Map<String, Object> dados(Afastamento a) {
        Map<String, Object> d = new LinkedHashMap<>();
        d.put("tipo", a.getTipo().name());
        d.put("dataInicio", a.getDataInicio());
        d.put("dataFim", a.getDataFim());
        d.put("encaminhadoInss", a.isEncaminhadoInss());
        d.put("cid", a.getCid());
        return d;
    }
}
