package br.com.payroll.colaborador;

import br.com.payroll.common.BaseEntity;
import br.com.payroll.common.Endereco;
import br.com.payroll.organizacao.Cargo;
import br.com.payroll.organizacao.Departamento;
import br.com.payroll.organizacao.Empresa;
import br.com.payroll.organizacao.Filial;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;

@Getter
@Setter
@Entity
@Table(name = "colaborador")
public class Colaborador extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Empresa empresa;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Filial filial;
    @ManyToOne(fetch = FetchType.LAZY)
    private Departamento departamento;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Cargo cargo;
    @ManyToOne(fetch = FetchType.LAZY)
    private Colaborador gestor;

    private String matricula;
    private String nome;
    private String nomeSocial;
    private String cpf;
    private String rg;
    private String pis;
    private LocalDate dataNascimento;
    @Enumerated(EnumType.STRING)
    private Sexo sexo;
    @Enumerated(EnumType.STRING)
    private EstadoCivil estadoCivil;
    private String email;
    private String telefone;
    @Embedded
    private Endereco endereco = new Endereco();

    private LocalDate dataAdmissao;
    @Enumerated(EnumType.STRING)
    private TipoColaborador tipoColaborador;
    @Enumerated(EnumType.STRING)
    private TipoContrato tipoContrato;
    private boolean contratoExperiencia;
    private LocalDate fimExperiencia1;
    private LocalDate fimExperiencia2;
    private BigDecimal jornadaSemanal;
    private BigDecimal salario;
    @Enumerated(EnumType.STRING)
    private Situacao situacao = Situacao.ATIVO;
    private LocalDate dataDesligamento;

    private String banco;
    private String agencia;
    private String conta;
    private String chavePix;

    /** JSON com os valores dos campos personalizados. */
    @Column(columnDefinition = "text")
    private String camposExtras;

    /** Marca de tempo da foto atual (null = sem foto). Usada também para invalidar cache. */
    private Long fotoVersao;
}
