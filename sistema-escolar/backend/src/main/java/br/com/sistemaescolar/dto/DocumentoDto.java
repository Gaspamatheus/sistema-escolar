package br.com.sistemaescolar.dto;

import br.com.sistemaescolar.entity.CategoriaAnexo;

import java.time.LocalDateTime;
import java.util.List;

/** Linha do resultado da pesquisa/filtragem de documentos. */
public record DocumentoDto(Long anexoId, String nomeOriginal, String tipoMime, long tamanhoBytes, boolean pdf,
                           CategoriaAnexo categoria, LocalDateTime enviadoEm, String enviadoPorNome,
                           Long professorId, String professorNome, List<String> setores,
                           Long referenciaId, String referenciaTitulo) {
}
