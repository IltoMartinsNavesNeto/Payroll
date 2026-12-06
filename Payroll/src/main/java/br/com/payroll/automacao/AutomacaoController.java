package br.com.payroll.automacao;

import br.com.payroll.automacao.AutomacaoDto.*;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/automacao")
@PreAuthorize("hasAnyRole('ADMIN','RH')")
public class AutomacaoController {

    private final AutomacaoService service;
    private final BotaoService botoes;
    private final AgendadorService agendador;

    public AutomacaoController(AutomacaoService service, BotaoService botoes, AgendadorService agendador) {
        this.service = service;
        this.botoes = botoes;
        this.agendador = agendador;
    }

    @GetMapping("/metadados")
    public Metadados metadados() {
        return service.metadados();
    }

    @PostMapping("/testar")
    public ResultadoTeste testar(@Valid @RequestBody TesteExpressao req) {
        return service.testar(req);
    }

    // ---- Gatilhos ----
    @GetMapping("/gatilhos")
    public List<GatilhoDto> gatilhos() {
        return service.listarGatilhos();
    }

    @PostMapping("/gatilhos")
    @ResponseStatus(HttpStatus.CREATED)
    public GatilhoDto criarGatilho(@Valid @RequestBody GatilhoDto req) {
        return service.salvarGatilho(null, req);
    }

    @PutMapping("/gatilhos/{id}")
    public GatilhoDto atualizarGatilho(@PathVariable Long id, @Valid @RequestBody GatilhoDto req) {
        return service.salvarGatilho(id, req);
    }

    @DeleteMapping("/gatilhos/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void excluirGatilho(@PathVariable Long id) {
        service.excluirGatilho(id);
    }

    // ---- Botões (cadastro) ----
    @GetMapping("/botoes")
    public List<BotaoDto> botoes() {
        return service.listarBotoes();
    }

    @PostMapping("/botoes")
    @ResponseStatus(HttpStatus.CREATED)
    public BotaoDto criarBotao(@Valid @RequestBody BotaoDto req) {
        return service.salvarBotao(null, req);
    }

    @PutMapping("/botoes/{id}")
    public BotaoDto atualizarBotao(@PathVariable Long id, @Valid @RequestBody BotaoDto req) {
        return service.salvarBotao(id, req);
    }

    @DeleteMapping("/botoes/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void excluirBotao(@PathVariable Long id) {
        service.excluirBotao(id);
    }

    // ---- Botões (uso na ficha: liberado também para GESTOR) ----
    @GetMapping("/botoes/disponiveis")
    @PreAuthorize("hasAnyRole('ADMIN','RH','GESTOR')")
    public List<BotaoDisponivel> disponiveis(@RequestParam EntidadeAutomacao entidade, @RequestParam Long registroId) {
        return botoes.disponiveis(entidade, registroId);
    }

    @PostMapping("/botoes/{id}/executar/{registroId}")
    @PreAuthorize("hasAnyRole('ADMIN','RH','GESTOR')")
    public ResultadoBotao executarBotao(@PathVariable Long id, @PathVariable Long registroId) {
        return botoes.executar(id, registroId);
    }

    // ---- Ações agendadas ----
    @GetMapping("/agendamentos")
    public List<AgendamentoDto> agendamentos() {
        return service.listarAgendamentos();
    }

    @PostMapping("/agendamentos")
    @ResponseStatus(HttpStatus.CREATED)
    public AgendamentoDto criarAgendamento(@Valid @RequestBody AgendamentoDto req) {
        return service.salvarAgendamento(null, req);
    }

    @PutMapping("/agendamentos/{id}")
    public AgendamentoDto atualizarAgendamento(@PathVariable Long id, @Valid @RequestBody AgendamentoDto req) {
        return service.salvarAgendamento(id, req);
    }

    @DeleteMapping("/agendamentos/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void excluirAgendamento(@PathVariable Long id) {
        service.excluirAgendamento(id);
    }

    @PostMapping("/agendamentos/{id}/executar")
    public AgendamentoDto executarAgora(@PathVariable Long id) {
        service.exigirEdicaoAgendamento(id);
        return service.dto(agendador.executar(id));
    }

    // ---- Log ----
    @GetMapping("/execucoes")
    public Page<ExecucaoAutomacao> execucoes(@RequestParam(required = false) OrigemExecucao origem,
                                             @RequestParam(required = false) StatusExecucao status,
                                             @PageableDefault(size = 50) Pageable pageable) {
        return service.execucoes(origem, status, pageable);
    }
}
