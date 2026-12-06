package br.com.payroll.organizacao;

import br.com.payroll.common.BaseEntity;
import br.com.payroll.common.Status;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
@Entity
@Table(name = "cargo")
public class Cargo extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Empresa empresa;
    @ManyToOne(fetch = FetchType.LAZY)
    private Departamento departamento;
    private String nome;
    private String cbo;
    private String descricao;
    private BigDecimal salarioMinimo;
    private BigDecimal salarioMaximo;
    private boolean comissionado;
    @Enumerated(EnumType.STRING)
    private Status status = Status.ATIVO;
}
