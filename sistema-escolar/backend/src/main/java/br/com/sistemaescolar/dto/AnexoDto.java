package br.com.sistemaescolar.dto;

import br.com.sistemaescolar.entity.Anexo;
import br.com.sistemaescolar.entity.CategoriaAnexo;

import java.time.LocalDateTime;
import java.util.List;

public record AnexoDto(Long id, String nomeOriginal, String tipoMime, long tamanhoBytes, CategoriaAnexo categoria,
                       LocalDateTime enviadoEm, String enviadoPorNome, boolean pdf) {

    public static AnexoDto de(Anexo a) {
        return new AnexoDto(a.getId(), a.getNomeOriginal(), a.getTipoMime(), a.getTamanhoBytes(), a.getCategoria(),
                a.getEnviadoEm(), a.getEnviadoPor().getNome(), a.isPdf());
    }

    public static List<AnexoDto> de(List<Anexo> anexos) {
        return anexos.stream().map(AnexoDto::de).toList();
    }
}
