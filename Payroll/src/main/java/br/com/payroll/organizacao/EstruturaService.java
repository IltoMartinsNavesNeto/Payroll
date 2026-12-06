package br.com.payroll.organizacao;

import br.com.payroll.automacao.EntidadeAutomacao;
import br.com.payroll.automacao.EventoGatilho;
import br.com.payroll.automacao.MotorAutomacao;
import br.com.payroll.colaborador.Colaborador;
import br.com.payroll.colaborador.ColaboradorRepository;
import br.com.payroll.colaborador.Situacao;
import br.com.payroll.common.*;
import br.com.payroll.organizacao.OrganizacaoDto.*;
import br.com.payroll.seguranca.ContextoSeguranca;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Regras de filiais, departamentos, cargos e feriados. */
@Service
public class EstruturaService {

    private final EmpresaService empresas;
    private final FilialRepository filiais;
    private final DepartamentoRepository departamentos;
    private final CargoRepository cargos;
    private final FeriadoRepository feriados;
    private final EstadoRepository estados;
    private final ColaboradorRepository colaboradores;
    private final MotorAutomacao motor;
    private final ContextoSeguranca ctx;

    public EstruturaService(EmpresaService empresas, FilialRepository filiais, DepartamentoRepository departamentos,
                            CargoRepository cargos, FeriadoRepository feriados, EstadoRepository estados,
                            ColaboradorRepository colaboradores, MotorAutomacao motor, ContextoSeguranca ctx) {
        this.empresas = empresas;
        this.filiais = filiais;
        this.departamentos = departamentos;
        this.cargos = cargos;
        this.feriados = feriados;
        this.estados = estados;
        this.colaboradores = colaboradores;
        this.motor = motor;
        this.ctx = ctx;
    }

    // =========================== FILIAL ===========================

    @Transactional(readOnly = true)
    public List<FilialResposta> listarFiliais(Long empresaId) {
        return filiais.listar(ctx.filtroEmpresa(empresaId)).stream().map(FilialResposta::de).toList();
    }

    @Transactional
    public FilialResposta criarFilial(FilialRequisicao req) {
        Empresa empresa = empresaAtiva(req.empresaId());
        String cnpj = Documentos.digitos(req.cnpj());
        if (!Documentos.cnpjValido(cnpj)) throw new RegraNegocioException("CNPJ da filial inválido.");
        if (!Documentos.raizCnpj(cnpj).equals(Documentos.raizCnpj(empresa.getCnpj()))) {
            throw new RegraNegocioException("O CNPJ da filial deve ter a mesma raiz (8 primeiros dígitos) do CNPJ da empresa: "
                    + Documentos.raizCnpj(empresa.getCnpj()) + ".");
        }
        if (filiais.existsByCnpj(cnpj)) throw new RegraNegocioException("Já existe filial com este CNPJ.");
        Filial f = new Filial();
        f.setEmpresa(empresa);
        f.setCnpj(cnpj);
        aplicarFilial(f, req);
        motor.antes(EntidadeAutomacao.FILIAL, EventoGatilho.CRIAR, f, null, null);
        filiais.save(f);
        motor.depois(EntidadeAutomacao.FILIAL, EventoGatilho.CRIAR, f.getId(), empresa.getId(), null, null);
        return FilialResposta.de(f);
    }

    @Transactional
    public FilialResposta atualizarFilial(Long id, FilialRequisicao req) {
        Filial f = filial(id);
        if (!Documentos.digitos(req.cnpj()).equals(f.getCnpj())) {
            throw new RegraNegocioException("O CNPJ da filial não pode ser alterado.");
        }
        Map<String, Object> anterior = motor.retrato(EntidadeAutomacao.FILIAL, f);
        aplicarFilial(f, req);
        motor.antes(EntidadeAutomacao.FILIAL, EventoGatilho.ATUALIZAR, f, anterior, null);
        motor.depois(EntidadeAutomacao.FILIAL, EventoGatilho.ATUALIZAR, id, f.getEmpresa().getId(), anterior, null);
        return FilialResposta.de(f);
    }

    @Transactional
    public FilialResposta statusFilial(Long id, Status status) {
        Filial f = filial(id);
        if (f.getStatus() == status) return FilialResposta.de(f);
        if (status == Status.INATIVO) {
            if (f.isMatriz()) throw new RegraNegocioException("A matriz não pode ser inativada; inative a empresa.");
            long ativos = colaboradores.contarAtivosPorFilial(id);
            if (ativos > 0) throw new RegraNegocioException("A filial possui " + ativos + " colaborador(es) não desligado(s). Transfira-os antes de inativar.");
            long deps = departamentos.countByFilialIdAndStatus(id, Status.ATIVO);
            if (deps > 0) throw new RegraNegocioException("A filial possui " + deps + " departamento(s) ativo(s). Inative-os antes.");
        } else if (f.getEmpresa().getStatus() == Status.INATIVO) {
            throw new RegraNegocioException("Reative a empresa antes de reativar a filial.");
        }
        Map<String, Object> anterior = motor.retrato(EntidadeAutomacao.FILIAL, f);
        EventoGatilho evento = status == Status.INATIVO ? EventoGatilho.INATIVAR : EventoGatilho.REATIVAR;
        f.setStatus(status);
        motor.antes(EntidadeAutomacao.FILIAL, evento, f, anterior, null);
        motor.depois(EntidadeAutomacao.FILIAL, evento, id, f.getEmpresa().getId(), anterior, null);
        return FilialResposta.de(f);
    }

    private void aplicarFilial(Filial f, FilialRequisicao req) {
        f.setNome(req.nome().trim());
        f.setInscricaoEstadual(Texto.limpo(req.inscricaoEstadual()));
        f.setEmail(Texto.limpo(req.email()));
        f.setTelefone(Texto.limpo(req.telefone()));
        f.setEndereco(req.endereco() == null ? new Endereco() : req.endereco().entidade());
        EmpresaService.validarUf(f.getEndereco(), estados);
    }

    public Filial filial(Long id) {
        Filial f = filiais.findById(id).orElseThrow(() -> new NaoEncontradoException("Filial", id));
        ctx.exigirEmpresa(f.getEmpresa().getId());
        return f;
    }

    // ========================= DEPARTAMENTO =========================

    @Transactional(readOnly = true)
    public List<DepartamentoResposta> listarDepartamentos(Long empresaId) {
        return departamentos.listar(ctx.filtroEmpresa(empresaId)).stream().map(DepartamentoResposta::de).toList();
    }

    @Transactional
    public DepartamentoResposta criarDepartamento(DepartamentoRequisicao req) {
        Empresa empresa = empresaAtiva(req.empresaId());
        Departamento d = new Departamento();
        d.setEmpresa(empresa);
        aplicarDepartamento(d, req);
        motor.antes(EntidadeAutomacao.DEPARTAMENTO, EventoGatilho.CRIAR, d, null, null);
        departamentos.save(d);
        motor.depois(EntidadeAutomacao.DEPARTAMENTO, EventoGatilho.CRIAR, d.getId(), empresa.getId(), null, null);
        return DepartamentoResposta.de(d);
    }

    @Transactional
    public DepartamentoResposta atualizarDepartamento(Long id, DepartamentoRequisicao req) {
        Departamento d = departamento(id);
        if (!d.getEmpresa().getId().equals(req.empresaId())) throw new RegraNegocioException("Não é possível mudar o departamento de empresa.");
        Map<String, Object> anterior = motor.retrato(EntidadeAutomacao.DEPARTAMENTO, d);
        aplicarDepartamento(d, req);
        motor.antes(EntidadeAutomacao.DEPARTAMENTO, EventoGatilho.ATUALIZAR, d, anterior, null);
        motor.depois(EntidadeAutomacao.DEPARTAMENTO, EventoGatilho.ATUALIZAR, id, d.getEmpresa().getId(), anterior, null);
        return DepartamentoResposta.de(d);
    }

    @Transactional
    public DepartamentoResposta statusDepartamento(Long id, Status status) {
        Departamento d = departamento(id);
        if (d.getStatus() == status) return DepartamentoResposta.de(d);
        if (status == Status.INATIVO) {
            long ativos = colaboradores.contarAtivosPorDepartamento(id);
            if (ativos > 0) throw new RegraNegocioException("O departamento possui " + ativos + " colaborador(es) não desligado(s). Transfira-os antes de inativar.");
            long filhos = departamentos.countByDepartamentoPaiIdAndStatus(id, Status.ATIVO);
            if (filhos > 0) throw new RegraNegocioException("O departamento possui " + filhos + " subdepartamento(s) ativo(s).");
        }
        Map<String, Object> anterior = motor.retrato(EntidadeAutomacao.DEPARTAMENTO, d);
        EventoGatilho evento = status == Status.INATIVO ? EventoGatilho.INATIVAR : EventoGatilho.REATIVAR;
        d.setStatus(status);
        motor.antes(EntidadeAutomacao.DEPARTAMENTO, evento, d, anterior, null);
        motor.depois(EntidadeAutomacao.DEPARTAMENTO, evento, id, d.getEmpresa().getId(), anterior, null);
        return DepartamentoResposta.de(d);
    }

    private void aplicarDepartamento(Departamento d, DepartamentoRequisicao req) {
        Long empresaId = d.getEmpresa().getId();
        Filial filial = null;
        if (req.filialId() != null) {
            filial = filial(req.filialId());
            if (!filial.getEmpresa().getId().equals(empresaId)) throw new RegraNegocioException("A filial não pertence à empresa.");
            if (filial.getStatus() != Status.ATIVO) throw new RegraNegocioException("A filial está inativa.");
        }
        Departamento pai = null;
        if (req.departamentoPaiId() != null) {
            pai = departamento(req.departamentoPaiId());
            if (!pai.getEmpresa().getId().equals(empresaId)) throw new RegraNegocioException("O departamento superior não pertence à empresa.");
            if (pai.getStatus() != Status.ATIVO) throw new RegraNegocioException("O departamento superior está inativo.");
            // Evita ciclo na hierarquia (A -> B -> A).
            Set<Long> vistos = new HashSet<>();
            for (Departamento x = pai; x != null; x = x.getDepartamentoPai()) {
                if (d.getId() != null && d.getId().equals(x.getId())) {
                    throw new RegraNegocioException("Hierarquia inválida: o departamento não pode ficar abaixo de si mesmo.");
                }
                if (!vistos.add(x.getId())) break;
            }
        }
        Colaborador responsavel = null;
        if (req.responsavelId() != null) {
            responsavel = colaboradores.findById(req.responsavelId())
                    .orElseThrow(() -> new NaoEncontradoException("Colaborador", req.responsavelId()));
            if (!responsavel.getEmpresa().getId().equals(empresaId)) throw new RegraNegocioException("O responsável deve ser colaborador da mesma empresa.");
            if (responsavel.getSituacao() == Situacao.DESLIGADO) throw new RegraNegocioException("O responsável está desligado.");
        }
        String nome = req.nome().trim();
        if (departamentos.nomeEmUso(empresaId, req.filialId(), nome, d.getId())) {
            throw new RegraNegocioException("Já existe departamento ativo com este nome nesta empresa/filial.");
        }
        String codigo = Texto.limpo(req.codigo());
        if (codigo != null && departamentos.codigoEmUso(empresaId, codigo, d.getId())) {
            throw new RegraNegocioException("Código de departamento já usado nesta empresa.");
        }
        d.setFilial(filial);
        d.setDepartamentoPai(pai);
        d.setResponsavel(responsavel);
        d.setNome(nome);
        d.setCodigo(codigo);
        d.setCentroCusto(Texto.limpo(req.centroCusto()));
    }

    public Departamento departamento(Long id) {
        Departamento d = departamentos.findById(id).orElseThrow(() -> new NaoEncontradoException("Departamento", id));
        ctx.exigirEmpresa(d.getEmpresa().getId());
        return d;
    }

    // ============================ CARGO ============================

    @Transactional(readOnly = true)
    public List<CargoResposta> listarCargos(Long empresaId) {
        return cargos.listar(ctx.filtroEmpresa(empresaId)).stream().map(CargoResposta::de).toList();
    }

    @Transactional
    public CargoResposta criarCargo(CargoRequisicao req) {
        Empresa empresa = empresaAtiva(req.empresaId());
        Cargo c = new Cargo();
        c.setEmpresa(empresa);
        aplicarCargo(c, req);
        motor.antes(EntidadeAutomacao.CARGO, EventoGatilho.CRIAR, c, null, null);
        cargos.save(c);
        motor.depois(EntidadeAutomacao.CARGO, EventoGatilho.CRIAR, c.getId(), empresa.getId(), null, null);
        return CargoResposta.de(c);
    }

    @Transactional
    public CargoResposta atualizarCargo(Long id, CargoRequisicao req) {
        Cargo c = cargo(id);
        if (!c.getEmpresa().getId().equals(req.empresaId())) throw new RegraNegocioException("Não é possível mudar o cargo de empresa.");
        Map<String, Object> anterior = motor.retrato(EntidadeAutomacao.CARGO, c);
        aplicarCargo(c, req);
        motor.antes(EntidadeAutomacao.CARGO, EventoGatilho.ATUALIZAR, c, anterior, null);
        motor.depois(EntidadeAutomacao.CARGO, EventoGatilho.ATUALIZAR, id, c.getEmpresa().getId(), anterior, null);
        return CargoResposta.de(c);
    }

    @Transactional
    public CargoResposta statusCargo(Long id, Status status) {
        Cargo c = cargo(id);
        if (c.getStatus() == status) return CargoResposta.de(c);
        if (status == Status.INATIVO) {
            long ativos = colaboradores.contarAtivosPorCargo(id);
            if (ativos > 0) throw new RegraNegocioException("O cargo possui " + ativos + " colaborador(es) não desligado(s). Movimente-os antes de inativar.");
        }
        Map<String, Object> anterior = motor.retrato(EntidadeAutomacao.CARGO, c);
        EventoGatilho evento = status == Status.INATIVO ? EventoGatilho.INATIVAR : EventoGatilho.REATIVAR;
        c.setStatus(status);
        motor.antes(EntidadeAutomacao.CARGO, evento, c, anterior, null);
        motor.depois(EntidadeAutomacao.CARGO, evento, id, c.getEmpresa().getId(), anterior, null);
        return CargoResposta.de(c);
    }

    private void aplicarCargo(Cargo c, CargoRequisicao req) {
        Long empresaId = c.getEmpresa().getId();
        Departamento dep = null;
        if (req.departamentoId() != null) {
            dep = departamento(req.departamentoId());
            if (!dep.getEmpresa().getId().equals(empresaId)) throw new RegraNegocioException("O departamento não pertence à empresa.");
        }
        if (req.salarioMinimo() != null && req.salarioMaximo() != null && req.salarioMinimo().compareTo(req.salarioMaximo()) > 0) {
            throw new RegraNegocioException("O piso salarial do cargo não pode ser maior que o teto.");
        }
        String nome = req.nome().trim();
        if (cargos.nomeEmUso(empresaId, nome, c.getId())) throw new RegraNegocioException("Já existe cargo com este nome na empresa.");
        c.setDepartamento(dep);
        c.setNome(nome);
        c.setCbo(Texto.vazio(req.cbo()) ? null : Documentos.digitos(req.cbo()));
        c.setDescricao(Texto.limpo(req.descricao()));
        c.setSalarioMinimo(req.salarioMinimo());
        c.setSalarioMaximo(req.salarioMaximo());
        c.setComissionado(req.comissionado());
    }

    public Cargo cargo(Long id) {
        Cargo c = cargos.findById(id).orElseThrow(() -> new NaoEncontradoException("Cargo", id));
        ctx.exigirEmpresa(c.getEmpresa().getId());
        return c;
    }

    // =========================== FERIADO ===========================

    @Transactional(readOnly = true)
    public List<FeriadoResposta> listarFeriados(Long empresaId) {
        Long filtro = ctx.filtroEmpresa(empresaId);
        List<Feriado> lista = filtro == null ? feriados.todos() : feriados.daEmpresa(filtro);
        return lista.stream().map(FeriadoResposta::de).toList();
    }

    @Transactional
    public FeriadoResposta salvarFeriado(Long id, FeriadoRequisicao req) {
        Feriado f = id == null ? new Feriado() : feriados.findById(id).orElseThrow(() -> new NaoEncontradoException("Feriado", id));
        Long empresaId = ctx.isAdmin() ? req.empresaId() : ctx.empresaId();
        if (id != null) exigirEdicaoFeriado(f);
        if (empresaId != null) empresas.carregar(empresaId);
        f.setEmpresaId(empresaId);
        f.setData(req.data());
        f.setDescricao(req.descricao().trim());
        f.setRecorrente(req.recorrente());
        return FeriadoResposta.de(feriados.save(f));
    }

    @Transactional
    public void excluirFeriado(Long id) {
        Feriado f = feriados.findById(id).orElseThrow(() -> new NaoEncontradoException("Feriado", id));
        exigirEdicaoFeriado(f);
        feriados.delete(f);
    }

    private void exigirEdicaoFeriado(Feriado f) {
        if (f.getEmpresaId() == null && !ctx.isAdmin()) {
            throw new AcessoNegadoException("Somente administradores alteram feriados nacionais.");
        }
        if (f.getEmpresaId() != null) ctx.exigirEmpresa(f.getEmpresaId());
    }

    // =========================== COMUM ===========================

    private Empresa empresaAtiva(Long empresaId) {
        Empresa e = empresas.carregar(empresaId);
        if (e.getStatus() != Status.ATIVO) throw new RegraNegocioException("A empresa está inativa.");
        return e;
    }
}
