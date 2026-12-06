package br.com.payroll.automacao;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@Entity
@Table(name = "email_saida")
public class EmailSaida {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String para;
    private String assunto;
    private String corpo;
    private String status = "PENDENTE";
    private String erro;
    private Integer tentativas = 0;
    private LocalDateTime criadoEm = LocalDateTime.now();
    private LocalDateTime enviadoEm;
}
