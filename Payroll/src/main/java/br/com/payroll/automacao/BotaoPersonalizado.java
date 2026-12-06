package br.com.payroll.automacao;

import br.com.payroll.common.BaseEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "botao_personalizado")
public class BotaoPersonalizado extends BaseEntity {
    private Long empresaId;
    private String nome;
    private String descricao;
    @Enumerated(EnumType.STRING)
    private EntidadeAutomacao entidade;
    private String icone;
    private String cor;
    private String condicaoVisibilidade;
    private String papeis;
    private String mensagemConfirmacao;
    private String acoes = "[]";
    private Integer ordem = 0;
    private boolean ativo = true;
}
