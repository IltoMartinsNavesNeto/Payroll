package br.com.payroll.colaborador;

import br.com.payroll.common.BaseEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

@Getter
@Setter
@Entity
@Table(name = "ferias")
public class Ferias extends BaseEntity {
    private Long colaboradorId;
    private Long periodoAquisitivoId;
    private LocalDate dataInicio;
    private LocalDate dataFim;
    private Integer dias;
    private Integer diasAbono = 0;
    @Column(name = "adiantar_decimo_terceiro")
    private boolean adiantarDecimoTerceiro;
    private boolean emDobro;
    @Enumerated(EnumType.STRING)
    private StatusFerias status;
    private String observacao;
}
