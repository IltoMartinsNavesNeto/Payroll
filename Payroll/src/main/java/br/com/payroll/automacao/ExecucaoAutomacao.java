package br.com.payroll.automacao;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@Entity
@Table(name = "execucao_automacao")
public class ExecucaoAutomacao {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long empresaId;
    @Enumerated(EnumType.STRING)
    private OrigemExecucao origem;
    private Long origemId;
    private String origemNome;
    @Enumerated(EnumType.STRING)
    private EntidadeAutomacao entidade;
    private Long registroId;
    @Enumerated(EnumType.STRING)
    private StatusExecucao status;
    private String mensagem;
    private String usuario;
    private LocalDateTime iniciadoEm;
    private Long duracaoMs;
}
