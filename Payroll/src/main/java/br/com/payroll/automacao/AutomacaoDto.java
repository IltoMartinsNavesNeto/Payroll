package br.com.payroll.automacao;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

public final class AutomacaoDto {
    private AutomacaoDto() {
    }

    public record GatilhoDto(Long id, Long empresaId, @NotBlank @Size(max = 120) String nome, String descricao,
                             @NotNull EntidadeAutomacao entidade, @NotNull EventoGatilho evento,
                             @NotNull MomentoGatilho momento, String condicao, String camposMonitorados,
                             @NotNull List<Map<String, Object>> acoes, Integer ordem, boolean ativo) {
    }

    public record BotaoDto(Long id, Long empresaId, @NotBlank @Size(max = 60) String nome, String descricao,
                           @NotNull EntidadeAutomacao entidade, String icone, String cor, String condicaoVisibilidade,
                           String papeis, String mensagemConfirmacao, @NotNull List<Map<String, Object>> acoes,
                           Integer ordem, boolean ativo) {
    }

    public record AgendamentoDto(Long id, Long empresaId, @NotBlank @Size(max = 120) String nome, String descricao,
                                 @NotBlank String cron, OperacaoSistema operacaoSistema, EntidadeAutomacao entidade,
                                 String filtro, List<Map<String, Object>> acoes, boolean ativo, boolean sistema,
                                 LocalDateTime ultimaExecucao, LocalDateTime proximaExecucao,
                                 StatusExecucao ultimoStatus, String ultimaMensagem) {
    }

    public record BotaoDisponivel(Long id, String nome, String descricao, String icone, String cor,
                                  String mensagemConfirmacao) {
    }

    public record ResultadoBotao(boolean sucesso, String mensagem, List<String> acoes) {
    }

    public record TesteExpressao(@NotNull EntidadeAutomacao entidade, @NotNull Long registroId, @NotBlank String expressao) {
    }

    public record ResultadoTeste(boolean ok, Object resultado, String erro, Map<String, Object> contexto) {
    }

    public record Metadados(Map<EntidadeAutomacao, Map<String, String>> campos,
                            Map<EntidadeAutomacao, List<String>> camposEditaveis,
                            Map<EntidadeAutomacao, List<Map<String, String>>> eventos,
                            List<Map<String, Object>> acoes, List<Map<String, String>> operacoes,
                            List<String> papeis, List<String> exemplosCron) {
    }
}
