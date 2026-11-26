package br.com.sistemaescolar.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;
import java.util.List;

public final class SetorDto {

    private SetorDto() {
    }

    public record Resumo(Long id, String nome) {
    }

    public record Resposta(Long id, String nome, String descricao, boolean ativo, LocalDateTime criadoEm,
                           long totalProfessores, long totalManuais) {
    }

    public record SalvarRequest(
            @NotBlank(message = "Informe o nome do setor.") @Size(max = 100, message = "Nome muito longo.") String nome,
            @Size(max = 255, message = "Descrição muito longa.") String descricao,
            Boolean ativo) {
    }

    public record VinculoRequest(@NotNull(message = "Informe a lista de professores.") List<Long> professorIds) {
    }
}
