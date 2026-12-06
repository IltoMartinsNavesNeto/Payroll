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
@Table(name = "empresa")
public class Empresa extends BaseEntity {
    private String razaoSocial;
    private String nomeFantasia;
    private String cnpj;
    private String inscricaoEstadual;
    private String cnae;
    @Enumerated(EnumType.STRING)
    private RegimeTributario regimeTributario;
    private String email;
    private String telefone;
    @Embedded
    private Endereco endereco = new Endereco();
    @Enumerated(EnumType.STRING)
    private Status status = Status.ATIVO;

    public String getNomeExibicao() {
        return nomeFantasia != null && !nomeFantasia.isBlank() ? nomeFantasia : razaoSocial;
    }
}
