package br.com.payroll.colaborador;

import br.com.payroll.common.BaseEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Getter
@Setter
@Entity
@Table(name = "historico_salarial")
public class HistoricoSalarial extends BaseEntity {
    private Long colaboradorId;
    private BigDecimal salarioAnterior;
    private BigDecimal salarioNovo;
    private BigDecimal percentual;
    private LocalDate dataVigencia;
    @Enumerated(EnumType.STRING)
    private MotivoDeSalario motivo;
    private String observacao;
    @Enumerated(EnumType.STRING)
    private StatusAlteracaoSalarial status;
    private String aprovadoPor;
    private LocalDateTime dataAprovacao;
    private String motivoRejeicao;
}
