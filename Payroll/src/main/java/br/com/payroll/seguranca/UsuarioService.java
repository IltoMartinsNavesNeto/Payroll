package br.com.payroll.seguranca;

import br.com.payroll.colaborador.ColaboradorRepository;
import br.com.payroll.common.AcessoNegadoException;
import br.com.payroll.common.NaoEncontradoException;
import br.com.payroll.common.RegraNegocioException;
import br.com.payroll.common.Texto;
import br.com.payroll.organizacao.EmpresaRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class UsuarioService {

    private final UsuarioRepository repo;
    private final EmpresaRepository empresas;
    private final ColaboradorRepository colaboradores;
    private final PasswordEncoder encoder;
    private final TokenService tokens;
    private final ContextoSeguranca ctx;

    public UsuarioService(UsuarioRepository repo, EmpresaRepository empresas, ColaboradorRepository colaboradores,
                          PasswordEncoder encoder, TokenService tokens, ContextoSeguranca ctx) {
        this.repo = repo;
        this.empresas = empresas;
        this.colaboradores = colaboradores;
        this.encoder = encoder;
        this.tokens = tokens;
        this.ctx = ctx;
    }

    @Transactional
    public UsuarioDto.LoginResposta login(UsuarioDto.Login req) {
        Usuario u = repo.findByEmailIgnoreCase(req.email().trim())
                .filter(Usuario::isAtivo)
                .filter(x -> encoder.matches(req.senha(), x.getSenhaHash()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "E-mail ou senha inválidos."));
        u.setUltimoAcesso(LocalDateTime.now());
        return new UsuarioDto.LoginResposta(tokens.gerar(u), UsuarioDto.Resposta.de(u));
    }

    @Transactional(readOnly = true)
    public UsuarioDto.Resposta eu() {
        return UsuarioDto.Resposta.de(buscar(ctx.usuarioId()));
    }

    @Transactional
    public void trocarSenha(UsuarioDto.TrocaSenha req) {
        Usuario u = buscar(ctx.usuarioId());
        if (!encoder.matches(req.senhaAtual(), u.getSenhaHash())) {
            throw new RegraNegocioException("Senha atual incorreta.");
        }
        u.setSenhaHash(encoder.encode(req.novaSenha()));
    }

    @Transactional(readOnly = true)
    public List<UsuarioDto.Resposta> listar() {
        List<Usuario> lista = ctx.isAdmin() ? repo.findAllByOrderByNome() : repo.findByEmpresaIdOrderByNome(ctx.empresaId());
        return lista.stream().map(UsuarioDto.Resposta::de).toList();
    }

    @Transactional
    public UsuarioDto.Resposta criar(UsuarioDto.Requisicao req) {
        if (Texto.vazio(req.senha())) throw new RegraNegocioException("Informe a senha inicial (mínimo 8 caracteres).");
        if (repo.existsByEmailIgnoreCase(req.email().trim())) throw new RegraNegocioException("Já existe usuário com este e-mail.");
        Usuario u = new Usuario();
        aplicar(u, req);
        u.setSenhaHash(encoder.encode(req.senha()));
        return UsuarioDto.Resposta.de(repo.save(u));
    }

    @Transactional
    public UsuarioDto.Resposta atualizar(Long id, UsuarioDto.Requisicao req) {
        Usuario u = buscar(id);
        ctx.exigirEmpresa(u.getEmpresaId());
        repo.findByEmailIgnoreCase(req.email().trim()).filter(o -> !o.getId().equals(id)).ifPresent(o -> {
            throw new RegraNegocioException("Já existe usuário com este e-mail.");
        });
        if (id.equals(ctx.usuarioId()) && (req.papel() != u.getPapel() || Boolean.FALSE.equals(req.ativo()))) {
            throw new RegraNegocioException("Você não pode alterar o próprio papel nem se desativar.");
        }
        aplicar(u, req);
        if (!Texto.vazio(req.senha())) u.setSenhaHash(encoder.encode(req.senha()));
        return UsuarioDto.Resposta.de(u);
    }

    private void aplicar(Usuario u, UsuarioDto.Requisicao req) {
        if (req.papel() == Papel.ADMIN && !ctx.isAdmin()) {
            throw new AcessoNegadoException("Somente administradores criam outros administradores.");
        }
        Long empresaId = ctx.isAdmin() ? req.empresaId() : ctx.empresaId();
        if (req.papel() != Papel.ADMIN && empresaId == null) {
            throw new RegraNegocioException("Usuários RH, GESTOR e COLABORADOR precisam de uma empresa.");
        }
        if (empresaId != null && !empresas.existsById(empresaId)) throw new NaoEncontradoException("Empresa", empresaId);
        if (req.colaboradorId() != null) {
            var c = colaboradores.findById(req.colaboradorId())
                    .orElseThrow(() -> new NaoEncontradoException("Colaborador", req.colaboradorId()));
            if (!c.getEmpresa().getId().equals(empresaId)) {
                throw new RegraNegocioException("O colaborador vinculado deve ser da mesma empresa do usuário.");
            }
        }
        u.setNome(req.nome().trim());
        u.setEmail(req.email().trim().toLowerCase());
        u.setPapel(req.papel());
        u.setEmpresaId(empresaId);
        u.setColaboradorId(req.colaboradorId());
        if (req.ativo() != null) u.setAtivo(req.ativo());
    }

    private Usuario buscar(Long id) {
        if (id == null) throw new AcessoNegadoException("Usuário não autenticado.");
        return repo.findById(id).orElseThrow(() -> new NaoEncontradoException("Usuário", id));
    }
}
