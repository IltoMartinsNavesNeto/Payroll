package br.com.payroll.automacao;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class NotificacaoController {

    private final NotificacaoService notificacoes;
    private final TarefaService tarefas;

    public NotificacaoController(NotificacaoService notificacoes, TarefaService tarefas) {
        this.notificacoes = notificacoes;
        this.tarefas = tarefas;
    }

    @GetMapping("/notificacoes")
    public List<Notificacao> minhas() {
        return notificacoes.minhas();
    }

    @GetMapping("/notificacoes/nao-lidas")
    public Map<String, Long> naoLidas() {
        return Map.of("total", notificacoes.naoLidas());
    }

    @PostMapping("/notificacoes/{id}/lida")
    public void lida(@PathVariable Long id) {
        notificacoes.marcarLida(id);
    }

    @PostMapping("/notificacoes/lidas")
    public Map<String, Integer> todasLidas() {
        return Map.of("marcadas", notificacoes.marcarTodas());
    }

    @GetMapping("/tarefas/minhas")
    public List<Tarefa> minhasTarefas(@RequestParam(required = false) String status) {
        return tarefas.minhas(status);
    }

    @GetMapping("/tarefas")
    @PreAuthorize("hasAnyRole('ADMIN','RH')")
    public List<Tarefa> tarefas(@RequestParam(required = false) Long empresaId, @RequestParam(required = false) String status) {
        return tarefas.listar(empresaId, status);
    }

    @PostMapping("/tarefas/{id}/concluir")
    public Tarefa concluir(@PathVariable Long id) {
        return tarefas.concluir(id);
    }
}
