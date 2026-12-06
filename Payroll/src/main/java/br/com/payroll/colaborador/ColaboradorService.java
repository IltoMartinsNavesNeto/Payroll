package br.com.payroll.colaborador;

import br.com.payroll.automacao.EntidadeAutomacao;
import br.com.payroll.automacao.EventoGatilho;
import br.com.payroll.automacao.MotorAutomacao;
import br.com.payroll.colaborador.ColaboradorDto.*;
import br.com.payroll.common.*;
import br.com.payroll.organizacao.*;
import br.com.payroll.organizacao.OrganizacaoDto.EnderecoDto;
import br.com.payroll.seguranca.ContextoSeguranca;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Map;

/** Admissão e manutenção do cadastro do colaborador. */
@Service
public class ColaboradorService {

    private static final DateTimeFormatter BR = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final Colaboradores colaboradores;
    private final ColaboradorRepository repo;
    private final EmpresaService empresas;
    private final EstruturaService estrutura;
    private final EmpresaParametrosRepository parametros;
    private final EstadoRepository estados;
    private final HistoricoSalarialRepository historico;
    private final MovimentacaoRepository movimentacoes;
    private final DesligamentoRepository desligamentos;
    private final FeriasService ferias;
    private final CampoPersonalizadoService campos;
    private final MotorAutomacao motor;
    private final ContextoSeguranca ctx;
    private final JsonUtil json;

    public ColaboradorService(Colaboradores colaboradores, ColaboradorRepository repo, EmpresaService empresas,
                              EstruturaService estrutura, EmpresaParametrosRepository parametros, EstadoRepository estados,
                              HistoricoSalarialRepository historico, MovimentacaoRepository movimentacoes,
                              DesligamentoRepository desligamentos, FeriasService ferias,
                              CampoPersonalizadoService campos, MotorAutomacao motor, ContextoSeguranca ctx, JsonUtil json) {
        this.colaboradores = colaboradores;
        this.repo = repo;
        this.empresas = empresas;
        this.estrutura = estrutura;
        this.parametros = parametros;
        this.estados = estados;
        this.historico = historico;
        this.movimentacoes = movimentacoes;
        this.desligamentos = desligamentos;
        this.ferias = ferias;
        this.campos = campos;
        this.motor = motor;
        this.ctx = ctx;
        this.json = json;
    }

    @Transactional(readOnly = true)
    public Page<Resumo> pesquisar(Long empresaId, Long filialId, Long departamentoId, Long cargoId, Situacao situacao,
                                  String busca, Pageable pageable) {
        String termo = "%" + (busca == null ? "" : busca.trim().toLowerCase().replaceAll("[.\\-/]", "")) + "%";
        if (busca != null && busca.matches(".*[a-zA-Z].*")) termo = "%" + busca.trim().toLowerCase() + "%";
        return repo.pesquisar(ctx.filtroEmpresa(empresaId), filialId, departamentoId, cargoId, situacao, termo, pageable)
                .map(Resumo::de);
    }

    @Transactional(readOnly = true)
    public Detalhe detalhe(Long id) {
        return detalhe(colaboradores.carregar(id));
    }

    // ------------------------------------------------------------------ admissão

    @Transactional
    public Detalhe admitir(Admissao req) {
        Empresa empresa = empresas.carregar(req.empresaId());
        if (empresa.getStatus() != Status.ATIVO) throw new RegraNegocioException("A empresa está inativa.");
        EmpresaParametros par = parametros.travar(empresa.getId())
                .orElseThrow(() -> new NaoEncontradoException("Parâmetros da empresa", empresa.getId()));
        LocalDate hoje = LocalDate.now();

        Filial filial = estrutura.filial(req.filialId());
        if (!filial.getEmpresa().getId().equals(empresa.getId())) throw new RegraNegocioException("A filial não pertence à empresa.");
        if (filial.getStatus() != Status.ATIVO) throw new RegraNegocioException("A filial está inativa.");
        Departamento departamento = validarDepartamento(req.departamentoId(), empresa.getId(), filial);
        Cargo cargo = validarCargo(req.cargoId(), empresa.getId());
        Colaborador gestor = validarGestor(req.gestorId(), empresa.getId(), null);

        String cpf = Documentos.digitos(req.cpf());
        if (!Documentos.cpfValido(cpf)) throw new RegraNegocioException("CPF inválido.");
        if (repo.cpfAtivoEmUso(empresa.getId(), cpf, null)) {
            throw new RegraNegocioException("Já existe colaborador ativo com este CPF nesta empresa.");
        }
        // Readmissão em até 90 dias após dispensa sem justa causa presume fraude (Portaria MTb 384/1992).
        repo.findFirstByEmpresaIdAndCpfAndSituacaoOrderByDataDesligamentoDesc(empresa.getId(), cpf, Situacao.DESLIGADO)
                .ifPresent(anterior -> desligamentos.findFirstByColaboradorIdAndCanceladoFalseOrderByIdDesc(anterior.getId())
                        .filter(d -> d.getMotivo() == MotivoDesligamento.SEM_JUSTA_CAUSA)
                        .filter(d -> req.dataAdmissao().isBefore(d.getDataDesligamento().plusDays(par.getDiasBloqueioReadmissao())))
                        .ifPresent(d -> {
                            throw new RegraNegocioException("Readmissão bloqueada: dispensado sem justa causa em "
                                    + d.getDataDesligamento().format(BR) + ". Aguarde " + par.getDiasBloqueioReadmissao()
                                    + " dias (Portaria MTb 384/1992).");
                        }));
        String pis = Texto.vazio(req.pis()) ? null : Documentos.digitos(req.pis());
        if (pis != null && !Documentos.pisValido(pis)) throw new RegraNegocioException("PIS/NIS inválido.");

        validarAdmissao(req, par, hoje);
        BigDecimal jornada = req.jornadaSemanal() == null ? par.getJornadaSemanalPadrao() : req.jornadaSemanal();
        validarJornada(req.tipoContrato(), jornada, par);
        SalarioService.validarValor(cargo, req.tipoContrato(), jornada, req.salario(), par);

        Colaborador c = new Colaborador();
        c.setEmpresa(empresa);
        c.setFilial(filial);
        c.setDepartamento(departamento);
        c.setCargo(cargo);
        c.setGestor(gestor);
        c.setCpf(cpf);
        c.setPis(pis);
        c.setDataAdmissao(req.dataAdmissao());
        c.setTipoColaborador(req.tipoColaborador());
        c.setTipoContrato(req.tipoContrato());
        c.setJornadaSemanal(jornada);
        c.setSalario(req.salario());
        c.setSituacao(Situacao.ATIVO);
        if (req.contratoExperiencia()) {
            c.setContratoExperiencia(true);
            c.setFimExperiencia1(req.dataAdmissao().plusDays(par.getDiasExperiencia1() - 1L));
            if (par.getDiasExperiencia2() > 0) {
                c.setFimExperiencia2(req.dataAdmissao().plusDays(par.getDiasExperiencia1() + par.getDiasExperiencia2() - 1L));
            }
        }
        aplicarDadosPessoais(c, req.nome(), req.nomeSocial(), req.rg(), req.dataNascimento(), req.sexo(), req.estadoCivil(),
                req.email(), req.telefone(), req.endereco(), req.banco(), req.agencia(), req.conta(), req.chavePix());
        c.setCamposExtras(json.escrever(campos.validar(EntidadeAutomacao.COLABORADOR, empresa.getId(), req.camposExtras())));
        c.setMatricula(proximaMatricula(par));

        motor.antes(EntidadeAutomacao.COLABORADOR, EventoGatilho.ADMITIR, c, null, null);
        repo.save(c);

        HistoricoSalarial h = new HistoricoSalarial();
        h.setColaboradorId(c.getId());
        h.setSalarioNovo(c.getSalario());
        h.setDataVigencia(c.getDataAdmissao());
        h.setMotivo(MotivoDeSalario.ADMISSAO);
        h.setStatus(StatusAlteracaoSalarial.APLICADO);
        h.setAprovadoPor(ctx.login());
        historico.save(h);

        Movimentacao m = new Movimentacao();
        m.setColaboradorId(c.getId());
        m.setTipo(TipoMovimentacao.ADMISSAO);
        m.setDataEfetiva(c.getDataAdmissao());
        m.setFilialNovaId(filial.getId());
        m.setDepartamentoNovoId(departamento == null ? null : departamento.getId());
        m.setCargoNovoId(cargo.getId());
        m.setGestorNovoId(gestor == null ? null : gestor.getId());
        movimentacoes.save(m);

        ferias.gerarPeriodos(c, hoje);
        motor.depois(EntidadeAutomacao.COLABORADOR, EventoGatilho.ADMITIR, c.getId(), empresa.getId(), null, null);
        return detalhe(c);
    }

    private void validarAdmissao(Admissao req, EmpresaParametros par, LocalDate hoje) {
        LocalDate adm = req.dataAdmissao();
        if (adm.isBefore(hoje.minusDays(par.getDiasRetroativosAdmissao()))) {
            throw new RegraNegocioException("Admissão retroativa acima do limite de " + par.getDiasRetroativosAdmissao()
                    + " dias configurado para a empresa.");
        }
        if (adm.isAfter(hoje.plusDays(90))) throw new RegraNegocioException("A admissão não pode ser programada para mais de 90 dias à frente.");

        int idade = RegrasTrabalhistas.idade(req.dataNascimento(), adm);
        TipoContrato tipo = req.tipoContrato();
        if (tipo == TipoContrato.APRENDIZ) {
            if (idade < par.getIdadeMinimaAprendiz() || idade > par.getIdadeMaximaAprendiz()) {
                throw new RegraNegocioException("Aprendiz deve ter entre " + par.getIdadeMinimaAprendiz() + " e "
                        + par.getIdadeMaximaAprendiz() + " anos (idade na admissão: " + idade + ").");
            }
        } else if (idade < par.getIdadeMinimaAdmissao()) {
            throw new RegraNegocioException("Idade mínima para admissão é " + par.getIdadeMinimaAdmissao() + " anos (idade na admissão: " + idade + ").");
        }

        if (tipo.regidoPelaClt() && req.tipoColaborador() != TipoColaborador.EMPREGADO) {
            throw new RegraNegocioException("Contratos CLT/aprendiz exigem o tipo de colaborador EMPREGADO.");
        }
        if ((tipo == TipoContrato.PJ || tipo == TipoContrato.AUTONOMO) && req.tipoColaborador() == TipoColaborador.EMPREGADO) {
            throw new RegraNegocioException("Contratos PJ/autônomo não podem ser do tipo EMPREGADO.");
        }
        if (req.contratoExperiencia() && tipo != TipoContrato.CLT_INDETERMINADO) {
            throw new RegraNegocioException("Contrato de experiência só se aplica a CLT por prazo indeterminado.");
        }
    }

    static void validarJornada(TipoContrato tipo, BigDecimal jornada, EmpresaParametros par) {
        BigDecimal maxima = switch (tipo) {
            case ESTAGIO -> par.getJornadaMaximaEstagio();
            case APRENDIZ -> par.getJornadaMaximaAprendiz();
            case PJ, AUTONOMO -> null;
            default -> par.getJornadaMaximaClt();
        };
        if (maxima != null && jornada.compareTo(maxima) > 0) {
            throw new RegraNegocioException("Jornada de " + jornada + "h excede o máximo de " + maxima + "h semanais para " + tipo + ".");
        }
    }

    private String proximaMatricula(EmpresaParametros par) {
        long numero = par.getProximaMatricula();
        String matricula;
        do {
            matricula = (par.getPrefixoMatricula() == null ? "" : par.getPrefixoMatricula()) + String.format("%06d", numero++);
        } while (matriculaExiste(par.getEmpresaId(), matricula));
        par.setProximaMatricula(numero);
        return matricula;
    }

    private boolean matriculaExiste(Long empresaId, String matricula) {
        return repo.existsByEmpresaIdAndMatricula(empresaId, matricula);
    }

    // ------------------------------------------------------------------ atualização cadastral

    @Transactional
    public Detalhe atualizar(Long id, Atualizacao req) {
        Colaborador c = colaboradores.carregar(id);
        EmpresaParametros par = colaboradores.parametros(c.getEmpresa().getId());
        String cpf = Documentos.digitos(req.cpf());
        if (!Documentos.cpfValido(cpf)) throw new RegraNegocioException("CPF inválido.");
        if (!cpf.equals(c.getCpf()) && repo.cpfAtivoEmUso(c.getEmpresa().getId(), cpf, id)) {
            throw new RegraNegocioException("Já existe colaborador ativo com este CPF nesta empresa.");
        }
        String pis = Texto.vazio(req.pis()) ? null : Documentos.digitos(req.pis());
        if (pis != null && !Documentos.pisValido(pis)) throw new RegraNegocioException("PIS/NIS inválido.");
        if (req.jornadaSemanal().compareTo(c.getJornadaSemanal()) != 0) {
            if (c.getSituacao() == Situacao.DESLIGADO) throw new RegraNegocioException("Não é possível alterar a jornada de um desligado.");
            validarJornada(c.getTipoContrato(), req.jornadaSemanal(), par);
            SalarioService.validarValor(c.getCargo(), c.getTipoContrato(), req.jornadaSemanal(), c.getSalario(), par);
        }
        Map<String, Object> anterior = motor.retrato(EntidadeAutomacao.COLABORADOR, c);
        c.setCpf(cpf);
        c.setPis(pis);
        c.setJornadaSemanal(req.jornadaSemanal());
        aplicarDadosPessoais(c, req.nome(), req.nomeSocial(), req.rg(), req.dataNascimento(), req.sexo(), req.estadoCivil(),
                req.email(), req.telefone(), req.endereco(), req.banco(), req.agencia(), req.conta(), req.chavePix());
        c.setCamposExtras(json.escrever(campos.validar(EntidadeAutomacao.COLABORADOR, c.getEmpresa().getId(), req.camposExtras())));
        motor.antes(EntidadeAutomacao.COLABORADOR, EventoGatilho.ATUALIZAR, c, anterior, null);
        motor.depois(EntidadeAutomacao.COLABORADOR, EventoGatilho.ATUALIZAR, id, c.getEmpresa().getId(), anterior, null);
        return detalhe(c);
    }

    private void aplicarDadosPessoais(Colaborador c, String nome, String nomeSocial, String rg, LocalDate nascimento,
                                      Sexo sexo, EstadoCivil estadoCivil, String email, String telefone,
                                      EnderecoDto endereco, String banco, String agencia, String conta, String pix) {
        c.setNome(nome.trim());
        c.setNomeSocial(Texto.limpo(nomeSocial));
        c.setRg(Texto.limpo(rg));
        c.setDataNascimento(nascimento);
        c.setSexo(sexo);
        c.setEstadoCivil(estadoCivil);
        c.setEmail(Texto.limpo(email) == null ? null : email.trim().toLowerCase());
        c.setTelefone(Texto.limpo(telefone));
        c.setEndereco(endereco == null ? new Endereco() : endereco.entidade());
        if (c.getEndereco().getUf() != null && !estados.existsById(c.getEndereco().getUf())) {
            throw new RegraNegocioException("UF inválida: " + c.getEndereco().getUf());
        }
        c.setBanco(Texto.limpo(banco));
        c.setAgencia(Texto.limpo(agencia));
        c.setConta(Texto.limpo(conta));
        c.setChavePix(Texto.limpo(pix));
    }

    // ------------------------------------------------------------------ validações de lotação

    Departamento validarDepartamento(Long departamentoId, Long empresaId, Filial filial) {
        if (departamentoId == null) return null;
        Departamento d = estrutura.departamento(departamentoId);
        if (!d.getEmpresa().getId().equals(empresaId)) throw new RegraNegocioException("O departamento não pertence à empresa.");
        if (d.getStatus() != Status.ATIVO) throw new RegraNegocioException("O departamento está inativo.");
        if (d.getFilial() != null && !d.getFilial().getId().equals(filial.getId())) {
            throw new RegraNegocioException("O departamento " + d.getNome() + " pertence a outra filial (" + d.getFilial().getNome() + ").");
        }
        return d;
    }

    Cargo validarCargo(Long cargoId, Long empresaId) {
        Cargo cargo = estrutura.cargo(cargoId);
        if (!cargo.getEmpresa().getId().equals(empresaId)) throw new RegraNegocioException("O cargo não pertence à empresa.");
        if (cargo.getStatus() != Status.ATIVO) throw new RegraNegocioException("O cargo está inativo.");
        return cargo;
    }

    Colaborador validarGestor(Long gestorId, Long empresaId, Colaborador subordinado) {
        if (gestorId == null) return null;
        Colaborador g = colaboradores.carregar(gestorId);
        if (!g.getEmpresa().getId().equals(empresaId)) throw new RegraNegocioException("O gestor deve ser da mesma empresa.");
        if (g.getSituacao() == Situacao.DESLIGADO) throw new RegraNegocioException("O gestor informado está desligado.");
        if (subordinado != null) {
            for (Colaborador x = g; x != null; x = x.getGestor()) {
                if (x.getId().equals(subordinado.getId())) {
                    throw new RegraNegocioException("Hierarquia inválida: o colaborador não pode ser gestor de quem o gerencia.");
                }
            }
        }
        return g;
    }

    // ------------------------------------------------------------------ resposta

    Detalhe detalhe(Colaborador c) {
        LocalDate hoje = LocalDate.now();
        LocalDate ref = c.getDataDesligamento() != null && c.getDataDesligamento().isBefore(hoje) ? c.getDataDesligamento() : hoje;
        return new Detalhe(c.getId(), c.getMatricula(), c.getEmpresa().getId(), c.getEmpresa().getNomeExibicao(),
                c.getFilial().getId(), c.getFilial().getNome(),
                c.getDepartamento() == null ? null : c.getDepartamento().getId(),
                c.getDepartamento() == null ? null : c.getDepartamento().getNome(),
                c.getCargo().getId(), c.getCargo().getNome(),
                c.getGestor() == null ? null : c.getGestor().getId(),
                c.getGestor() == null ? null : c.getGestor().getNome(),
                c.getNome(), c.getNomeSocial(), c.getCpf(), c.getRg(), c.getPis(), c.getDataNascimento(),
                RegrasTrabalhistas.idade(c.getDataNascimento(), hoje), c.getSexo(), c.getEstadoCivil(), c.getEmail(),
                c.getTelefone(), EnderecoDto.de(c.getEndereco()), c.getDataAdmissao(),
                RegrasTrabalhistas.mesesCompletos(c.getDataAdmissao(), ref), c.getTipoColaborador(), c.getTipoContrato(),
                c.isContratoExperiencia(), c.getFimExperiencia1(), c.getFimExperiencia2(), c.getJornadaSemanal(),
                c.getSalario(), c.getSituacao(), c.getDataDesligamento(), c.getBanco(), c.getAgencia(), c.getConta(),
                c.getChavePix(), json.mapa(c.getCamposExtras()), c.getCriadoEm(), c.getCriadoPor(), c.getAtualizadoEm(),
                c.getAtualizadoPor(), c.getFotoVersao());
    }
}
