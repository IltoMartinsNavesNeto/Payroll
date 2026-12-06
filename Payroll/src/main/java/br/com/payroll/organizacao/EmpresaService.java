package br.com.payroll.organizacao;

import br.com.payroll.automacao.EntidadeAutomacao;
import br.com.payroll.automacao.EventoGatilho;
import br.com.payroll.automacao.MotorAutomacao;
import br.com.payroll.colaborador.ColaboradorRepository;
import br.com.payroll.common.*;
import br.com.payroll.organizacao.OrganizacaoDto.*;
import br.com.payroll.seguranca.ContextoSeguranca;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Service
public class EmpresaService {

    private final EmpresaRepository repo;
    private final EmpresaParametrosRepository parametrosRepo;
    private final FilialRepository filiais;
    private final EstadoRepository estados;
    private final ColaboradorRepository colaboradores;
    private final MotorAutomacao motor;
    private final ContextoSeguranca ctx;
    private final BigDecimal salarioMinimoPadrao;

    public EmpresaService(EmpresaRepository repo, EmpresaParametrosRepository parametrosRepo, FilialRepository filiais,
                          EstadoRepository estados, ColaboradorRepository colaboradores, MotorAutomacao motor,
                          ContextoSeguranca ctx,
                          @Value("${payroll.salario-minimo-padrao:1621.00}") BigDecimal salarioMinimoPadrao) {
        this.repo = repo;
        this.parametrosRepo = parametrosRepo;
        this.filiais = filiais;
        this.estados = estados;
        this.colaboradores = colaboradores;
        this.motor = motor;
        this.ctx = ctx;
        this.salarioMinimoPadrao = salarioMinimoPadrao;
    }

    @Transactional(readOnly = true)
    public List<EmpresaResposta> listar() {
        List<Empresa> lista = ctx.isAdmin() ? repo.findAllByOrderByRazaoSocial()
                : repo.findById(ctx.empresaId()).map(List::of).orElse(List.of());
        return lista.stream().map(EmpresaResposta::de).toList();
    }

    @Transactional(readOnly = true)
    public EmpresaResposta buscar(Long id) {
        return EmpresaResposta.de(carregar(id));
    }

    /** Cria a empresa, seus parâmetros padrão de RH e a filial matriz (mesmo CNPJ). */
    @Transactional
    public EmpresaResposta criar(EmpresaRequisicao req) {
        String cnpj = Documentos.digitos(req.cnpj());
        if (!Documentos.cnpjValido(cnpj)) throw new RegraNegocioException("CNPJ inválido.");
        if (repo.existsByCnpj(cnpj) || filiais.existsByCnpj(cnpj)) throw new RegraNegocioException("CNPJ já cadastrado.");
        Empresa e = new Empresa();
        e.setCnpj(cnpj);
        aplicar(e, req);
        motor.antes(EntidadeAutomacao.EMPRESA, EventoGatilho.CRIAR, e, null, null);
        repo.save(e);

        EmpresaParametros p = new EmpresaParametros();
        p.setEmpresaId(e.getId());
        p.setSalarioMinimo(salarioMinimoPadrao);
        parametrosRepo.save(p);

        Filial matriz = new Filial();
        matriz.setEmpresa(e);
        matriz.setNome(e.getNomeExibicao() + " - Matriz");
        matriz.setCnpj(cnpj);
        matriz.setInscricaoEstadual(e.getInscricaoEstadual());
        matriz.setMatriz(true);
        matriz.setEmail(e.getEmail());
        matriz.setTelefone(e.getTelefone());
        matriz.setEndereco(req.endereco() == null ? new Endereco() : req.endereco().entidade());
        filiais.save(matriz);

        motor.depois(EntidadeAutomacao.EMPRESA, EventoGatilho.CRIAR, e.getId(), e.getId(), null, null);
        return EmpresaResposta.de(e);
    }

    @Transactional
    public EmpresaResposta atualizar(Long id, EmpresaRequisicao req) {
        Empresa e = carregar(id);
        if (!Documentos.digitos(req.cnpj()).equals(e.getCnpj())) {
            throw new RegraNegocioException("O CNPJ não pode ser alterado. Cadastre uma nova empresa se a raiz mudou.");
        }
        Map<String, Object> anterior = motor.retrato(EntidadeAutomacao.EMPRESA, e);
        aplicar(e, req);
        motor.antes(EntidadeAutomacao.EMPRESA, EventoGatilho.ATUALIZAR, e, anterior, null);
        motor.depois(EntidadeAutomacao.EMPRESA, EventoGatilho.ATUALIZAR, e.getId(), e.getId(), anterior, null);
        return EmpresaResposta.de(e);
    }

    @Transactional
    public EmpresaResposta alterarStatus(Long id, Status status) {
        Empresa e = carregar(id);
        if (e.getStatus() == status) return EmpresaResposta.de(e);
        if (status == Status.INATIVO) {
            long ativos = colaboradores.contarAtivosPorEmpresa(id);
            if (ativos > 0) {
                throw new RegraNegocioException("A empresa possui " + ativos + " colaborador(es) não desligado(s). Desligue ou transfira antes de inativar.");
            }
        }
        Map<String, Object> anterior = motor.retrato(EntidadeAutomacao.EMPRESA, e);
        EventoGatilho evento = status == Status.INATIVO ? EventoGatilho.INATIVAR : EventoGatilho.REATIVAR;
        e.setStatus(status);
        motor.antes(EntidadeAutomacao.EMPRESA, evento, e, anterior, null);
        motor.depois(EntidadeAutomacao.EMPRESA, evento, id, id, anterior, null);
        return EmpresaResposta.de(e);
    }

    @Transactional(readOnly = true)
    public Parametros parametros(Long empresaId) {
        carregar(empresaId);
        return Parametros.de(obterParametros(empresaId));
    }

    @Transactional
    public Parametros atualizarParametros(Long empresaId, Parametros dto) {
        carregar(empresaId);
        validarParametros(dto);
        EmpresaParametros p = obterParametros(empresaId);
        p.setSalarioMinimo(dto.salarioMinimo());
        p.setJornadaSemanalPadrao(dto.jornadaSemanalPadrao());
        p.setJornadaMaximaClt(dto.jornadaMaximaClt());
        p.setJornadaMaximaEstagio(dto.jornadaMaximaEstagio());
        p.setJornadaMaximaAprendiz(dto.jornadaMaximaAprendiz());
        p.setIdadeMinimaAdmissao(dto.idadeMinimaAdmissao());
        p.setIdadeMinimaAprendiz(dto.idadeMinimaAprendiz());
        p.setIdadeMaximaAprendiz(dto.idadeMaximaAprendiz());
        p.setDiasRetroativosAdmissao(dto.diasRetroativosAdmissao());
        p.setDiasExperiencia1(dto.diasExperiencia1());
        p.setDiasExperiencia2(dto.diasExperiencia2());
        p.setExigirSalarioNaFaixaDoCargo(dto.exigirSalarioNaFaixaDoCargo());
        p.setPermitirReducaoSalarial(dto.permitirReducaoSalarial());
        p.setPercentualReajusteSemAprovacao(dto.percentualReajusteSemAprovacao());
        p.setEmpresaCidada(dto.empresaCidada());
        p.setAntecedenciaMinimaFeriasDias(dto.antecedenciaMinimaFeriasDias());
        p.setBloquearFeriasSemAntecedencia(dto.bloquearFeriasSemAntecedencia());
        p.setPermitirFeriasFracionadas(dto.permitirFeriasFracionadas());
        p.setDiasAlertaFimExperiencia(dto.diasAlertaFimExperiencia());
        p.setDiasAlertaFeriasVencendo(dto.diasAlertaFeriasVencendo());
        p.setPrazoPagamentoRescisaoDias(dto.prazoPagamentoRescisaoDias());
        p.setDiasBloqueioReadmissao(dto.diasBloqueioReadmissao());
        p.setPrefixoMatricula(dto.prefixoMatricula() == null ? "" : dto.prefixoMatricula().trim());
        p.setProximaMatricula(dto.proximaMatricula());
        p.setRevisado(true);
        return Parametros.de(p);
    }

    /** Limites legais que nenhum parâmetro pode furar. */
    private void validarParametros(Parametros d) {
        if (d.jornadaMaximaClt().compareTo(new BigDecimal("44")) > 0) {
            throw new RegraNegocioException("Jornada máxima CLT não pode passar de 44h semanais (CF, art. 7º, XIII).");
        }
        if (d.jornadaMaximaEstagio().compareTo(new BigDecimal("30")) > 0) {
            throw new RegraNegocioException("Jornada de estágio não pode passar de 30h semanais (Lei 11.788/2008, art. 10).");
        }
        if (d.jornadaSemanalPadrao().compareTo(d.jornadaMaximaClt()) > 0) {
            throw new RegraNegocioException("A jornada padrão não pode ser maior que a jornada máxima CLT.");
        }
        if (d.idadeMinimaAdmissao() < 16) {
            throw new RegraNegocioException("Idade mínima de admissão é 16 anos (CF, art. 7º, XXXIII).");
        }
        if (d.idadeMinimaAprendiz() < 14 || d.idadeMaximaAprendiz() > 24 || d.idadeMinimaAprendiz() > d.idadeMaximaAprendiz()) {
            throw new RegraNegocioException("Aprendiz deve ter entre 14 e 24 anos (CLT, art. 428).");
        }
        if (d.diasExperiencia1() + d.diasExperiencia2() > 90) {
            throw new RegraNegocioException("O contrato de experiência não pode passar de 90 dias somando a prorrogação (CLT, art. 445).");
        }
        if (d.percentualReajusteSemAprovacao().compareTo(new BigDecimal("100")) > 0) {
            throw new RegraNegocioException("Percentual de reajuste sem aprovação deve ficar entre 0 e 100.");
        }
    }

    public EmpresaParametros obterParametros(Long empresaId) {
        return parametrosRepo.findById(empresaId)
                .orElseThrow(() -> new NaoEncontradoException("Parâmetros da empresa", empresaId));
    }

    public Empresa carregar(Long id) {
        Empresa e = repo.findById(id).orElseThrow(() -> new NaoEncontradoException("Empresa", id));
        ctx.exigirEmpresa(e.getId());
        return e;
    }

    private void aplicar(Empresa e, EmpresaRequisicao req) {
        e.setRazaoSocial(req.razaoSocial().trim());
        e.setNomeFantasia(Texto.limpo(req.nomeFantasia()));
        e.setInscricaoEstadual(Texto.limpo(req.inscricaoEstadual()));
        e.setCnae(Texto.limpo(req.cnae()));
        e.setRegimeTributario(req.regimeTributario());
        e.setEmail(Texto.limpo(req.email()));
        e.setTelefone(Texto.limpo(req.telefone()));
        e.setEndereco(req.endereco() == null ? new Endereco() : req.endereco().entidade());
        validarUf(e.getEndereco(), estados);
    }

    static void validarUf(Endereco endereco, EstadoRepository estados) {
        if (endereco != null && endereco.getUf() != null && !estados.existsById(endereco.getUf())) {
            throw new RegraNegocioException("UF inválida: " + endereco.getUf());
        }
        if (endereco != null && endereco.getCep() != null && endereco.getCep().length() != 8) {
            throw new RegraNegocioException("CEP deve ter 8 dígitos.");
        }
    }
}
