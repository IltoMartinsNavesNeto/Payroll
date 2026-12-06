package br.com.payroll.automacao;

import java.util.EnumSet;
import java.util.Set;

import static br.com.payroll.automacao.EntidadeAutomacao.*;

/** Eventos de negócio que disparam gatilhos. */
public enum EventoGatilho {
    CRIAR("Cadastro criado", EnumSet.of(EMPRESA, FILIAL, DEPARTAMENTO, CARGO)),
    ATUALIZAR("Cadastro alterado", EnumSet.allOf(EntidadeAutomacao.class)),
    INATIVAR("Cadastro inativado", EnumSet.of(EMPRESA, FILIAL, DEPARTAMENTO, CARGO)),
    REATIVAR("Cadastro reativado", EnumSet.of(EMPRESA, FILIAL, DEPARTAMENTO, CARGO)),
    ADMITIR("Colaborador admitido", EnumSet.of(COLABORADOR)),
    ALTERAR_SALARIO("Alteração salarial registrada", EnumSet.of(COLABORADOR)),
    MOVIMENTAR("Promoção/transferência/troca de cargo, departamento ou gestor", EnumSet.of(COLABORADOR)),
    AFASTAR("Afastamento registrado", EnumSet.of(COLABORADOR)),
    PROGRAMAR_FERIAS("Férias programadas", EnumSet.of(COLABORADOR)),
    DESLIGAR("Colaborador desligado", EnumSet.of(COLABORADOR));

    private final String descricao;
    private final Set<EntidadeAutomacao> entidades;

    EventoGatilho(String descricao, Set<EntidadeAutomacao> entidades) {
        this.descricao = descricao;
        this.entidades = entidades;
    }

    public String getDescricao() {
        return descricao;
    }

    public boolean aceita(EntidadeAutomacao e) {
        return entidades.contains(e);
    }
}
