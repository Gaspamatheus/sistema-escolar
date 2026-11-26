package br.com.sistemaescolar.controller;

import br.com.sistemaescolar.dto.UsuarioDto;
import br.com.sistemaescolar.entity.Perfil;
import br.com.sistemaescolar.service.UsuarioService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/usuarios")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class UsuarioController {

    private final UsuarioService usuarioService;

    @GetMapping
    public List<UsuarioDto.Resposta> listar(@RequestParam(required = false) Perfil perfil) {
        return usuarioService.listar(perfil);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UsuarioDto.Resposta criar(@Valid @RequestBody UsuarioDto.CriarRequest req) {
        return usuarioService.criar(req);
    }

    @PutMapping("/{id}")
    public UsuarioDto.Resposta atualizar(@PathVariable Long id, @Valid @RequestBody UsuarioDto.AtualizarRequest req) {
        return usuarioService.atualizar(id, req);
    }

    @PatchMapping("/{id}/status")
    public UsuarioDto.Resposta status(@PathVariable Long id, @Valid @RequestBody UsuarioDto.StatusRequest req) {
        return usuarioService.alterarStatus(id, req.ativo());
    }

    @PutMapping("/{id}/senha")
    public ResponseEntity<Void> redefinirSenha(@PathVariable Long id,
                                               @Valid @RequestBody UsuarioDto.RedefinirSenhaRequest req) {
        usuarioService.redefinirSenha(id, req.novaSenha());
        return ResponseEntity.noContent().build();
    }
}
