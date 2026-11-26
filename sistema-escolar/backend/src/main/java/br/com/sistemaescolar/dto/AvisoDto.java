package br.com.sistemaescolar.dto;

import java.time.LocalDateTime;
import java.util.List;

public final class AvisoDto {

    private AvisoDto() {
    }

    /**
     * lido/visualizadoEm: preenchidos para o professor logado.
     * totalVisualizacoes/totalProfessores: preenchidos para a diretora.
     */
    public record Resposta(Long id, String titulo, String conteudo, LocalDateTime publicadoEm, String autorNome,
                           List<AnexoDto> anexos, Boolean lido, LocalDateTime visualizadoEm,
                           Long totalVisualizacoes, Long totalProfessores) {
    }

    public record Visualizacao(Long professorId, String nome, String matricula, boolean visualizado,
                               LocalDateTime visualizadoEm) {
    }

    public record RelatorioLeitura(Long avisoId, String titulo, LocalDateTime publicadoEm, long totalProfessores,
                                   long totalVisualizaram, List<Visualizacao> professores) {
    }
}
