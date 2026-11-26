package br.com.sistemaescolar.controller;

import br.com.sistemaescolar.dto.SolicitacaoDto;
import br.com.sistemaescolar.entity.StatusAtestado;
import br.com.sistemaescolar.service.AtestadoService;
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

/** Atestados médicos: acesso restrito à diretora e ao professor dono do documento. */
@RestController
@RequestMapping("/api/atestados")
@RequiredArgsConstructor
public class AtestadoController {

    private final AtestadoService atestadoService;

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('PROFESSOR')")
    public SolicitacaoDto.Atestado enviar(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataInicio,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataFim,
            @RequestParam(required = false) String observacao,
            @RequestParam(required = false) MultipartFile arquivo) {
        return atestadoService.enviar(dataInicio, dataFim, observacao, arquivo);
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('DIRETORA','PROFESSOR')")
    public List<SolicitacaoDto.Atestado> listar(
            @RequestParam(required = false) Long professorId,
            @RequestParam(required = false) StatusAtestado status,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate inicio,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fim) {
        return atestadoService.listar(professorId, status, inicio, fim);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('DIRETORA','PROFESSOR')")
    public SolicitacaoDto.Atestado detalhar(@PathVariable Long id) {
        return atestadoService.detalhar(id);
    }

    @PatchMapping("/{id}/decisao")
    @PreAuthorize("hasRole('DIRETORA')")
    public SolicitacaoDto.Atestado decidir(@PathVariable Long id, @Valid @RequestBody SolicitacaoDto.DecisaoRequest req) {
        return atestadoService.decidir(id, req);
    }
}
