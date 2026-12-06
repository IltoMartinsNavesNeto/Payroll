package br.com.payroll.automacao;

/** Rotinas internas que as ações agendadas do sistema executam. */
public enum OperacaoSistema {
    ATUALIZAR_SITUACOES("Atualiza a situação (férias, afastado, desligado, ativo) pelas datas"),
    APLICAR_REAJUSTES("Aplica reajustes aprovados cuja vigência chegou"),
    GERAR_PERIODOS_AQUISITIVOS("Gera/atualiza períodos aquisitivos de férias"),
    ALERTA_FIM_EXPERIENCIA("Avisa RH e gestor sobre fim de contrato de experiência"),
    ALERTA_FERIAS_VENCENDO("Avisa o RH sobre férias perto do limite de concessão"),
    ENVIAR_EMAILS("Envia a fila de e-mails");

    private final String descricao;

    OperacaoSistema(String descricao) {
        this.descricao = descricao;
    }

    public String getDescricao() {
        return descricao;
    }
}
