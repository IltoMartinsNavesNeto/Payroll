package br.com.payroll.colaborador;

import br.com.payroll.common.BaseEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

@Getter
@Setter
@Entity
@Table(name = "movimentacao")
public class Movimentacao extends BaseEntity {
    private Long colaboradorId;
    @Enumerated(EnumType.STRING)
    private TipoMovimentacao tipo;
    private LocalDate dataEfetiva;
    private Long filialAnteriorId;
    private Long filialNovaId;
    private Long departamentoAnteriorId;
    private Long departamentoNovoId;
    private Long cargoAnteriorId;
    private Long cargoNovoId;
    private Long gestorAnteriorId;
    private Long gestorNovoId;
    private String observacao;
}
