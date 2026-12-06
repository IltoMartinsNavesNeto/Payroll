package br.com.payroll.seguranca;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public final class UsuarioDto {
    private UsuarioDto() {
    }

    public record Login(@NotBlank @Email String email, @NotBlank String senha) {
    }

    public record LoginResposta(String token, Resposta usuario) {
    }

    public record TrocaSenha(@NotBlank String senhaAtual, @NotBlank @Size(min = 8) String novaSenha) {
    }

    public record Requisicao(@NotBlank String nome, @NotBlank @Email String email, @NotNull Papel papel,
                             Long empresaId, Long colaboradorId, @Size(min = 8) String senha, Boolean ativo) {
    }

    public record Resposta(Long id, String nome, String email, Papel papel, Long empresaId, Long colaboradorId,
                           boolean ativo, LocalDateTime ultimoAcesso) {
        public static Resposta de(Usuario u) {
            return new Resposta(u.getId(), u.getNome(), u.getEmail(), u.getPapel(), u.getEmpresaId(),
                    u.getColaboradorId(), u.isAtivo(), u.getUltimoAcesso());
        }
    }
}
