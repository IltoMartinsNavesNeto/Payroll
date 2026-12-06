package br.com.payroll.organizacao;

import br.com.payroll.common.BaseEntity;
import br.com.payroll.common.Endereco;
import br.com.payroll.common.Status;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "filial")
public class Filial extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Empresa empresa;
    private String nome;
    private String cnpj;
    private String inscricaoEstadual;
    private boolean matriz;
    private String email;
    private String telefone;
    @Embedded
    private Endereco endereco = new Endereco();
    @Enumerated(EnumType.STRING)
    private Status status = Status.ATIVO;
}
