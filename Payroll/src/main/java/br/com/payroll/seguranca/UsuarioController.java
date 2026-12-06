package br.com.payroll.seguranca;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/usuarios")
@PreAuthorize("hasAnyRole('ADMIN','RH')")
public class UsuarioController {

    private final UsuarioService service;

    public UsuarioController(UsuarioService service) {
        this.service = service;
    }

    @GetMapping
    public List<UsuarioDto.Resposta> listar() {
        return service.listar();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UsuarioDto.Resposta criar(@Valid @RequestBody UsuarioDto.Requisicao req) {
        return service.criar(req);
    }

    @PutMapping("/{id}")
    public UsuarioDto.Resposta atualizar(@PathVariable Long id, @Valid @RequestBody UsuarioDto.Requisicao req) {
        return service.atualizar(id, req);
    }
}
