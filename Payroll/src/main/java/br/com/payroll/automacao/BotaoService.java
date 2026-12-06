package br.com.payroll.automacao;

import br.com.payroll.automacao.AutomacaoDto.BotaoDisponivel;
import br.com.payroll.automacao.AutomacaoDto.ResultadoBotao;
import br.com.payroll.common.*;
import br.com.payroll.seguranca.ContextoSeguranca;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Set;

/** Botões personalizados exibidos na ficha do registro. */
@Service
public class BotaoService {

    private final BotaoPersonalizadoRepository repo;
    private final Adaptadores adaptadores;
    private final AvaliadorExpressao avaliador;
    private final ExecutorAcoes executor;
    private final RegistroExecucao registro;
    private final ContextoSeguranca ctx;
    private final JsonUtil json;

    public BotaoService(BotaoPersonalizadoRepository repo, Adaptadores adaptadores, AvaliadorExpressao avaliador,
                        ExecutorAcoes executor, RegistroExecucao registro, ContextoSeguranca ctx, JsonUtil json) {
        this.repo = repo;
        this.adaptadores = adaptadores;
        this.avaliador = avaliador;
        this.executor = executor;
        this.registro = registro;
        this.ctx = ctx;
        this.json = json;
    }

    @Transactional(readOnly = true)
    public List<BotaoDisponivel> disponiveis(EntidadeAutomacao entidade, Long registroId) {
        Object obj = adaptadores.carregar(entidade, registroId);
        Long empresaId = adaptadores.empresaId(entidade, obj);
        ctx.exigirEmpresa(empresaId);
        Map<String, Object> raiz = MotorAutomacao.raiz(adaptadores.mapa(entidade, obj), null, null, null);
        return repo.ativos(entidade, empresaId).stream()
                .filter(this::papelPermitido)
                .filter(b -> visivel(b, raiz))
                .map(b -> new BotaoDisponivel(b.getId(), b.getNome(), b.getDescricao(), b.getIcone(), b.getCor(),
                        b.getMensagemConfirmacao() == null ? null : avaliador.modelo(b.getMensagemConfirmacao(), raiz)))
                .toList();
    }

    @Transactional
    public ResultadoBotao executar(Long botaoId, Long registroId) {
        long t0 = System.nanoTime();
        BotaoPersonalizado b = repo.findById(botaoId).filter(BotaoPersonalizado::isAtivo)
                .orElseThrow(() -> new NaoEncontradoException("Botão", botaoId));
        Object obj = adaptadores.carregar(b.getEntidade(), registroId);
        Long empresaId = adaptadores.empresaId(b.getEntidade(), obj);
        ctx.exigirEmpresa(empresaId);
        if (b.getEmpresaId() != null && !b.getEmpresaId().equals(empresaId)) throw new AcessoNegadoException("Botão de outra empresa.");
        if (!papelPermitido(b)) throw new AcessoNegadoException("Seu papel não pode usar este botão.");
        Map<String, Object> raiz = MotorAutomacao.raiz(adaptadores.mapa(b.getEntidade(), obj), null, null, null);
        if (!visivel(b, raiz)) throw new RegraNegocioException("Este botão não está disponível para o registro.");
        try {
            List<String> feitas = executor.executar(json.lista(b.getAcoes()),
                    new Execucao(OrigemExecucao.BOTAO, null, b.getEntidade(), registroId, empresaId, obj, raiz));
            registro.registrar(OrigemExecucao.BOTAO, b.getId(), b.getNome(), b.getEntidade(), registroId, empresaId,
                    StatusExecucao.SUCESSO, String.join("; ", feitas), t0);
            return new ResultadoBotao(true, "\"" + b.getNome() + "\" executado.", feitas);
        } catch (RuntimeException e) {
            registro.registrar(OrigemExecucao.BOTAO, b.getId(), b.getNome(), b.getEntidade(), registroId, empresaId,
                    StatusExecucao.ERRO, e.getMessage(), t0);
            throw e instanceof RegraNegocioException r ? r : new RegraNegocioException("Falha ao executar o botão: " + e.getMessage());
        }
    }

    private boolean papelPermitido(BotaoPersonalizado b) {
        Set<String> papeis = Texto.lista(b.getPapeis());
        return papeis.isEmpty() || ctx.papel() == null || papeis.contains(ctx.papel().name());
    }

    private boolean visivel(BotaoPersonalizado b, Map<String, Object> raiz) {
        try {
            return avaliador.condicao(b.getCondicaoVisibilidade(), raiz);
        } catch (RegraNegocioException e) {
            return false;
        }
    }
}
