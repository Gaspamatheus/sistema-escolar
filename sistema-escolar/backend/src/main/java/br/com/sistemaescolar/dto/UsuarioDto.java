package br.com.sistemaescolar.dto;

import br.com.sistemaescolar.entity.Perfil;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public final class UsuarioDto {

    private UsuarioDto() {
    }

    public record Resposta(Long id, String nome, String login, String email, Perfil perfil, boolean ativo,
                           LocalDateTime criadoEm, LocalDateTime ultimoAcesso, Long professorId) {
    }

    public record CriarRequest(
            @NotBlank(message = "Informe o nome.") @Size(max = 150, message = "Nome muito longo.") String nome,
            @NotBlank(message = "Informe o login.")
            @Pattern(regexp = "^[a-zA-Z0-9._-]{3,60}$",
                    message = "Login deve ter de 3 a 60 caracteres (letras, números, ponto, hífen ou sublinhado).")
            String login,
            @Email(message = "E-mail inválido.") @Size(max = 150) String email,
            @NotBlank(message = "Informe a senha.")
            @Size(min = 8, max = 72, message = "A senha deve ter entre 8 e 72 caracteres.") String senha,
            @NotNull(message = "Informe o perfil.") Perfil perfil) {
    }

    public record AtualizarRequest(
            @NotBlank(message = "Informe o nome.") @Size(max = 150, message = "Nome muito longo.") String nome,
            @NotBlank(message = "Informe o login.")
            @Pattern(regexp = "^[a-zA-Z0-9._-]{3,60}$",
                    message = "Login deve ter de 3 a 60 caracteres (letras, números, ponto, hífen ou sublinhado).")
            String login,
            @Email(message = "E-mail inválido.") @Size(max = 150) String email) {
    }

    public record StatusRequest(@NotNull(message = "Informe o status.") Boolean ativo) {
    }

    public record RedefinirSenhaRequest(
            @NotBlank(message = "Informe a nova senha.")
            @Size(min = 8, max = 72, message = "A senha deve ter entre 8 e 72 caracteres.") String novaSenha) {
    }
}
