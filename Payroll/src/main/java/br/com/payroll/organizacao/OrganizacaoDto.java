package br.com.payroll.organizacao;

import br.com.payroll.common.Endereco;
import br.com.payroll.common.Status;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDate;

public final class OrganizacaoDto {
    private OrganizacaoDto() {
    }

    public record EnderecoDto(String cep, String logradouro, String numero, String complemento, String bairro,
                              String cidade, String uf) {
        public static EnderecoDto de(Endereco e) {
            return e == null ? null : new EnderecoDto(e.getCep(), e.getLogradouro(), e.getNumero(), e.getComplemento(),
                    e.getBairro(), e.getCidade(), e.getUf());
        }

        public Endereco entidade() {
            String c = cep == null ? null : cep.replaceAll("\\D", "");
            return new Endereco(c == null || c.isEmpty() ? null : c, logradouro, numero, complemento, bairro, cidade,
                    uf == null || uf.isBlank() ? null : uf.toUpperCase());
        }
    }

    // ---------------- Empresa ----------------
    public record EmpresaRequisicao(@NotBlank @Size(max = 150) String razaoSocial, @Size(max = 150) String nomeFantasia,
                                    @NotBlank String cnpj, String inscricaoEstadual, String cnae,
                                    @NotNull RegimeTributario regimeTributario, @Email String email, String telefone,
                                    EnderecoDto endereco) {
    }

    public record EmpresaResposta(Long id, String razaoSocial, String nomeFantasia, String cnpj, String inscricaoEstadual,
                                  String cnae, RegimeTributario regimeTributario, String email, String telefone,
                                  EnderecoDto endereco, Status status) {
        public static EmpresaResposta de(Empresa e) {
            return new EmpresaResposta(e.getId(), e.getRazaoSocial(), e.getNomeFantasia(), e.getCnpj(),
                    e.getInscricaoEstadual(), e.getCnae(), e.getRegimeTributario(), e.getEmail(), e.getTelefone(),
                    EnderecoDto.de(e.getEndereco()), e.getStatus());
        }
    }

    public record Parametros(@NotNull @Positive BigDecimal salarioMinimo,
                             @NotNull @Positive BigDecimal jornadaSemanalPadrao,
                             @NotNull @Positive BigDecimal jornadaMaximaClt,
                             @NotNull @Positive BigDecimal jornadaMaximaEstagio,
                             @NotNull @Positive BigDecimal jornadaMaximaAprendiz,
                             @NotNull Integer idadeMinimaAdmissao, @NotNull Integer idadeMinimaAprendiz,
                             @NotNull Integer idadeMaximaAprendiz, @NotNull @PositiveOrZero Integer diasRetroativosAdmissao,
                             @NotNull @Positive Integer diasExperiencia1, @NotNull @PositiveOrZero Integer diasExperiencia2,
                             boolean exigirSalarioNaFaixaDoCargo, boolean permitirReducaoSalarial,
                             @NotNull @PositiveOrZero BigDecimal percentualReajusteSemAprovacao,
                             boolean empresaCidada, @NotNull @PositiveOrZero Integer antecedenciaMinimaFeriasDias,
                             boolean bloquearFeriasSemAntecedencia, boolean permitirFeriasFracionadas,
                             @NotNull @PositiveOrZero Integer diasAlertaFimExperiencia,
                             @NotNull @PositiveOrZero Integer diasAlertaFeriasVencendo,
                             @NotNull @Positive Integer prazoPagamentoRescisaoDias,
                             @NotNull @PositiveOrZero Integer diasBloqueioReadmissao,
                             @Size(max = 10) String prefixoMatricula, @NotNull @Positive Long proximaMatricula,
                             boolean revisado) {
        public static Parametros de(EmpresaParametros p) {
            return new Parametros(p.getSalarioMinimo(), p.getJornadaSemanalPadrao(), p.getJornadaMaximaClt(),
                    p.getJornadaMaximaEstagio(), p.getJornadaMaximaAprendiz(), p.getIdadeMinimaAdmissao(),
                    p.getIdadeMinimaAprendiz(), p.getIdadeMaximaAprendiz(), p.getDiasRetroativosAdmissao(),
                    p.getDiasExperiencia1(), p.getDiasExperiencia2(), p.isExigirSalarioNaFaixaDoCargo(),
                    p.isPermitirReducaoSalarial(), p.getPercentualReajusteSemAprovacao(), p.isEmpresaCidada(),
                    p.getAntecedenciaMinimaFeriasDias(), p.isBloquearFeriasSemAntecedencia(),
                    p.isPermitirFeriasFracionadas(), p.getDiasAlertaFimExperiencia(), p.getDiasAlertaFeriasVencendo(),
                    p.getPrazoPagamentoRescisaoDias(), p.getDiasBloqueioReadmissao(), p.getPrefixoMatricula(),
                    p.getProximaMatricula(), p.isRevisado());
        }
    }

    // ---------------- Filial ----------------
    public record FilialRequisicao(@NotNull Long empresaId, @NotBlank @Size(max = 150) String nome, @NotBlank String cnpj,
                                   String inscricaoEstadual, @Email String email, String telefone, EnderecoDto endereco) {
    }

    public record FilialResposta(Long id, Long empresaId, String empresaNome, String nome, String cnpj,
                                 String inscricaoEstadual, boolean matriz, String email, String telefone,
                                 EnderecoDto endereco, Status status) {
        public static FilialResposta de(Filial f) {
            return new FilialResposta(f.getId(), f.getEmpresa().getId(), f.getEmpresa().getNomeExibicao(), f.getNome(),
                    f.getCnpj(), f.getInscricaoEstadual(), f.isMatriz(), f.getEmail(), f.getTelefone(),
                    EnderecoDto.de(f.getEndereco()), f.getStatus());
        }
    }

    // ---------------- Departamento ----------------
    public record DepartamentoRequisicao(@NotNull Long empresaId, Long filialId, Long departamentoPaiId, Long responsavelId,
                                         @NotBlank @Size(max = 120) String nome, @Size(max = 30) String codigo,
                                         @Size(max = 30) String centroCusto) {
    }

    public record DepartamentoResposta(Long id, Long empresaId, String empresaNome, Long filialId, String filialNome,
                                       Long departamentoPaiId, String departamentoPaiNome, Long responsavelId,
                                       String responsavelNome, String nome, String codigo, String centroCusto,
                                       Status status) {
        public static DepartamentoResposta de(Departamento d) {
            return new DepartamentoResposta(d.getId(), d.getEmpresa().getId(), d.getEmpresa().getNomeExibicao(),
                    d.getFilial() == null ? null : d.getFilial().getId(),
                    d.getFilial() == null ? null : d.getFilial().getNome(),
                    d.getDepartamentoPai() == null ? null : d.getDepartamentoPai().getId(),
                    d.getDepartamentoPai() == null ? null : d.getDepartamentoPai().getNome(),
                    d.getResponsavel() == null ? null : d.getResponsavel().getId(),
                    d.getResponsavel() == null ? null : d.getResponsavel().getNome(),
                    d.getNome(), d.getCodigo(), d.getCentroCusto(), d.getStatus());
        }
    }

    // ---------------- Cargo ----------------
    public record CargoRequisicao(@NotNull Long empresaId, Long departamentoId, @NotBlank @Size(max = 120) String nome,
                                  @Pattern(regexp = "^$|\\d{4}-?\\d{2}", message = "CBO deve ter 6 dígitos") String cbo,
                                  String descricao, @PositiveOrZero BigDecimal salarioMinimo,
                                  @PositiveOrZero BigDecimal salarioMaximo, boolean comissionado) {
    }

    public record CargoResposta(Long id, Long empresaId, String empresaNome, Long departamentoId, String departamentoNome,
                                String nome, String cbo, String descricao, BigDecimal salarioMinimo,
                                BigDecimal salarioMaximo, boolean comissionado, Status status) {
        public static CargoResposta de(Cargo c) {
            return new CargoResposta(c.getId(), c.getEmpresa().getId(), c.getEmpresa().getNomeExibicao(),
                    c.getDepartamento() == null ? null : c.getDepartamento().getId(),
                    c.getDepartamento() == null ? null : c.getDepartamento().getNome(),
                    c.getNome(), c.getCbo(), c.getDescricao(), c.getSalarioMinimo(), c.getSalarioMaximo(),
                    c.isComissionado(), c.getStatus());
        }
    }

    // ---------------- Feriado ----------------
    public record FeriadoRequisicao(Long empresaId, @NotNull LocalDate data, @NotBlank @Size(max = 120) String descricao,
                                    boolean recorrente) {
    }

    public record FeriadoResposta(Long id, Long empresaId, LocalDate data, String descricao, boolean recorrente) {
        public static FeriadoResposta de(Feriado f) {
            return new FeriadoResposta(f.getId(), f.getEmpresaId(), f.getData(), f.getDescricao(), f.isRecorrente());
        }
    }
}
