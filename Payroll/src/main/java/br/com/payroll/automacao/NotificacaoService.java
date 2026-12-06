package br.com.payroll.automacao;

import br.com.payroll.common.NaoEncontradoException;
import br.com.payroll.seguranca.ContextoSeguranca;
import br.com.payroll.seguranca.Papel;
import br.com.payroll.seguranca.Usuario;
import br.com.payroll.seguranca.UsuarioRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class NotificacaoService {

    private final NotificacaoRepository repo;
    private final UsuarioRepository usuarios;
    private final ContextoSeguranca ctx;

    public NotificacaoService(NotificacaoRepository repo, UsuarioRepository usuarios, ContextoSeguranca ctx) {
        this.repo = repo;
        this.usuarios = usuarios;
        this.ctx = ctx;
    }

    public void notificar(Long usuarioId, String titulo, String mensagem, EntidadeAutomacao entidade, Long registroId) {
        Notificacao n = new Notificacao();
        n.setUsuarioId(usuarioId);
        n.setTitulo(titulo == null || titulo.isBlank() ? "Aviso" : (titulo.length() > 150 ? titulo.substring(0, 150) : titulo));
        n.setMensagem(mensagem);
        n.setEntidade(entidade);
        n.setRegistroId(registroId);
        repo.save(n);
    }

    /** Usuários ativos de um papel na empresa; sem ninguém no papel, cai para os administradores. */
    public List<Usuario> usuariosDoPapel(Papel papel, Long empresaId) {
        List<Usuario> lista = empresaId == null ? usuarios.ativosPorPapelGlobal(papel) : usuarios.ativosPorPapel(papel, empresaId);
        if (lista.isEmpty() && papel != Papel.ADMIN) lista = usuarios.ativosPorPapelGlobal(Papel.ADMIN);
        return lista;
    }

    public int notificarPapel(Papel papel, Long empresaId, String titulo, String mensagem, EntidadeAutomacao entidade, Long registroId) {
        List<Usuario> lista = usuariosDoPapel(papel, empresaId);
        lista.forEach(u -> notificar(u.getId(), titulo, mensagem, entidade, registroId));
        return lista.size();
    }

    @Transactional(readOnly = true)
    public List<Notificacao> minhas() {
        return repo.findTop100ByUsuarioIdOrderByCriadaEmDesc(ctx.usuarioId());
    }

    @Transactional(readOnly = true)
    public long naoLidas() {
        return repo.countByUsuarioIdAndLidaFalse(ctx.usuarioId());
    }

    @Transactional
    public void marcarLida(Long id) {
        Notificacao n = repo.findById(id).filter(x -> x.getUsuarioId().equals(ctx.usuarioId()))
                .orElseThrow(() -> new NaoEncontradoException("Notificação", id));
        n.setLida(true);
    }

    @Transactional
    public int marcarTodas() {
        return repo.marcarTodasLidas(ctx.usuarioId());
    }
}
