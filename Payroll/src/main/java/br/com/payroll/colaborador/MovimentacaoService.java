package br.com.payroll.colaborador;

import br.com.payroll.automacao.EntidadeAutomacao;
import br.com.payroll.automacao.EventoGatilho;
import br.com.payroll.automacao.MotorAutomacao;
import br.com.payroll.colaborador.ColaboradorDto.MovimentacaoRequisicao;
import br.com.payroll.colaborador.ColaboradorDto.MovimentacaoResposta;
import br.com.payroll.common.RegraNegocioException;
import br.com.payroll.common.Status;
import br.com.payroll.common.Texto;
import br.com.payroll.organizacao.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.*;

/** Promoções, transferências entre filiais, troca de departamento, cargo e gestor. */
@Service
public class MovimentacaoService {

    private final Colaboradores colaboradores;
    private final ColaboradorService colaboradorService;
    private final EstruturaService estrutura;
    private final SalarioService salarios;
    private final MovimentacaoRepository repo;
    private final FilialRepository filiais;
    private final DepartamentoRepository departamentos;
    private final CargoRepository cargos;
    private final MotorAutomacao motor;

    public MovimentacaoService(Colaboradores colaboradores, ColaboradorService colaboradorService, EstruturaService estrutura,
                               SalarioService salarios, MovimentacaoRepository repo, FilialRepository filiais,
                               DepartamentoRepository departamentos, CargoRepository cargos, MotorAutomacao motor) {
        this.colaboradores = colaboradores;
        this.colaboradorService = colaboradorService;
        this.estrutura = estrutura;
        this.salarios = salarios;
        this.repo = repo;
        this.filiais = filiais;
        this.departamentos = departamentos;
        this.cargos = cargos;
        this.motor = motor;
    }

    @Transactional
    public MovimentacaoResposta movimentar(Long colaboradorId, MovimentacaoRequisicao req) {
        Colaborador c = colaboradores.carregarAtivo(colaboradorId);
        Long empresaId = c.getEmpresa().getId();
        EmpresaParametros par = colaboradores.parametros(empresaId);
        LocalDate hoje = LocalDate.now();
        LocalDate data = req.dataEfetiva();
        if (data.isAfter(hoje)) throw new RegraNegocioException("Registre a movimentação na data efetiva (não pode ser futura).");
        if (data.isBefore(c.getDataAdmissao())) throw new RegraNegocioException("A data efetiva não pode ser anterior à admissão.");
        if (data.isBefore(hoje.minusDays(par.getDiasRetroativosAdmissao()))) {
            throw new RegraNegocioException("Movimentação retroativa acima do limite de " + par.getDiasRetroativosAdmissao() + " dias.");
        }
        repo.findFirstByColaboradorIdOrderByDataEfetivaDescIdDesc(c.getId())
                .filter(u -> data.isBefore(u.getDataEfetiva()))
                .ifPresent(u -> {
                    throw new RegraNegocioException("Já existe movimentação em " + u.getDataEfetiva() + "; a nova deve ser igual ou posterior.");
                });

        Filial filial = c.getFilial();
        if (req.filialId() != null && !req.filialId().equals(filial.getId())) {
            filial = estrutura.filial(req.filialId());
            if (!filial.getEmpresa().getId().equals(empresaId)) {
                throw new RegraNegocioException("Transferência entre empresas exige desligamento e nova admissão.");
            }
            if (filial.getStatus() != Status.ATIVO) throw new RegraNegocioException("A filial de destino está inativa.");
        }
        Long depId = req.departamentoId() != null ? req.departamentoId() : (c.getDepartamento() == null ? null : c.getDepartamento().getId());
        Departamento departamento = colaboradorService.validarDepartamento(depId, empresaId, filial);
        Cargo cargo = req.cargoId() == null ? c.getCargo() : colaboradorService.validarCargo(req.cargoId(), empresaId);
        Colaborador gestor = req.removerGestor() ? null
                : req.gestorId() == null ? c.getGestor() : colaboradorService.validarGestor(req.gestorId(), empresaId, c);
        if (gestor != null && gestor.getId().equals(c.getId())) throw new RegraNegocioException("O colaborador não pode ser o próprio gestor.");

        boolean mudouFilial = !filial.getId().equals(c.getFilial().getId());
        boolean mudouDep = !Objects.equals(id(departamento), id(c.getDepartamento()));
        boolean mudouCargo = !cargo.getId().equals(c.getCargo().getId());
        boolean mudouGestor = !Objects.equals(id(gestor), id(c.getGestor()));
        boolean mudouSalario = req.novoSalario() != null && req.novoSalario().compareTo(c.getSalario()) != 0;
        if (!mudouFilial && !mudouDep && !mudouCargo && !mudouGestor && !mudouSalario) {
            throw new RegraNegocioException("Nenhuma alteração informada.");
        }
        if (mudouCargo && !mudouSalario) {
            // o salário atual precisa caber na faixa do novo cargo
            SalarioService.validarValor(cargo, c.getTipoContrato(), c.getJornadaSemanal(), c.getSalario(), par);
        }

        TipoMovimentacao tipo = mudouCargo && mudouSalario && req.novoSalario().compareTo(c.getSalario()) > 0 ? TipoMovimentacao.PROMOCAO
                : mudouFilial ? TipoMovimentacao.TRANSFERENCIA
                : mudouCargo ? TipoMovimentacao.MUDANCA_CARGO
                : mudouDep ? TipoMovimentacao.MUDANCA_DEPARTAMENTO
                : mudouGestor ? TipoMovimentacao.MUDANCA_GESTOR : null;

        Map<String, Object> anterior = motor.retrato(EntidadeAutomacao.COLABORADOR, c);
        Movimentacao m = null;
        if (tipo != null) {
            m = new Movimentacao();
            m.setColaboradorId(c.getId());
            m.setTipo(tipo);
            m.setDataEfetiva(data);
            m.setFilialAnteriorId(c.getFilial().getId());
            m.setFilialNovaId(filial.getId());
            m.setDepartamentoAnteriorId(id(c.getDepartamento()));
            m.setDepartamentoNovoId(id(departamento));
            m.setCargoAnteriorId(c.getCargo().getId());
            m.setCargoNovoId(cargo.getId());
            m.setGestorAnteriorId(id(c.getGestor()));
            m.setGestorNovoId(id(gestor));
            m.setObservacao(Texto.limpo(req.observacao()));

            Map<String, Object> dados = new LinkedHashMap<>();
            dados.put("tipo", tipo.name());
            dados.put("dataEfetiva", data);
            dados.put("filialNovaId", filial.getId());
            dados.put("filialNovaNome", filial.getNome());
            dados.put("departamentoNovoId", id(departamento));
            dados.put("cargoNovoId", cargo.getId());
            dados.put("cargoNovoNome", cargo.getNome());
            dados.put("gestorNovoId", id(gestor));
            dados.put("novoSalario", req.novoSalario());
            motor.antes(EntidadeAutomacao.COLABORADOR, EventoGatilho.MOVIMENTAR, c, anterior, dados);
            c.setFilial(filial);
            c.setDepartamento(departamento);
            c.setCargo(cargo);
            c.setGestor(gestor);
            repo.save(m);
            motor.depois(EntidadeAutomacao.COLABORADOR, EventoGatilho.MOVIMENTAR, c.getId(), empresaId, anterior, dados);
        }
        if (mudouSalario) {
            MotivoDeSalario motivo = tipo == TipoMovimentacao.PROMOCAO ? MotivoDeSalario.PROMOCAO
                    : mudouCargo ? MotivoDeSalario.MUDANCA_FUNCAO : MotivoDeSalario.REAJUSTE;
            salarios.registrar(c, cargo, req.novoSalario(), data, motivo, req.observacao());
        }
        return m == null ? null : resposta(m);
    }

    @Transactional(readOnly = true)
    public List<MovimentacaoResposta> listar(Long colaboradorId) {
        colaboradores.carregar(colaboradorId);
        return repo.findByColaboradorIdOrderByDataEfetivaDescIdDesc(colaboradorId).stream().map(this::resposta).toList();
    }

    private MovimentacaoResposta resposta(Movimentacao m) {
        return new MovimentacaoResposta(m.getId(), m.getTipo(), m.getDataEfetiva(),
                nome(filiais, m.getFilialAnteriorId()), nome(filiais, m.getFilialNovaId()),
                nome(departamentos, m.getDepartamentoAnteriorId()), nome(departamentos, m.getDepartamentoNovoId()),
                nome(cargos, m.getCargoAnteriorId()), nome(cargos, m.getCargoNovoId()),
                nomeColaborador(m.getGestorAnteriorId()), nomeColaborador(m.getGestorNovoId()),
                m.getObservacao(), m.getCriadoPor(), m.getCriadoEm());
    }

    private String nome(FilialRepository r, Long id) {
        return id == null ? null : r.findById(id).map(Filial::getNome).orElse(null);
    }

    private String nome(DepartamentoRepository r, Long id) {
        return id == null ? null : r.findById(id).map(Departamento::getNome).orElse(null);
    }

    private String nome(CargoRepository r, Long id) {
        return id == null ? null : r.findById(id).map(Cargo::getNome).orElse(null);
    }

    private String nomeColaborador(Long id) {
        return id == null ? null : colaboradores.repo().findById(id).map(Colaborador::getNome).orElse(null);
    }

    private static Long id(Object o) {
        if (o == null) return null;
        if (o instanceof Departamento d) return d.getId();
        if (o instanceof Colaborador c) return c.getId();
        throw new IllegalArgumentException();
    }
}
