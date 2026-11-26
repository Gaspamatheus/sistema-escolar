package br.com.sistemaescolar.controller;

import br.com.sistemaescolar.service.AnexoService;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;

/**
 * Único ponto de acesso aos arquivos. Exige autenticação (token) e verifica a permissão do usuário
 * para o anexo solicitado; o caminho físico nunca é exposto.
 */
@RestController
@RequestMapping("/api/anexos")
@RequiredArgsConstructor
public class AnexoController {

    private final AnexoService anexoService;

    @GetMapping("/{id}/arquivo")
    public ResponseEntity<Resource> arquivo(@PathVariable Long id,
                                            @RequestParam(defaultValue = "false") boolean download) {
        AnexoService.ArquivoDownload arq = anexoService.obterArquivo(id);
        ContentDisposition disposicao = (download ? ContentDisposition.attachment() : ContentDisposition.inline())
                .filename(arq.nomeOriginal(), StandardCharsets.UTF_8)
                .build();
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(arq.tipoMime()))
                .contentLength(arq.tamanho())
                .cacheControl(CacheControl.noStore())
                .header(HttpHeaders.CONTENT_DISPOSITION, disposicao.toString())
                .body(arq.recurso());
    }
}
