package br.com.payroll.seguranca;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.util.Base64;

/** Cria o primeiro administrador quando a tabela de usuários está vazia. */
@Component
public class AdminInicial implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminInicial.class);

    private final UsuarioRepository repo;
    private final PasswordEncoder encoder;
    private final String email;
    private final String senha;

    public AdminInicial(UsuarioRepository repo, PasswordEncoder encoder,
                        @Value("${payroll.admin.email}") String email,
                        @Value("${payroll.admin.senha:}") String senha) {
        this.repo = repo;
        this.encoder = encoder;
        this.email = email;
        this.senha = senha;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (repo.count() > 0) return;
        String s = senha;
        boolean gerada = s == null || s.isBlank();
        if (gerada) {
            byte[] b = new byte[12];
            new SecureRandom().nextBytes(b);
            s = Base64.getUrlEncoder().withoutPadding().encodeToString(b);
        }
        Usuario u = new Usuario();
        u.setNome("Administrador");
        u.setEmail(email.toLowerCase());
        u.setPapel(Papel.ADMIN);
        u.setSenhaHash(encoder.encode(s));
        repo.save(u);
        if (gerada) {
            log.warn("=== Usuário administrador criado: {} / senha: {} (troque após o primeiro acesso) ===", email, s);
        } else {
            log.info("Usuário administrador criado: {}", email);
        }
    }
}
