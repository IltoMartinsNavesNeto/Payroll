package br.com.payroll.colaborador;

import br.com.payroll.common.BaseEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

@Getter
@Setter
@Entity
@Table(name = "afastamento")
public class Afastamento extends BaseEntity {
    private Long colaboradorId;
    @Enumerated(EnumType.STRING)
    private TipoAfastamento tipo;
    private LocalDate dataInicio;
    private LocalDate dataFim;
    private String cid;
    private boolean encaminhadoInss;
    private String observacao;

    public boolean ativoEm(LocalDate dia) {
        return !dataInicio.isAfter(dia) && (dataFim == null || !dataFim.isBefore(dia));
    }
}
