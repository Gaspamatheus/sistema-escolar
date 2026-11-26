package br.com.sistemaescolar.controller;

import br.com.sistemaescolar.dto.AuthDto;
import br.com.sistemaescolar.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/login")
    public AuthDto.LoginResponse login(@Valid @RequestBody AuthDto.LoginRequest req) {
        return authService.login(req);
    }

    @GetMapping("/me")
    public AuthDto.UsuarioLogado me() {
        return authService.me();
    }

    @PutMapping("/senha")
    public ResponseEntity<Void> alterarSenha(@Valid @RequestBody AuthDto.AlterarSenhaRequest req) {
        authService.alterarSenha(req);
        return ResponseEntity.noContent().build();
    }
}
