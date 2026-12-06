package br.com.payroll.seguranca;

import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final UsuarioService service;

    public AuthController(UsuarioService service) {
        this.service = service;
    }

    @PostMapping("/login")
    public UsuarioDto.LoginResposta login(@Valid @RequestBody UsuarioDto.Login req) {
        return service.login(req);
    }

    @GetMapping("/eu")
    public UsuarioDto.Resposta eu() {
        return service.eu();
    }

    @PostMapping("/senha")
    public void trocarSenha(@Valid @RequestBody UsuarioDto.TrocaSenha req) {
        service.trocarSenha(req);
    }
}
