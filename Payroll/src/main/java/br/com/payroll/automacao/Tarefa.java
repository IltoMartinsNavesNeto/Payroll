package br.com.payroll.automacao;

import br.com.payroll.seguranca.Papel;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Getter
@Setter
@Entity
@Table(name = "tarefa")
public class Tarefa {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long empresaId;
    private String titulo;
    private String descricao;
    private Long usuarioId;
    @Enumerated(EnumType.STRING)
    private Papel papel;
    @Enumerated(EnumType.STRING)
    private EntidadeAutomacao entidade;
    private Long registroId;
    private LocalDate prazo;
    private String status = "ABERTA";
    private LocalDateTime concluidaEm;
    private String concluidaPor;
    private LocalDateTime criadaEm = LocalDateTime.now();
}
