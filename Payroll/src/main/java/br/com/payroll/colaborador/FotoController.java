package br.com.payroll.colaborador;

import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.Duration;
import java.util.Map;

/** Foto do colaborador. Leitura para quem vê a ficha; envio e remoção para ADMIN/RH. */
@RestController
@RequestMapping("/api/colaboradores/{id}/foto")
public class FotoController {

    private final FotoService fotos;

    public FotoController(FotoService fotos) {
        this.fotos = fotos;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','RH','GESTOR')")
    public ResponseEntity<byte[]> obter(@PathVariable Long id) {
        FotoService.Foto f = fotos.obter(id);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(f.tipo()))
                .cacheControl(CacheControl.maxAge(Duration.ofDays(7)).cachePrivate())
                .eTag(String.valueOf(f.versao()))
                .body(f.conteudo());
    }

    @PutMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyRole('ADMIN','RH')")
    public Map<String, Long> enviar(@PathVariable Long id, @RequestPart("arquivo") MultipartFile arquivo) throws IOException {
        return Map.of("fotoVersao", fotos.salvar(id, arquivo.getBytes()));
    }

    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAnyRole('ADMIN','RH')")
    public void remover(@PathVariable Long id) {
        fotos.remover(id);
    }
}
