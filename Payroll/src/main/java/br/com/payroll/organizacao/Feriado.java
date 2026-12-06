package br.com.payroll.organizacao;

import br.com.payroll.common.BaseEntity;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

/** empresaId nulo = feriado nacional. recorrente = repete todo ano no mesmo dia/mês. */
@Getter
@Setter
@Entity
@Table(name = "feriado")
public class Feriado extends BaseEntity {
    private Long empresaId;
    private LocalDate data;
    private String descricao;
    private boolean recorrente;

    public boolean cai(LocalDate dia) {
        return recorrente ? data.getMonth() == dia.getMonth() && data.getDayOfMonth() == dia.getDayOfMonth()
                : data.equals(dia);
    }
}
