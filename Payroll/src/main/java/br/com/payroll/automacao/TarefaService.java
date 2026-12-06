package br.com.payroll.automacao;

import br.com.payroll.common.NaoEncontradoException;
import br.com.payroll.common.RegraNegocioException;
import br.com.payroll.seguranca.ContextoSeguranca;
import br.com.payroll.seguranca.Papel;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class TarefaService {

    private final TarefaRepository repo;
    private final ContextoSeguranca ctx;

    public TarefaService(TarefaRepository repo, ContextoSeguranca ctx) {
        this.repo = repo;
        this.ctx = ctx;
    }

    public Tarefa criar(Long empresaId, String titulo, String descricao, Long usuarioId, Papel papel,
                        EntidadeAutomacao entidade, Long registroId, LocalDate prazo) {
        if (usuarioId == null && papel == null) papel = Papel.RH;
        Tarefa t = new Tarefa();
        t.setEmpresaId(empresaId);
        t.setTitulo(titulo == null || titulo.isBlank() ? "Tarefa" : (titulo.length() > 150 ? titulo.substring(0, 150) : titulo));
        t.setDescricao(descricao);
        t.setUsuarioId(usuarioId);
        t.setPapel(usuarioId == null ? papel : null);
        t.setEntidade(entidade);
        t.setRegistroId(registroId);
        t.setPrazo(prazo);
        return repo.save(t);
    }

    @Transactional(readOnly = true)
    public List<Tarefa> minhas(String status) {
        Long empresa = ctx.papel() == Papel.ADMIN ? null : ctx.empresaId();
        return repo.minhas(ctx.usuarioId(), ctx.papel(), empresa, status == null ? "ABERTA" : status);
    }

    @Transactional(readOnly = true)
    public List<Tarefa> listar(Long empresaId, String status) {
        return repo.listar(ctx.filtroEmpresa(empresaId), status);
    }

    @Transactional
    public Tarefa concluir(Long id) {
        Tarefa t = repo.findById(id).orElseThrow(() -> new NaoEncontradoException("Tarefa", id));
        if (t.getEmpresaId() != null) ctx.exigirEmpresa(t.getEmpresaId());
        boolean minha = ctx.usuarioId() != null && ctx.usuarioId().equals(t.getUsuarioId());
        boolean doMeuPapel = t.getUsuarioId() == null && t.getPapel() == ctx.papel();
        if (!minha && !doMeuPapel && !ctx.temPapel(Papel.ADMIN, Papel.RH)) {
            throw new RegraNegocioException("Esta tarefa não está atribuída a você.");
        }
        if (!"ABERTA".equals(t.getStatus())) throw new RegraNegocioException("A tarefa já foi concluída.");
        t.setStatus("CONCLUIDA");
        t.setConcluidaEm(LocalDateTime.now());
        t.setConcluidaPor(ctx.login());
        return t;
    }
}
