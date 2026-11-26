package br.com.sistemaescolar.controller;

import br.com.sistemaescolar.dto.RelatorioDto;
import br.com.sistemaescolar.service.RelatorioService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/relatorios")
@RequiredArgsConstructor
public class RelatorioController {

    private final RelatorioService relatorioService;

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('PROFESSOR')")
    public RelatorioDto.Resposta enviar(@RequestParam(required = false) Long solicitacaoId,
                                        @RequestParam(required = false) String titulo,
                                        @RequestParam(required = false) String observacao,
                                        @RequestParam(required = false) List<MultipartFile> arquivos) {
        return relatorioService.enviar(solicitacaoId, titulo, observacao, arquivos);
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('DIRETORA','PROFESSOR')")
    public List<RelatorioDto.Resposta> listar(
            @RequestParam(required = false) Long professorId,
            @RequestParam(required = false) Long solicitacaoId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate inicio,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fim) {
        return relatorioService.listar(professorId, solicitacaoId, inicio, fim);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('DIRETORA','PROFESSOR')")
    public RelatorioDto.Resposta detalhar(@PathVariable Long id) {
        return relatorioService.detalhar(id);
    }
}
