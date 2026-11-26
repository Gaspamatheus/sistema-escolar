package br.com.sistemaescolar.controller;

import br.com.sistemaescolar.dto.ProfessorDto;
import br.com.sistemaescolar.dto.SetorDto;
import br.com.sistemaescolar.service.SetorService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/setores")
@RequiredArgsConstructor
public class SetorController {

    private final SetorService setorService;

    @GetMapping
    public List<SetorDto.Resposta> listar(@RequestParam(defaultValue = "false") boolean apenasAtivos) {
        return setorService.listar(apenasAtivos);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    public SetorDto.Resposta criar(@Valid @RequestBody SetorDto.SalvarRequest req) {
        return setorService.criar(req);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public SetorDto.Resposta atualizar(@PathVariable Long id, @Valid @RequestBody SetorDto.SalvarRequest req) {
        return setorService.atualizar(id, req);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> excluir(@PathVariable Long id) {
        setorService.excluir(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/professores")
    @PreAuthorize("hasAnyRole('ADMIN','DIRETORA')")
    public List<ProfessorDto.Resposta> professores(@PathVariable Long id) {
        return setorService.professoresDoSetor(id);
    }

    @PutMapping("/{id}/professores")
    @PreAuthorize("hasRole('ADMIN')")
    public List<ProfessorDto.Resposta> vincular(@PathVariable Long id, @Valid @RequestBody SetorDto.VinculoRequest req) {
        return setorService.vincularProfessores(id, req.professorIds());
    }
}
