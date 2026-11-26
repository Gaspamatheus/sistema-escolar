package br.com.sistemaescolar.service;

import br.com.sistemaescolar.dto.AuthDto;
import br.com.sistemaescolar.entity.Usuario;
import br.com.sistemaescolar.exception.NegocioException;
import br.com.sistemaescolar.exception.RecursoNaoEncontradoException;
import br.com.sistemaescolar.repository.ProfessorRepository;
import br.com.sistemaescolar.repository.UsuarioRepository;
import br.com.sistemaescolar.security.JwtService;
import br.com.sistemaescolar.security.SecurityUtils;
import br.com.sistemaescolar.security.UsuarioAutenticado;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final UsuarioRepository usuarioRepository;
    private final ProfessorRepository professorRepository;
    private final PasswordEncoder passwordEncoder;

    @Transactional
    public AuthDto.LoginResponse login(AuthDto.LoginRequest req) {
        Authentication auth = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(req.login().trim(), req.senha()));
        UsuarioAutenticado principal = (UsuarioAutenticado) auth.getPrincipal();
        Usuario usuario = usuarioRepository.findById(principal.getId())
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário não encontrado."));
        usuario.setUltimoAcesso(LocalDateTime.now());
        return new AuthDto.LoginResponse(jwtService.gerarToken(principal), jwtService.getExpiracaoMinutos(),
                usuarioLogado(usuario));
    }

    @Transactional(readOnly = true)
    public AuthDto.UsuarioLogado me() {
        Usuario u = usuarioRepository.findById(SecurityUtils.usuarioAtual().getId())
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário não encontrado."));
        return usuarioLogado(u);
    }

    @Transactional
    public void alterarSenha(AuthDto.AlterarSenhaRequest req) {
        Usuario u = usuarioRepository.findById(SecurityUtils.usuarioAtual().getId())
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário não encontrado."));
        if (!passwordEncoder.matches(req.senhaAtual(), u.getSenhaHash())) {
            throw new NegocioException("A senha atual não confere.");
        }
        if (passwordEncoder.matches(req.novaSenha(), u.getSenhaHash())) {
            throw new NegocioException("A nova senha deve ser diferente da atual.");
        }
        u.setSenhaHash(passwordEncoder.encode(req.novaSenha()));
    }

    private AuthDto.UsuarioLogado usuarioLogado(Usuario u) {
        Long professorId = professorRepository.findByUsuarioId(u.getId()).map(p -> p.getId()).orElse(null);
        return new AuthDto.UsuarioLogado(u.getId(), u.getNome(), u.getLogin(), u.getEmail(), u.getPerfil(), professorId);
    }
}
