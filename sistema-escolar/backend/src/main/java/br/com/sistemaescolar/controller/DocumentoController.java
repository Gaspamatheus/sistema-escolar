package br.com.sistemaescolar.controller;

import br.com.sistemaescolar.dto.DocumentoDto;
import br.com.sistemaescolar.dto.PageResponse;
import br.com.sistemaescolar.entity.CategoriaAnexo;
import br.com.sistemaescolar.service.DocumentoService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

/** Pesquisa e filtragem de documentos, respeitando as permissões de cada perfil. */
@RestController
@RequestMapping("/api/documentos")
@RequiredArgsConstructor
public class DocumentoController {

    private final DocumentoService documentoService;

    @GetMapping
    public PageResponse<DocumentoDto> pesquisar(
            @RequestParam(required = false) CategoriaAnexo categoria,
            @RequestParam(required = false) Long professorId,
            @RequestParam(required = false) Long setorId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate inicio,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fim,
            @RequestParam(required = false) String busca,
            @RequestParam(defaultValue = "0") int pagina,
            @RequestParam(defaultValue = "20") int tamanho) {
        return documentoService.pesquisar(categoria, professorId, setorId, inicio, fim, busca, pagina, tamanho);
    }
}
