package br.com.payroll.colaborador;

import br.com.payroll.common.BaseEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

@Getter
@Setter
@Entity
@Table(name = "dependente")
public class Dependente extends BaseEntity {
    private Long colaboradorId;
    private String nome;
    private String cpf;
    private LocalDate dataNascimento;
    @Enumerated(EnumType.STRING)
    private Parentesco parentesco;
    private boolean dependenteIrrf;
    private boolean dependenteSalarioFamilia;
    private boolean universitario;
    private boolean ativo = true;
}
