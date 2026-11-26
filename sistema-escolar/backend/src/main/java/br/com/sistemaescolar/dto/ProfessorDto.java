package br.com.sistemaescolar.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.List;

public final class ProfessorDto {

    private ProfessorDto() {
    }

    public record Resposta(Long id, Long usuarioId, String nome, String login, String email, boolean ativo,
                           String matricula, String telefone, String disciplina, LocalDate dataAdmissao,
                           List<SetorDto.Resumo> setores) {
    }

    public record Resumo(Long id, String nome, String matricula) {
    }

    public record SalvarRequest(
            @NotBlank(message = "Informe o nome.") @Size(max = 150, message = "Nome muito longo.") String nome,
            @NotBlank(message = "Informe o login.")
            @Pattern(regexp = "^[a-zA-Z0-9._-]{3,60}$",
                    message = "Login deve ter de 3 a 60 caracteres (letras, números, ponto, hífen ou sublinhado).")
            String login,
            @Email(message = "E-mail inválido.") @Size(max = 150) String email,
            /* Obrigatória no cadastro; opcional na edição (em branco mantém a atual). */
            @Size(max = 72, message = "A senha deve ter no máximo 72 caracteres.") String senha,
            @NotBlank(message = "Informe a matrícula.") @Size(max = 30, message = "Matrícula muito longa.") String matricula,
            @Size(max = 20, message = "Telefone muito longo.") String telefone,
            @Size(max = 100, message = "Disciplina muito longa.") String disciplina,
            LocalDate dataAdmissao,
            List<Long> setorIds,
            Boolean ativo) {
    }
}
