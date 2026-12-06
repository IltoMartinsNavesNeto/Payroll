package br.com.payroll.automacao;

import br.com.payroll.seguranca.ContextoSeguranca;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/** Grava o log em transação própria, para não se perder quando a operação é bloqueada. */
@Component
public class RegistroExecucao {

    private final ExecucaoAutomacaoRepository repo;
    private final ContextoSeguranca ctx;

    public RegistroExecucao(ExecucaoAutomacaoRepository repo, ContextoSeguranca ctx) {
        this.repo = repo;
        this.ctx = ctx;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void registrar(OrigemExecucao origem, Long origemId, String origemNome, EntidadeAutomacao entidade,
                          Long registroId, Long empresaId, StatusExecucao status, String mensagem, long inicioNanos) {
        ExecucaoAutomacao e = new ExecucaoAutomacao();
        e.setOrigem(origem);
        e.setOrigemId(origemId);
        e.setOrigemNome(origemNome);
        e.setEntidade(entidade);
        e.setRegistroId(registroId);
        e.setEmpresaId(empresaId);
        e.setStatus(status);
        e.setMensagem(mensagem == null || mensagem.length() <= 4000 ? mensagem : mensagem.substring(0, 4000));
        e.setUsuario(ctx.login());
        e.setDuracaoMs((System.nanoTime() - inicioNanos) / 1_000_000);
        e.setIniciadoEm(LocalDateTime.now().minusNanos(System.nanoTime() - inicioNanos));
        repo.save(e);
    }
}
