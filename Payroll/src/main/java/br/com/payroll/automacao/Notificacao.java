package br.com.payroll.automacao;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@Entity
@Table(name = "notificacao")
public class Notificacao {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long usuarioId;
    private String titulo;
    private String mensagem;
    @Enumerated(EnumType.STRING)
    private EntidadeAutomacao entidade;
    private Long registroId;
    private boolean lida;
    private LocalDateTime criadaEm = LocalDateTime.now();
}
