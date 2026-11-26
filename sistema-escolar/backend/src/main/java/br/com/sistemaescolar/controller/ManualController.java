package br.com.sistemaescolar.controller;

import br.com.sistemaescolar.dto.ManualDto;
import br.com.sistemaescolar.service.ManualService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/manuais")
@RequiredArgsConstructor
public class ManualController {

    private final ManualService manualService;

    @GetMapping
    public List<ManualDto> listar(@RequestParam(required = false) String categoria,
                                  @RequestParam(required = false) Long setorId,
                                  @RequestParam(required = false) String busca) {
        return manualService.listar(categoria, setorId, busca);
    }

    @GetMapping("/categorias")
    public List<String> categorias() {
        return manualService.categorias();
    }

    @GetMapping("/{id}")
    public ManualDto detalhar(@PathVariable Long id) {
        return manualService.detalhar(id);
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    public ManualDto criar(@RequestParam String titulo,
                           @RequestParam(required = false) String descricao,
                           @RequestParam String categoria,
                           @RequestParam(required = false) List<Long> setorIds,
                           @RequestParam(required = false) MultipartFile arquivo) {
        return manualService.criar(titulo, descricao, categoria, setorIds, arquivo);
    }

    @PutMapping(value = "/{id}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('ADMIN')")
    public ManualDto atualizar(@PathVariable Long id,
                               @RequestParam String titulo,
                               @RequestParam(required = false) String descricao,
                               @RequestParam String categoria,
                               @RequestParam(required = false) List<Long> setorIds,
                               @RequestParam(required = false) MultipartFile arquivo) {
        return manualService.atualizar(id, titulo, descricao, categoria, setorIds, arquivo);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> excluir(@PathVariable Long id) {
        manualService.excluir(id);
        return ResponseEntity.noContent().build();
    }
}
