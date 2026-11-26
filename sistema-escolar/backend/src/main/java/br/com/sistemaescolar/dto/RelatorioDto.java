package br.com.sistemaescolar.dto;

import br.com.sistemaescolar.entity.StatusEntrega;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;
import java.util.List;

public final class RelatorioDto {

    private RelatorioDto() {
    }

    public record SolicitacaoRequest(
            @NotBlank(message = "Informe o título.") @Size(max = 200, message = "Título muito longo.") String titulo,
            @Size(max = 5000, message = "Descrição muito longa.") String descricao,
            @NotNull(message = "Informe o prazo de entrega.") LocalDateTime prazo,
            @NotEmpty(message = "Selecione ao menos um professor destinatário.") List<Long> professorIds) {
    }

    /** Situação de um professor destinatário em uma solicitação. */
    public record Destinatario(Long professorId, String nome, String matricula, StatusEntrega status,
                               boolean entregueComAtraso, Long relatorioId, LocalDateTime enviadoEm) {
    }

    public record Solicitacao(Long id, String titulo, String descricao, LocalDateTime criadoEm, LocalDateTime prazo,
                              String criadoPorNome, boolean prazoVencido,
                              long totalDestinatarios, long totalEntregues, long totalPendentes, long totalAtrasados,
                              /* preenchidos apenas para o professor logado */
                              StatusEntrega meuStatus, Long meuRelatorioId,
                              /* preenchido apenas no detalhe (diretora) */
                              List<Destinatario> destinatarios) {
    }

    public record Resposta(Long id, String titulo, String observacao, LocalDateTime enviadoEm,
                           Long professorId, String professorNome,
                           Long solicitacaoId, String solicitacaoTitulo, LocalDateTime prazo, boolean foraDoPrazo,
                           List<AnexoDto> anexos) {
    }

    /** Linha do painel de controle de prazos (professor atrasado em uma solicitação). */
    public record Atraso(Long solicitacaoId, String solicitacaoTitulo, LocalDateTime prazo,
                         Long professorId, String professorNome, long diasAtraso) {
    }
}
