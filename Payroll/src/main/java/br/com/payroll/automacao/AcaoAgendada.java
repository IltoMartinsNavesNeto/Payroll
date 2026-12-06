package br.com.payroll.automacao;

import br.com.payroll.common.BaseEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@Entity
@Table(name = "acao_agendada")
public class AcaoAgendada extends BaseEntity {
    private Long empresaId;
    private String nome;
    private String descricao;
    private String cron;
    @Enumerated(EnumType.STRING)
    private OperacaoSistema operacaoSistema;
    @Enumerated(EnumType.STRING)
    private EntidadeAutomacao entidade;
    private String filtro;
    private String acoes = "[]";
    private boolean ativo = true;
    private boolean sistema;
    private LocalDateTime ultimaExecucao;
    private LocalDateTime proximaExecucao;
    @Enumerated(EnumType.STRING)
    private StatusExecucao ultimoStatus;
    private String ultimaMensagem;
}
