package br.com.payroll.colaborador;

import br.com.payroll.common.BaseEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

@Getter
@Setter
@Entity
@Table(name = "desligamento")
public class Desligamento extends BaseEntity {
    private Long colaboradorId;
    private LocalDate dataDesligamento;
    @Enumerated(EnumType.STRING)
    private MotivoDesligamento motivo;
    @Enumerated(EnumType.STRING)
    private AvisoPrevio avisoPrevio;
    private Integer diasAviso;
    private LocalDate dataProjetada;
    private LocalDate prazoPagamento;
    private String observacao;
    private boolean cancelado;
}
