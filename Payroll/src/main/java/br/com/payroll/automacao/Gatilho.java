package br.com.payroll.automacao;

import br.com.payroll.common.BaseEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "gatilho")
public class Gatilho extends BaseEntity {
    private Long empresaId;
    private String nome;
    private String descricao;
    @Enumerated(EnumType.STRING)
    private EntidadeAutomacao entidade;
    @Enumerated(EnumType.STRING)
    private EventoGatilho evento;
    @Enumerated(EnumType.STRING)
    private MomentoGatilho momento;
    private String condicao;
    private String camposMonitorados;
    private String acoes = "[]";
    private Integer ordem = 0;
    private boolean ativo = true;
}
