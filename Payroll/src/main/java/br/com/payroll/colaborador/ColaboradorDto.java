package br.com.payroll.colaborador;

import br.com.payroll.common.Status;
import br.com.payroll.organizacao.OrganizacaoDto.EnderecoDto;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Map;

public final class ColaboradorDto {
    private ColaboradorDto() {
    }

    public record Admissao(@NotNull Long empresaId, @NotNull Long filialId, Long departamentoId, @NotNull Long cargoId,
                           Long gestorId, @NotBlank @Size(max = 150) String nome, @Size(max = 150) String nomeSocial,
                           @NotBlank String cpf, String rg, String pis, @NotNull @Past LocalDate dataNascimento,
                           Sexo sexo, EstadoCivil estadoCivil, @Email String email, String telefone,
                           EnderecoDto endereco, @NotNull LocalDate dataAdmissao,
                           @NotNull TipoColaborador tipoColaborador, @NotNull TipoContrato tipoContrato,
                           boolean contratoExperiencia, @Positive BigDecimal jornadaSemanal,
                           @NotNull @Positive BigDecimal salario, String banco, String agencia, String conta,
                           String chavePix, Map<String, Object> camposExtras) {
    }

    /** Dados cadastrais. Lotação, cargo e salário mudam só por movimentação/alteração salarial. */
    public record Atualizacao(@NotBlank @Size(max = 150) String nome, @Size(max = 150) String nomeSocial,
                              @NotBlank String cpf, String rg, String pis, @NotNull @Past LocalDate dataNascimento,
                              Sexo sexo, EstadoCivil estadoCivil, @Email String email, String telefone,
                              EnderecoDto endereco, @NotNull @Positive BigDecimal jornadaSemanal, String banco,
                              String agencia, String conta, String chavePix, Map<String, Object> camposExtras) {
    }

    public record Resumo(Long id, String matricula, String nome, String cpf, Long empresaId, String empresaNome,
                         String filialNome, String departamentoNome, String cargoNome, Situacao situacao,
                         TipoContrato tipoContrato, LocalDate dataAdmissao, BigDecimal salario, Long fotoVersao) {
        public static Resumo de(Colaborador c) {
            return new Resumo(c.getId(), c.getMatricula(), c.getNome(), c.getCpf(), c.getEmpresa().getId(),
                    c.getEmpresa().getNomeExibicao(), c.getFilial().getNome(),
                    c.getDepartamento() == null ? null : c.getDepartamento().getNome(), c.getCargo().getNome(),
                    c.getSituacao(), c.getTipoContrato(), c.getDataAdmissao(), c.getSalario(), c.getFotoVersao());
        }
    }

    public record Detalhe(Long id, String matricula, Long empresaId, String empresaNome, Long filialId, String filialNome,
                          Long departamentoId, String departamentoNome, Long cargoId, String cargoNome,
                          Long gestorId, String gestorNome, String nome, String nomeSocial, String cpf, String rg,
                          String pis, LocalDate dataNascimento, Integer idade, Sexo sexo, EstadoCivil estadoCivil,
                          String email, String telefone, EnderecoDto endereco, LocalDate dataAdmissao,
                          long tempoEmpresaMeses, TipoColaborador tipoColaborador, TipoContrato tipoContrato,
                          boolean contratoExperiencia, LocalDate fimExperiencia1, LocalDate fimExperiencia2,
                          BigDecimal jornadaSemanal, BigDecimal salario, Situacao situacao,
                          LocalDate dataDesligamento, String banco, String agencia, String conta, String chavePix,
                          Map<String, Object> camposExtras, LocalDateTime criadoEm, String criadoPor,
                          LocalDateTime atualizadoEm, String atualizadoPor, Long fotoVersao) {
    }

    // ---------------- Salário ----------------
    public record AlteracaoSalarial(@NotNull @Positive BigDecimal salarioNovo, @NotNull LocalDate dataVigencia,
                                    @NotNull MotivoDeSalario motivo, String observacao) {
    }

    public record Rejeicao(@NotBlank String motivo) {
    }

    public record HistoricoSalarialResposta(Long id, Long colaboradorId, String colaboradorNome, BigDecimal salarioAnterior,
                                            BigDecimal salarioNovo, BigDecimal percentual, LocalDate dataVigencia,
                                            MotivoDeSalario motivo, String observacao, StatusAlteracaoSalarial status,
                                            String solicitadoPor, LocalDateTime solicitadoEm, String aprovadoPor,
                                            LocalDateTime dataAprovacao, String motivoRejeicao) {
        public static HistoricoSalarialResposta de(HistoricoSalarial h, String colaboradorNome) {
            return new HistoricoSalarialResposta(h.getId(), h.getColaboradorId(), colaboradorNome, h.getSalarioAnterior(),
                    h.getSalarioNovo(), h.getPercentual(), h.getDataVigencia(), h.getMotivo(), h.getObservacao(),
                    h.getStatus(), h.getCriadoPor(), h.getCriadoEm(), h.getAprovadoPor(), h.getDataAprovacao(),
                    h.getMotivoRejeicao());
        }
    }

    // ---------------- Movimentação ----------------
    public record MovimentacaoRequisicao(@NotNull LocalDate dataEfetiva, Long filialId, Long departamentoId,
                                         Long cargoId, Long gestorId, boolean removerGestor,
                                         @Positive BigDecimal novoSalario, String observacao) {
    }

    public record MovimentacaoResposta(Long id, TipoMovimentacao tipo, LocalDate dataEfetiva, String filialAnterior,
                                       String filialNova, String departamentoAnterior, String departamentoNovo,
                                       String cargoAnterior, String cargoNovo, String gestorAnterior,
                                       String gestorNovo, String observacao, String registradoPor,
                                       LocalDateTime registradoEm) {
    }

    // ---------------- Afastamento ----------------
    public record AfastamentoRequisicao(@NotNull TipoAfastamento tipo, @NotNull LocalDate dataInicio, LocalDate dataFim,
                                        @Size(max = 10) String cid, String observacao) {
    }

    public record Encerramento(@NotNull LocalDate dataFim) {
    }

    public record AfastamentoResposta(Long id, TipoAfastamento tipo, LocalDate dataInicio, LocalDate dataFim,
                                      Long dias, String cid, boolean encaminhadoInss, String observacao) {
        public static AfastamentoResposta de(Afastamento a) {
            Long dias = a.getDataFim() == null ? null
                    : java.time.temporal.ChronoUnit.DAYS.between(a.getDataInicio(), a.getDataFim()) + 1;
            return new AfastamentoResposta(a.getId(), a.getTipo(), a.getDataInicio(), a.getDataFim(), dias, a.getCid(),
                    a.isEncaminhadoInss(), a.getObservacao());
        }
    }

    // ---------------- Férias ----------------
    public record ProgramacaoFerias(Long periodoAquisitivoId, @NotNull LocalDate dataInicio, @NotNull @Min(1) Integer dias,
                                    @Min(0) Integer diasAbono, boolean adiantarDecimoTerceiro, String observacao) {
    }

    public record Faltas(@NotNull @Min(0) Integer faltasInjustificadas) {
    }

    public record PeriodoResposta(Long id, LocalDate inicio, LocalDate fim, LocalDate limiteConcessao,
                                  int faltasInjustificadas, int diasDireito, int diasProgramados, int diasAbono,
                                  int saldo, StatusPeriodoAquisitivo status) {
        public static PeriodoResposta de(PeriodoAquisitivo p) {
            return new PeriodoResposta(p.getId(), p.getInicio(), p.getFim(), p.getLimiteConcessao(),
                    p.getFaltasInjustificadas(), p.getDiasDireito(), p.getDiasProgramados(), p.getDiasAbono(),
                    p.saldo(), p.getStatus());
        }
    }

    public record FeriasResposta(Long id, Long periodoAquisitivoId, LocalDate dataInicio, LocalDate dataFim, int dias,
                                 int diasAbono, boolean adiantarDecimoTerceiro, boolean emDobro, StatusFerias status,
                                 String observacao) {
        public static FeriasResposta de(Ferias f) {
            return new FeriasResposta(f.getId(), f.getPeriodoAquisitivoId(), f.getDataInicio(), f.getDataFim(),
                    f.getDias(), f.getDiasAbono(), f.isAdiantarDecimoTerceiro(), f.isEmDobro(), f.getStatus(),
                    f.getObservacao());
        }
    }

    // ---------------- Desligamento ----------------
    public record DesligamentoRequisicao(@NotNull LocalDate dataDesligamento, @NotNull MotivoDesligamento motivo,
                                         @NotNull AvisoPrevio avisoPrevio, String observacao) {
    }

    public record DesligamentoResposta(Long id, LocalDate dataDesligamento, MotivoDesligamento motivo,
                                       AvisoPrevio avisoPrevio, int diasAviso, LocalDate dataProjetada,
                                       LocalDate prazoPagamento, String observacao, boolean cancelado) {
        public static DesligamentoResposta de(Desligamento d) {
            return new DesligamentoResposta(d.getId(), d.getDataDesligamento(), d.getMotivo(), d.getAvisoPrevio(),
                    d.getDiasAviso(), d.getDataProjetada(), d.getPrazoPagamento(), d.getObservacao(), d.isCancelado());
        }
    }

    // ---------------- Dependente ----------------
    public record DependenteRequisicao(@NotBlank @Size(max = 150) String nome, String cpf,
                                       @NotNull @PastOrPresent LocalDate dataNascimento, @NotNull Parentesco parentesco,
                                       boolean dependenteIrrf, boolean dependenteSalarioFamilia, boolean universitario,
                                       Boolean ativo) {
    }

    public record DependenteResposta(Long id, String nome, String cpf, LocalDate dataNascimento, int idade,
                                     Parentesco parentesco, boolean dependenteIrrf, boolean dependenteSalarioFamilia,
                                     boolean universitario, boolean ativo) {
        public static DependenteResposta de(Dependente d) {
            return new DependenteResposta(d.getId(), d.getNome(), d.getCpf(), d.getDataNascimento(),
                    RegrasTrabalhistas.idade(d.getDataNascimento(), LocalDate.now()), d.getParentesco(),
                    d.isDependenteIrrf(), d.isDependenteSalarioFamilia(), d.isUniversitario(), d.isAtivo());
        }
    }

    // ---------------- Campos personalizados ----------------
    public record CampoRequisicao(Long empresaId, @NotNull br.com.payroll.automacao.EntidadeAutomacao entidade,
                                  @NotBlank @Pattern(regexp = "[a-zA-Z][a-zA-Z0-9_]{0,49}",
                                          message = "use letras, números e _ (começando por letra)") String chave,
                                  @NotBlank @Size(max = 100) String rotulo, @NotNull TipoCampo tipo, String opcoes,
                                  boolean obrigatorio, Boolean ativo, Integer ordem) {
    }

    public record CampoResposta(Long id, Long empresaId, br.com.payroll.automacao.EntidadeAutomacao entidade,
                                String chave, String rotulo, TipoCampo tipo, String opcoes, boolean obrigatorio,
                                boolean ativo, int ordem) {
        public static CampoResposta de(CampoPersonalizado c) {
            return new CampoResposta(c.getId(), c.getEmpresaId(), c.getEntidade(), c.getChave(), c.getRotulo(),
                    c.getTipo(), c.getOpcoes(), c.isObrigatorio(), c.isAtivo(), c.getOrdem());
        }
    }

    public record StatusDto(Status status) {
    }
}
