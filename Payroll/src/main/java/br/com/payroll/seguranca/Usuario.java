package br.com.payroll.seguranca;

import br.com.payroll.common.BaseEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@Entity
@Table(name = "usuario")
public class Usuario extends BaseEntity {
    private String nome;
    private String email;
    private String senhaHash;
    @Enumerated(EnumType.STRING)
    private Papel papel;
    private Long empresaId;
    private Long colaboradorId;
    private boolean ativo = true;
    private LocalDateTime ultimoAcesso;
}
