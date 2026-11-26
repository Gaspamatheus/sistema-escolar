package br.com.sistemaescolar.dto;

import br.com.sistemaescolar.entity.StatusAtestado;
import br.com.sistemaescolar.entity.StatusFolga;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/** DTOs de atestados médicos e solicitações de folga. */
public final class SolicitacaoDto {

    private SolicitacaoDto() {
    }

    public record DecisaoRequest(
            @NotNull(message = "Informe se a solicitação foi aprovada ou reprovada.") Boolean aprovado,
            @Size(max = 2000, message = "Justificativa muito longa.") String justificativa) {
    }

    public record Atestado(Long id, Long professorId, String professorNome, String professorMatricula,
                           LocalDate dataInicio, LocalDate dataFim, String observacao, StatusAtestado status,
                           LocalDateTime enviadoEm, String decididoPorNome, LocalDateTime decididoEm,
                           String justificativa, List<AnexoDto> anexos) {
    }

    public record Folga(Long id, Long professorId, String professorNome, String professorMatricula,
                        LocalDate dataFolga, String motivo, StatusFolga status, LocalDateTime criadoEm,
                        String decididoPorNome, LocalDateTime decididoEm, String justificativa,
                        List<AnexoDto> anexos) {
    }
}
