package br.com.sistemaescolar.controller;

import br.com.sistemaescolar.dto.RelatorioDto;
import br.com.sistemaescolar.service.SolicitacaoRelatorioService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/solicitacoes-relatorios")
@RequiredArgsConstructor
public class SolicitacaoRelatorioController {

    private final SolicitacaoRelatorioService service;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('DIRETORA')")
    public RelatorioDto.Solicitacao criar(@Valid @RequestBody RelatorioDto.SolicitacaoRequest req) {
        return service.criar(req);
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('DIRETORA','PROFESSOR')")
    public List<RelatorioDto.Solicitacao> listar() {
        return service.listar();
    }

    @GetMapping("/atrasos")
    @PreAuthorize("hasRole('DIRETORA')")
    public List<RelatorioDto.Atraso> atrasos() {
        return service.atrasos();
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('DIRETORA','PROFESSOR')")
    public RelatorioDto.Solicitacao detalhar(@PathVariable Long id) {
        return service.detalhar(id);
    }
}
