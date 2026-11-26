package br.com.sistemaescolar.dto;

import br.com.sistemaescolar.entity.Perfil;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public final class AuthDto {

    private AuthDto() {
    }

    public record LoginRequest(
            @NotBlank(message = "Informe o usuário.") String login,
            @NotBlank(message = "Informe a senha.") String senha) {
    }

    public record UsuarioLogado(Long id, String nome, String login, String email, Perfil perfil, Long professorId) {
    }

    public record LoginResponse(String token, long expiraEmMinutos, UsuarioLogado usuario) {
    }

    public record AlterarSenhaRequest(
            @NotBlank(message = "Informe a senha atual.") String senhaAtual,
            @NotBlank(message = "Informe a nova senha.")
            @Size(min = 8, max = 72, message = "A nova senha deve ter entre 8 e 72 caracteres.") String novaSenha) {
    }
}
