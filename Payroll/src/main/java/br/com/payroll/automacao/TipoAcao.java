package br.com.payroll.automacao;

import java.util.List;

/** Ações que gatilhos, botões e ações agendadas podem executar. Textos aceitam {{campo}}. */
public enum TipoAcao {
    BLOQUEAR("Impede a operação com uma mensagem (somente gatilho ANTES)", List.of("mensagem")),
    ATUALIZAR_CAMPO("Altera um campo permitido do registro. Valor começando com = é uma expressão", List.of("campo", "valor")),
    NOTIFICAR("Notificação no sistema. destino: USUARIO, PAPEL, GESTOR ou COLABORADOR", List.of("destino", "papel", "usuarioId", "titulo", "mensagem")),
    ENVIAR_EMAIL("Coloca um e-mail na fila de envio", List.of("para", "assunto", "corpo")),
    WEBHOOK("Chama uma URL externa (POST/PUT) com os dados do registro em JSON", List.of("url", "metodo", "corpo", "cabecalhos")),
    CRIAR_TAREFA("Cria tarefa para um papel, usuário ou para o GESTOR", List.of("titulo", "descricao", "papel", "usuarioId", "destino", "prazoDias"));

    private final String descricao;
    private final List<String> parametros;

    TipoAcao(String descricao, List<String> parametros) {
        this.descricao = descricao;
        this.parametros = parametros;
    }

    public String getDescricao() {
        return descricao;
    }

    public List<String> getParametros() {
        return parametros;
    }
}
