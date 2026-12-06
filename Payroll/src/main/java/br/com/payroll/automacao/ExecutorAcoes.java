package br.com.payroll.automacao;

import br.com.payroll.common.JsonUtil;
import br.com.payroll.common.RegraNegocioException;
import br.com.payroll.common.Texto;
import br.com.payroll.seguranca.Papel;
import br.com.payroll.seguranca.Usuario;
import br.com.payroll.seguranca.UsuarioRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.net.URI;
import java.time.Duration;
import java.time.LocalDate;
import java.util.*;

/** Executa a lista de ações de um gatilho, botão ou ação agendada. */
@Component
public class ExecutorAcoes {

    private final AvaliadorExpressao avaliador;
    private final Adaptadores adaptadores;
    private final NotificacaoService notificacoes;
    private final TarefaService tarefas;
    private final EmailService emails;
    private final UsuarioRepository usuarios;
    private final JsonUtil json;
    private final RestClient http;

    public ExecutorAcoes(AvaliadorExpressao avaliador, Adaptadores adaptadores, NotificacaoService notificacoes,
                         TarefaService tarefas, EmailService emails, UsuarioRepository usuarios, JsonUtil json,
                         @Value("${payroll.webhook.timeout-ms:5000}") int timeoutMs) {
        this.avaliador = avaliador;
        this.adaptadores = adaptadores;
        this.notificacoes = notificacoes;
        this.tarefas = tarefas;
        this.emails = emails;
        this.usuarios = usuarios;
        this.json = json;
        SimpleClientHttpRequestFactory f = new SimpleClientHttpRequestFactory();
        f.setConnectTimeout(Duration.ofMillis(timeoutMs));
        f.setReadTimeout(Duration.ofMillis(timeoutMs));
        this.http = RestClient.builder().requestFactory(f).build();
    }

    /** Executa em ordem; devolve um resumo do que foi feito. BLOQUEAR lança RegraNegocioException. */
    public List<String> executar(List<Map<String, Object>> acoes, Execucao ex) {
        List<String> feitas = new ArrayList<>();
        for (Map<String, Object> acao : acoes) {
            TipoAcao tipo = TipoAcao.valueOf(String.valueOf(acao.get("tipo")));
            feitas.add(switch (tipo) {
                case BLOQUEAR -> bloquear(acao, ex);
                case ATUALIZAR_CAMPO -> atualizarCampo(acao, ex);
                case NOTIFICAR -> notificar(acao, ex);
                case ENVIAR_EMAIL -> email(acao, ex);
                case WEBHOOK -> webhook(acao, ex);
                case CRIAR_TAREFA -> tarefa(acao, ex);
            });
        }
        return feitas;
    }

    private String texto(Map<String, Object> acao, String chave, Execucao ex) {
        Object v = acao.get(chave);
        return v == null ? null : avaliador.modelo(String.valueOf(v), ex.raiz());
    }

    private String bloquear(Map<String, Object> acao, Execucao ex) {
        if (ex.momento() != MomentoGatilho.ANTES) return "BLOQUEAR ignorado (só funciona em gatilho ANTES)";
        String msg = texto(acao, "mensagem", ex);
        throw new RegraNegocioException("AUTOMACAO", Texto.vazio(msg) ? "Operação bloqueada por regra de automação." : msg);
    }

    private String atualizarCampo(Map<String, Object> acao, Execucao ex) {
        String campo = String.valueOf(acao.get("campo"));
        Object valor = avaliador.valor(acao.get("valor"), ex.raiz());
        Object alvo = ex.objeto() != null ? ex.objeto() : adaptadores.carregar(ex.entidade(), ex.registroId());
        adaptadores.<Object>de(ex.entidade()).definir(alvo, campo, valor);
        ex.raiz().put(campo, valor);
        return "Campo " + campo + " = " + AvaliadorExpressao.formatar(valor);
    }

    private String notificar(Map<String, Object> acao, Execucao ex) {
        String titulo = texto(acao, "titulo", ex);
        String mensagem = texto(acao, "mensagem", ex);
        List<Long> destinos = destinatarios(acao, ex);
        destinos.forEach(u -> notificacoes.notificar(u, titulo, mensagem, ex.entidade(), ex.registroId()));
        return "Notificação enviada a " + destinos.size() + " usuário(s)";
    }

    private List<Long> destinatarios(Map<String, Object> acao, Execucao ex) {
        String destino = String.valueOf(acao.getOrDefault("destino", acao.containsKey("usuarioId") ? "USUARIO" : "PAPEL"));
        return switch (destino) {
            case "USUARIO" -> List.of(numero(acao.get("usuarioId")));
            case "GESTOR" -> usuarioDoColaborador(ex.raiz().get("gestorId")).map(List::of).orElse(List.of());
            case "COLABORADOR" -> usuarioDoColaborador(ex.entidade() == EntidadeAutomacao.COLABORADOR ? ex.registroId() : null)
                    .map(List::of).orElse(List.of());
            default -> notificacoes.usuariosDoPapel(Papel.valueOf(String.valueOf(acao.getOrDefault("papel", "RH"))), ex.empresaId())
                    .stream().map(Usuario::getId).toList();
        };
    }

    private Optional<Long> usuarioDoColaborador(Object colaboradorId) {
        if (colaboradorId == null) return Optional.empty();
        return usuarios.findFirstByColaboradorIdAndAtivoTrue(numero(colaboradorId)).map(Usuario::getId);
    }

    private String email(Map<String, Object> acao, Execucao ex) {
        String para = texto(acao, "para", ex);
        if (Texto.vazio(para)) return "E-mail não enviado: destinatário vazio";
        emails.enfileirar(para, texto(acao, "assunto", ex), texto(acao, "corpo", ex));
        return "E-mail enfileirado para " + para;
    }

    private String webhook(Map<String, Object> acao, Execucao ex) {
        String url = texto(acao, "url", ex);
        URI uri = URI.create(url);
        if (!"http".equals(uri.getScheme()) && !"https".equals(uri.getScheme())) {
            throw new RegraNegocioException("Webhook aceita apenas http/https.");
        }
        String corpo = acao.get("corpo") == null ? json.escrever(ex.raiz()) : texto(acao, "corpo", ex);
        HttpMethod metodo = HttpMethod.valueOf(String.valueOf(acao.getOrDefault("metodo", "POST")).toUpperCase());
        RestClient.RequestBodySpec req = http.method(metodo).uri(uri).contentType(MediaType.APPLICATION_JSON);
        if (acao.get("cabecalhos") instanceof Map<?, ?> cab) {
            cab.forEach((k, v) -> req.header(String.valueOf(k), avaliador.modelo(String.valueOf(v), ex.raiz())));
        }
        var resposta = req.body(corpo).retrieve().toBodilessEntity();
        return "Webhook " + metodo + " " + uri.getHost() + " -> " + resposta.getStatusCode().value();
    }

    private String tarefa(Map<String, Object> acao, Execucao ex) {
        Long usuarioId = acao.get("usuarioId") == null ? null : numero(acao.get("usuarioId"));
        Papel papel = acao.get("papel") == null ? null : Papel.valueOf(String.valueOf(acao.get("papel")));
        if ("GESTOR".equals(acao.get("destino"))) {
            usuarioId = usuarioDoColaborador(ex.raiz().get("gestorId")).orElse(null);
            if (usuarioId == null && papel == null) papel = Papel.RH;
        }
        LocalDate prazo = acao.get("prazoDias") == null ? null : LocalDate.now().plusDays(numero(acao.get("prazoDias")));
        Tarefa t = tarefas.criar(ex.empresaId(), texto(acao, "titulo", ex), texto(acao, "descricao", ex), usuarioId, papel,
                ex.entidade(), ex.registroId(), prazo);
        return "Tarefa criada: " + t.getTitulo();
    }

    private static Long numero(Object o) {
        if (o instanceof Number n) return n.longValue();
        return Long.valueOf(String.valueOf(o).trim());
    }
}
