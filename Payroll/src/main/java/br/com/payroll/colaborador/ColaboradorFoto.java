package br.com.payroll.colaborador;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@Entity
@Table(name = "colaborador_foto")
public class ColaboradorFoto {
    @Id
    private Long colaboradorId;
    @Column(nullable = false)
    private byte[] conteudo;
    @Column(nullable = false)
    private String tipo;
    private int tamanho;
    @Column(nullable = false)
    private LocalDateTime atualizadoEm;
    private String atualizadoPor;
}
