package br.com.payroll.colaborador;

import br.com.payroll.automacao.EntidadeAutomacao;
import br.com.payroll.common.BaseEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "campo_personalizado")
public class CampoPersonalizado extends BaseEntity {
    private Long empresaId;
    @Enumerated(EnumType.STRING)
    private EntidadeAutomacao entidade;
    private String chave;
    private String rotulo;
    @Enumerated(EnumType.STRING)
    private TipoCampo tipo;
    private String opcoes;
    private boolean obrigatorio;
    private boolean ativo = true;
    private Integer ordem = 0;
}
