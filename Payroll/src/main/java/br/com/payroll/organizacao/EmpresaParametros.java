package br.com.payroll.organizacao;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.annotation.LastModifiedBy;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Parâmetros que calibram as regras de RH de cada empresa. */
@Getter
@Setter
@Entity
@Table(name = "empresa_parametro")
@EntityListeners(AuditingEntityListener.class)
public class EmpresaParametros {
    @Id
    private Long empresaId;
    private BigDecimal salarioMinimo;
    private BigDecimal jornadaSemanalPadrao = new BigDecimal("44");
    private BigDecimal jornadaMaximaClt = new BigDecimal("44");
    private BigDecimal jornadaMaximaEstagio = new BigDecimal("30");
    private BigDecimal jornadaMaximaAprendiz = new BigDecimal("30");
    private Integer idadeMinimaAdmissao = 16;
    private Integer idadeMinimaAprendiz = 14;
    private Integer idadeMaximaAprendiz = 24;
    private Integer diasRetroativosAdmissao = 30;
    private Integer diasExperiencia1 = 45;
    private Integer diasExperiencia2 = 45;
    private boolean exigirSalarioNaFaixaDoCargo = true;
    private boolean permitirReducaoSalarial = false;
    private BigDecimal percentualReajusteSemAprovacao = new BigDecimal("20");
    private boolean empresaCidada = false;
    private Integer antecedenciaMinimaFeriasDias = 30;
    private boolean bloquearFeriasSemAntecedencia = false;
    private boolean permitirFeriasFracionadas = true;
    private Integer diasAlertaFimExperiencia = 5;
    private Integer diasAlertaFeriasVencendo = 60;
    private Integer prazoPagamentoRescisaoDias = 10;
    private Integer diasBloqueioReadmissao = 90;
    private String prefixoMatricula = "";
    private Long proximaMatricula = 1L;
    private boolean revisado = false;
    @LastModifiedDate
    private LocalDateTime atualizadoEm;
    @LastModifiedBy
    private String atualizadoPor;
}
