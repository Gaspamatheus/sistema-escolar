package br.com.sistemaescolar.dto;

import java.time.LocalDateTime;
import java.util.List;

public record ManualDto(Long id, String titulo, String descricao, String categoria, LocalDateTime criadoEm,
                        LocalDateTime atualizadoEm, String criadoPorNome, List<SetorDto.Resumo> setores,
                        AnexoDto arquivo) {
}
