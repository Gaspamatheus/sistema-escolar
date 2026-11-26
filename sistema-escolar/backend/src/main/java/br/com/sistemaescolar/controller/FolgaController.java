package br.com.sistemaescolar.controller;

import br.com.sistemaescolar.dto.SolicitacaoDto;
import br.com.sistemaescolar.entity.StatusFolga;
import br.com.sistemaescolar.service.FolgaService;
import jakarta.validation.Valid;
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
@RequestMapping("/api/folgas")
@RequiredArgsConstructor
public class FolgaController {

    private final FolgaService folgaService;

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('PROFESSOR')")
    public SolicitacaoDto.Folga solicitar(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataFolga,
            @RequestParam(required = false) String motivo,
            @RequestParam(required = false) MultipartFile arquivo) {
        return folgaService.solicitar(dataFolga, motivo, arquivo);
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('DIRETORA','PROFESSOR')")
    public List<SolicitacaoDto.Folga> listar(
            @RequestParam(required = false) Long professorId,
            @RequestParam(required = false) StatusFolga status,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate inicio,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fim) {
        return folgaService.listar(professorId, status, inicio, fim);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('DIRETORA','PROFESSOR')")
    public SolicitacaoDto.Folga detalhar(@PathVariable Long id) {
        return folgaService.detalhar(id);
    }

    @PatchMapping("/{id}/decisao")
    @PreAuthorize("hasRole('DIRETORA')")
    public SolicitacaoDto.Folga decidir(@PathVariable Long id, @Valid @RequestBody SolicitacaoDto.DecisaoRequest req) {
        return folgaService.decidir(id, req);
    }
}
