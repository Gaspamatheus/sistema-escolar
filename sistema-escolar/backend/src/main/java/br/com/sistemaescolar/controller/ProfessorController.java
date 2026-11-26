package br.com.sistemaescolar.controller;

import br.com.sistemaescolar.dto.DashboardDto;
import br.com.sistemaescolar.dto.ProfessorDto;
import br.com.sistemaescolar.service.DashboardService;
import br.com.sistemaescolar.service.ProfessorService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/professores")
@RequiredArgsConstructor
public class ProfessorController {

    private final ProfessorService professorService;
    private final DashboardService dashboardService;

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','DIRETORA')")
    public List<ProfessorDto.Resposta> listar(@RequestParam(required = false) String busca,
                                              @RequestParam(required = false) Long setorId,
                                              @RequestParam(required = false) Boolean ativo) {
        return professorService.listar(busca, setorId, ativo);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','DIRETORA')")
    public ProfessorDto.Resposta detalhar(@PathVariable Long id) {
        return professorService.detalhar(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    public ProfessorDto.Resposta criar(@Valid @RequestBody ProfessorDto.SalvarRequest req) {
        return professorService.criar(req);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ProfessorDto.Resposta atualizar(@PathVariable Long id, @Valid @RequestBody ProfessorDto.SalvarRequest req) {
        return professorService.atualizar(id, req);
    }

    @PutMapping("/{id}/setores")
    @PreAuthorize("hasRole('ADMIN')")
    public ProfessorDto.Resposta setores(@PathVariable Long id, @RequestBody List<Long> setorIds) {
        return professorService.definirSetores(id, setorIds);
    }

    /** Acompanhamento das atividades do professor pela diretora. */
    @GetMapping("/{id}/atividades")
    @PreAuthorize("hasRole('DIRETORA')")
    public DashboardDto.AtividadesProfessor atividades(@PathVariable Long id) {
        return dashboardService.atividadesProfessor(id);
    }
}
