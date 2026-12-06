package br.com.payroll.automacao;

import br.com.payroll.automacao.AutomacaoDto.*;
import br.com.payroll.common.*;
import br.com.payroll.seguranca.ContextoSeguranca;
import br.com.payroll.seguranca.Papel;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.scheduling.support.CronExpression;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.net.URI;
import java.time.LocalDateTime;
import java.util.*;

/** Cadastro e validação das automações (gatilhos, botões e ações agendadas). */
@Service
public class AutomacaoService {

    private final GatilhoRepository gatilhos;
    private final BotaoPersonalizadoRepository botoes;
    private final AcaoAgendadaRepository agendamentos;
    private final ExecucaoAutomacaoRepository execucoes;
    private final Adaptadores adaptadores;
    private final AvaliadorExpressao avaliador;
    private final ContextoSeguranca ctx;
    private final JsonUtil json;

    public AutomacaoService(GatilhoRepository gatilhos, BotaoPersonalizadoRepository botoes,
                            AcaoAgendadaRepository agendamentos, ExecucaoAutomacaoRepository execucoes,
                            Adaptadores adaptadores, AvaliadorExpressao avaliador, ContextoSeguranca ctx, JsonUtil json) {
        this.gatilhos = gatilhos;
        this.botoes = botoes;
        this.agendamentos = agendamentos;
        this.execucoes = execucoes;
        this.adaptadores = adaptadores;
        this.avaliador = avaliador;
        this.ctx = ctx;
        this.json = json;
    }

    // ============================== GATILHOS ==============================

    @Transactional(readOnly = true)
    public List<GatilhoDto> listarGatilhos() {
        return gatilhos.listar(ctx.isAdmin() ? null : ctx.empresaId()).stream().map(this::dto).toList();
    }

    @Transactional
    public GatilhoDto salvarGatilho(Long id, GatilhoDto d) {
        Gatilho g = id == null ? new Gatilho() : gatilhos.findById(id).orElseThrow(() -> new NaoEncontradoException("Gatilho", id));
        if (id != null) exigirEdicao(g.getEmpresaId());
        if (!d.evento().aceita(d.entidade())) {
            throw new RegraNegocioException("O evento " + d.evento() + " não existe para " + d.entidade() + ".");
        }
        avaliador.validarSintaxe(d.condicao());
        Set<String> campos = adaptadores.de(d.entidade()).campos().keySet();
        for (String c : Texto.lista(d.camposMonitorados())) {
            if (!campos.contains(c)) throw new RegraNegocioException("Campo monitorado desconhecido: " + c);
        }
        validarAcoes(d.acoes(), d.entidade(), d.momento(), true);
        g.setEmpresaId(escopo(d.empresaId()));
        g.setNome(d.nome().trim());
        g.setDescricao(Texto.limpo(d.descricao()));
        g.setEntidade(d.entidade());
        g.setEvento(d.evento());
        g.setMomento(d.momento());
        g.setCondicao(Texto.limpo(d.condicao()));
        g.setCamposMonitorados(Texto.vazio(d.camposMonitorados()) ? null : String.join(",", Texto.lista(d.camposMonitorados())));
        g.setAcoes(json.escrever(d.acoes()));
        g.setOrdem(d.ordem() == null ? 0 : d.ordem());
        g.setAtivo(d.ativo());
        return dto(gatilhos.save(g));
    }

    @Transactional
    public void excluirGatilho(Long id) {
        Gatilho g = gatilhos.findById(id).orElseThrow(() -> new NaoEncontradoException("Gatilho", id));
        exigirEdicao(g.getEmpresaId());
        gatilhos.delete(g);
    }

    private GatilhoDto dto(Gatilho g) {
        return new GatilhoDto(g.getId(), g.getEmpresaId(), g.getNome(), g.getDescricao(), g.getEntidade(), g.getEvento(),
                g.getMomento(), g.getCondicao(), g.getCamposMonitorados(), json.lista(g.getAcoes()), g.getOrdem(), g.isAtivo());
    }

    // =============================== BOTÕES ===============================

    @Transactional(readOnly = true)
    public List<BotaoDto> listarBotoes() {
        return botoes.listar(ctx.isAdmin() ? null : ctx.empresaId()).stream().map(this::dto).toList();
    }

    @Transactional
    public BotaoDto salvarBotao(Long id, BotaoDto d) {
        BotaoPersonalizado b = id == null ? new BotaoPersonalizado()
                : botoes.findById(id).orElseThrow(() -> new NaoEncontradoException("Botão", id));
        if (id != null) exigirEdicao(b.getEmpresaId());
        avaliador.validarSintaxe(d.condicaoVisibilidade());
        for (String p : Texto.lista(d.papeis())) papel(p, "Papéis: ");
        validarAcoes(d.acoes(), d.entidade(), null, false);
        b.setEmpresaId(escopo(d.empresaId()));
        b.setNome(d.nome().trim());
        b.setDescricao(Texto.limpo(d.descricao()));
        b.setEntidade(d.entidade());
        b.setIcone(Texto.limpo(d.icone()));
        b.setCor(Texto.limpo(d.cor()));
        b.setCondicaoVisibilidade(Texto.limpo(d.condicaoVisibilidade()));
        b.setPapeis(Texto.vazio(d.papeis()) ? null : String.join(",", Texto.lista(d.papeis())));
        b.setMensagemConfirmacao(Texto.limpo(d.mensagemConfirmacao()));
        b.setAcoes(json.escrever(d.acoes()));
        b.setOrdem(d.ordem() == null ? 0 : d.ordem());
        b.setAtivo(d.ativo());
        return dto(botoes.save(b));
    }

    @Transactional
    public void excluirBotao(Long id) {
        BotaoPersonalizado b = botoes.findById(id).orElseThrow(() -> new NaoEncontradoException("Botão", id));
        exigirEdicao(b.getEmpresaId());
        botoes.delete(b);
    }

    BotaoDto dto(BotaoPersonalizado b) {
        return new BotaoDto(b.getId(), b.getEmpresaId(), b.getNome(), b.getDescricao(), b.getEntidade(), b.getIcone(),
                b.getCor(), b.getCondicaoVisibilidade(), b.getPapeis(), b.getMensagemConfirmacao(),
                json.lista(b.getAcoes()), b.getOrdem(), b.isAtivo());
    }

    // ========================== AÇÕES AGENDADAS ==========================

    @Transactional(readOnly = true)
    public List<AgendamentoDto> listarAgendamentos() {
        return agendamentos.listar(ctx.isAdmin() ? null : ctx.empresaId()).stream().map(this::dto).toList();
    }

    @Transactional
    public AgendamentoDto salvarAgendamento(Long id, AgendamentoDto d) {
        AcaoAgendada a = id == null ? new AcaoAgendada()
                : agendamentos.findById(id).orElseThrow(() -> new NaoEncontradoException("Ação agendada", id));
        if (id != null) exigirEdicao(a.getEmpresaId());
        if (!CronExpression.isValidExpression(d.cron())) {
            throw new RegraNegocioException("Cron inválido. Use 6 campos: segundo minuto hora dia mês dia-da-semana (ex.: 0 0 8 * * MON-FRI).");
        }
        if (a.isSistema()) {
            // rotinas do sistema: só horário e liga/desliga
            a.setCron(d.cron().trim());
            a.setAtivo(d.ativo());
        } else {
            if (d.operacaoSistema() != null) throw new RegraNegocioException("Operações do sistema já têm rotina própria; crie ações por entidade.");
            if (d.entidade() == null) throw new RegraNegocioException("Informe a entidade sobre a qual a ação agendada roda.");
            avaliador.validarSintaxe(d.filtro());
            List<Map<String, Object>> acoes = d.acoes() == null ? List.of() : d.acoes();
            validarAcoes(acoes, d.entidade(), null, false);
            a.setEmpresaId(escopo(d.empresaId()));
            a.setNome(d.nome().trim());
            a.setDescricao(Texto.limpo(d.descricao()));
            a.setCron(d.cron().trim());
            a.setEntidade(d.entidade());
            a.setFiltro(Texto.limpo(d.filtro()));
            a.setAcoes(json.escrever(acoes));
            a.setAtivo(d.ativo());
        }
        a.setProximaExecucao(AgendadorService.proxima(a.getCron(), LocalDateTime.now()));
        return dto(agendamentos.save(a));
    }

    @Transactional
    public void excluirAgendamento(Long id) {
        AcaoAgendada a = agendamentos.findById(id).orElseThrow(() -> new NaoEncontradoException("Ação agendada", id));
        if (a.isSistema()) throw new RegraNegocioException("Rotinas do sistema não podem ser excluídas; desative se necessário.");
        exigirEdicao(a.getEmpresaId());
        agendamentos.delete(a);
    }

    @Transactional(readOnly = true)
    public void exigirEdicaoAgendamento(Long id) {
        AcaoAgendada a = agendamentos.findById(id).orElseThrow(() -> new NaoEncontradoException("Ação agendada", id));
        exigirEdicao(a.getEmpresaId());
    }

    AgendamentoDto dto(AcaoAgendada a) {
        return new AgendamentoDto(a.getId(), a.getEmpresaId(), a.getNome(), a.getDescricao(), a.getCron(),
                a.getOperacaoSistema(), a.getEntidade(), a.getFiltro(), json.lista(a.getAcoes()), a.isAtivo(),
                a.isSistema(), a.getUltimaExecucao(), a.getProximaExecucao(), a.getUltimoStatus(), a.getUltimaMensagem());
    }

    // ============================== EXECUÇÕES ==============================

    @Transactional(readOnly = true)
    public Page<ExecucaoAutomacao> execucoes(OrigemExecucao origem, StatusExecucao status, Pageable pageable) {
        return execucoes.pesquisar(ctx.isAdmin() ? null : ctx.empresaId(), origem, status, pageable);
    }

    // ============================ TESTE / AJUDA ============================

    /** Avalia uma expressão contra um registro real: ajuda a montar condições na tela. */
    @Transactional(readOnly = true)
    public ResultadoTeste testar(TesteExpressao t) {
        Object obj = adaptadores.carregar(t.entidade(), t.registroId());
        ctx.exigirEmpresa(adaptadores.empresaId(t.entidade(), obj));
        Map<String, Object> raiz = MotorAutomacao.raiz(adaptadores.mapa(t.entidade(), obj), null, null, null);
        try {
            return new ResultadoTeste(true, avaliador.avaliar(t.expressao(), raiz), null, raiz);
        } catch (RegraNegocioException e) {
            return new ResultadoTeste(false, null, e.getMessage(), raiz);
        }
    }

    public Metadados metadados() {
        Map<EntidadeAutomacao, Map<String, String>> campos = new EnumMap<>(EntidadeAutomacao.class);
        Map<EntidadeAutomacao, List<String>> editaveis = new EnumMap<>(EntidadeAutomacao.class);
        Map<EntidadeAutomacao, List<Map<String, String>>> eventos = new EnumMap<>(EntidadeAutomacao.class);
        for (EntidadeAutomacao e : EntidadeAutomacao.values()) {
            AdaptadorEntidade<?> a = adaptadores.de(e);
            Map<String, String> c = new LinkedHashMap<>(a.campos());
            c.put("anterior", "Valores antes da alteração (ex.: anterior?.salario)");
            c.put("dados", "Dados do evento (ex.: dados.percentual)");
            c.put("hoje", "Data de hoje (ex.: dataAdmissao.isBefore(hoje))");
            campos.put(e, c);
            editaveis.put(e, List.copyOf(a.camposEditaveis()));
            eventos.put(e, Arrays.stream(EventoGatilho.values()).filter(ev -> ev.aceita(e))
                    .map(ev -> Map.of("valor", ev.name(), "descricao", ev.getDescricao())).toList());
        }
        List<Map<String, Object>> acoes = Arrays.stream(TipoAcao.values())
                .map(t -> Map.<String, Object>of("tipo", t.name(), "descricao", t.getDescricao(), "parametros", t.getParametros()))
                .toList();
        List<Map<String, String>> ops = Arrays.stream(OperacaoSistema.values())
                .map(o -> Map.of("valor", o.name(), "descricao", o.getDescricao())).toList();
        return new Metadados(campos, editaveis, eventos, acoes, ops,
                Arrays.stream(Papel.values()).map(Enum::name).toList(),
                List.of("0 0 8 * * *  (todo dia às 08:00)", "0 0 8 * * MON-FRI  (dias úteis às 08:00)",
                        "0 0 7 1 * *  (dia 1 de cada mês às 07:00)", "0 */30 * * * *  (a cada 30 minutos)",
                        "0 0 9 * * MON  (toda segunda às 09:00)"));
    }

    // =============================== COMUM ===============================

    /** Valida estrutura e parâmetros de cada ação antes de salvar. */
    void validarAcoes(List<Map<String, Object>> acoes, EntidadeAutomacao entidade, MomentoGatilho momento, boolean gatilho) {
        if (acoes == null || acoes.isEmpty()) throw new RegraNegocioException("Informe ao menos uma ação.");
        AdaptadorEntidade<?> ad = adaptadores.de(entidade);
        int i = 1;
        for (Map<String, Object> a : acoes) {
            String pos = "Ação " + i++ + ": ";
            TipoAcao tipo;
            try {
                tipo = TipoAcao.valueOf(String.valueOf(a.get("tipo")));
            } catch (IllegalArgumentException e) {
                throw new RegraNegocioException(pos + "tipo inválido '" + a.get("tipo") + "'.");
            }
            switch (tipo) {
                case BLOQUEAR -> {
                    if (!gatilho || momento != MomentoGatilho.ANTES) throw new RegraNegocioException(pos + "BLOQUEAR só pode ser usado em gatilho ANTES.");
                    exigir(a, pos, "mensagem");
                }
                case ATUALIZAR_CAMPO -> {
                    String campo = exigir(a, pos, "campo");
                    boolean permitido = ad.camposEditaveis().contains(campo)
                            || (campo.startsWith("extras.") && ad.camposEditaveis().contains("extras.<chave>"));
                    if (!permitido) throw new RegraNegocioException(pos + "campo '" + campo + "' não editável. Permitidos: " + ad.camposEditaveis());
                    if (a.get("valor") instanceof String s && s.startsWith("=")) avaliador.validarSintaxe(s.substring(1));
                }
                case NOTIFICAR -> {
                    exigir(a, pos, "titulo");
                    String destino = String.valueOf(a.getOrDefault("destino", "PAPEL"));
                    switch (destino) {
                        case "USUARIO" -> exigir(a, pos, "usuarioId");
                        case "PAPEL" -> papel(a.getOrDefault("papel", "RH"), pos);
                        case "GESTOR", "COLABORADOR" -> {
                            if (entidade != EntidadeAutomacao.COLABORADOR) throw new RegraNegocioException(pos + "destino " + destino + " só para COLABORADOR.");
                        }
                        default -> throw new RegraNegocioException(pos + "destino inválido. Use USUARIO, PAPEL, GESTOR ou COLABORADOR.");
                    }
                }
                case ENVIAR_EMAIL -> {
                    exigir(a, pos, "para");
                    exigir(a, pos, "assunto");
                }
                case WEBHOOK -> {
                    String url = exigir(a, pos, "url");
                    if (!url.startsWith("http://") && !url.startsWith("https://")) throw new RegraNegocioException(pos + "URL deve começar com http:// ou https://");
                    try {
                        URI.create(url.replaceAll("\\{\\{[^}]*}}", "x"));
                    } catch (IllegalArgumentException e) {
                        throw new RegraNegocioException(pos + "URL inválida.");
                    }
                    String metodo = String.valueOf(a.getOrDefault("metodo", "POST")).toUpperCase();
                    if (!Set.of("POST", "PUT", "PATCH", "GET").contains(metodo)) throw new RegraNegocioException(pos + "método HTTP inválido.");
                }
                case CRIAR_TAREFA -> {
                    exigir(a, pos, "titulo");
                    if (a.get("papel") != null) papel(a.get("papel"), pos);
                    if ("GESTOR".equals(a.get("destino")) && entidade != EntidadeAutomacao.COLABORADOR) {
                        throw new RegraNegocioException(pos + "destino GESTOR só para COLABORADOR.");
                    }
                }
            }
        }
    }

    private static String exigir(Map<String, Object> a, String pos, String chave) {
        Object v = a.get(chave);
        if (v == null || String.valueOf(v).isBlank()) throw new RegraNegocioException(pos + "informe '" + chave + "'.");
        return String.valueOf(v).trim();
    }

    private static void papel(Object p, String pos) {
        try {
            Papel.valueOf(String.valueOf(p));
        } catch (IllegalArgumentException e) {
            throw new RegraNegocioException(pos + "papel inválido '" + p + "'. Use ADMIN, RH, GESTOR ou COLABORADOR.");
        }
    }

    /** RH cria automações só da própria empresa; ADMIN pode criar globais (empresaId nulo). */
    private Long escopo(Long empresaId) {
        return ctx.isAdmin() ? empresaId : ctx.empresaId();
    }

    private void exigirEdicao(Long empresaId) {
        if (empresaId == null && !ctx.isAdmin()) throw new AcessoNegadoException("Somente administradores alteram automações globais.");
        if (empresaId != null) ctx.exigirEmpresa(empresaId);
    }
}
