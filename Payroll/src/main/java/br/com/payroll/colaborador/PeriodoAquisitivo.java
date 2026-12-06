package br.com.payroll.colaborador;

import br.com.payroll.common.BaseEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

@Getter
@Setter
@Entity
@Table(name = "periodo_aquisitivo")
public class PeriodoAquisitivo extends BaseEntity {
    private Long colaboradorId;
    private LocalDate inicio;
    private LocalDate fim;
    private LocalDate limiteConcessao;
    private Integer faltasInjustificadas = 0;
    private Integer diasDireito = 30;
    private Integer diasProgramados = 0;
    private Integer diasAbono = 0;
    @Enumerated(EnumType.STRING)
    private StatusPeriodoAquisitivo status;

    public int saldo() {
        return Math.max(0, diasDireito - diasProgramados - diasAbono);
    }
}
