package br.com.payroll.seguranca;

import br.com.payroll.common.AcessoNegadoException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

import java.util.Objects;
import java.util.Optional;

/**
 * Quem está chamando e de qual empresa. Rotinas do sistema (agendador, gatilhos pós-commit)
 * rodam sem usuário: nesse caso não há restrição de empresa.
 */
@Component
public class ContextoSeguranca {

    public Optional<Jwt> jwt() {
        Authentication a = SecurityContextHolder.getContext().getAuthentication();
        return a != null && a.getPrincipal() instanceof Jwt j ? Optional.of(j) : Optional.empty();
    }

    public boolean autenticado() {
        return jwt().isPresent();
    }

    public String login() {
        return jwt().map(Jwt::getSubject).orElse("sistema");
    }

    public Long usuarioId() {
        return jwt().map(j -> numero(j.getClaim("uid"))).orElse(null);
    }

    public Long empresaId() {
        return jwt().map(j -> numero(j.getClaim("empresaId"))).orElse(null);
    }

    public Papel papel() {
        return jwt().map(j -> Papel.valueOf(j.getClaimAsString("papel"))).orElse(null);
    }

    public boolean isAdmin() {
        return !autenticado() || papel() == Papel.ADMIN;
    }

    public boolean temPapel(Papel... papeis) {
        Papel atual = papel();
        if (atual == null) return true;
        for (Papel p : papeis) if (p == atual) return true;
        return false;
    }

    /** Garante que o usuário só mexe na própria empresa (ADMIN e sistema podem tudo). */
    public void exigirEmpresa(Long empresaId) {
        if (isAdmin()) return;
        if (!Objects.equals(empresaId, empresaId())) {
            throw new AcessoNegadoException("Você só pode acessar dados da sua empresa.");
        }
    }

    /** Empresa a filtrar nas listagens: ADMIN escolhe (null = todas); demais ficam na própria. */
    public Long filtroEmpresa(Long solicitada) {
        if (isAdmin()) return solicitada;
        if (solicitada != null && !solicitada.equals(empresaId())) {
            throw new AcessoNegadoException("Você só pode acessar dados da sua empresa.");
        }
        return empresaId();
    }

    private static Long numero(Object o) {
        return o instanceof Number n ? n.longValue() : null;
    }
}
