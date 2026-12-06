package br.com.payroll.organizacao;

import br.com.payroll.colaborador.Colaborador;
import br.com.payroll.common.BaseEntity;
import br.com.payroll.common.Status;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "departamento")
public class Departamento extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Empresa empresa;
    @ManyToOne(fetch = FetchType.LAZY)
    private Filial filial;
    @ManyToOne(fetch = FetchType.LAZY)
    private Departamento departamentoPai;
    @ManyToOne(fetch = FetchType.LAZY)
    private Colaborador responsavel;
    private String nome;
    private String codigo;
    private String centroCusto;
    @Enumerated(EnumType.STRING)
    private Status status = Status.ATIVO;
}
