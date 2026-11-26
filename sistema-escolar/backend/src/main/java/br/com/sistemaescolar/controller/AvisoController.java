package br.com.sistemaescolar.controller;

import br.com.sistemaescolar.dto.AvisoDto;
import br.com.sistemaescolar.service.AvisoService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/avisos")
@RequiredArgsConstructor
public class AvisoController {

    private final AvisoService avisoService;

    @GetMapping
    @PreAuthorize("hasAnyRole('DIRETORA','PROFESSOR')")
    public List<AvisoDto.Resposta> listar(@RequestParam(required = false) String busca) {
        return avisoService.listar(busca);
    }

    /** Abre o aviso. Para professores, registra a leitura (data e hora). */
    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('DIRETORA','PROFESSOR')")
    public AvisoDto.Resposta abrir(@PathVariable Long id) {
        return avisoService.abrir(id);
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('DIRETORA')")
    public AvisoDto.Resposta publicar(@RequestParam String titulo,
                                      @RequestParam String conteudo,
                                      @RequestParam(required = false) List<MultipartFile> arquivos) {
        return avisoService.publicar(titulo, conteudo, arquivos);
    }

    @GetMapping("/{id}/leitura")
    @PreAuthorize("hasRole('DIRETORA')")
    public AvisoDto.RelatorioLeitura leitura(@PathVariable Long id) {
        return avisoService.leitura(id);
    }
}
