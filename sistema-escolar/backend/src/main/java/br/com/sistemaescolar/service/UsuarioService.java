package br.com.sistemaescolar.service;

import br.com.sistemaescolar.dto.UsuarioDto;
import br.com.sistemaescolar.entity.Perfil;
import br.com.sistemaescolar.entity.Usuario;
import br.com.sistemaescolar.exception.NegocioException;
import br.com.sistemaescolar.exception.RecursoNaoEncontradoException;
import br.com.sistemaescolar.repository.ProfessorRepository;
import br.com.sistemaescolar.repository.UsuarioRepository;
import br.com.sistemaescolar.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** Gerenciamento dos cadastros de usuários (perfil Administrador). */
@Service
@RequiredArgsConstructor
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final ProfessorRepository professorRepository;
    private final PasswordEncoder passwordEncoder;

    @Transactional(readOnly = true)
    public List<UsuarioDto.Resposta> listar(Perfil perfil) {
        List<Usuario> usuarios = perfil == null ? usuarioRepository.findAllByOrderByNomeAsc()
                : usuarioRepository.findByPerfilOrderByNomeAsc(perfil);
        Map<Long, Long> professorPorUsuario = professorRepository.findAllComUsuario().stream()
                .collect(Collectors.toMap(p -> p.getUsuario().getId(), p -> p.getId()));
        return usuarios.stream().map(u -> dto(u, professorPorUsuario.get(u.getId()))).toList();
    }

    @Transactional
    public UsuarioDto.Resposta criar(UsuarioDto.CriarRequest req) {
        if (req.perfil() == Perfil.PROFESSOR) {
            throw new NegocioException("Professores devem ser cadastrados pelo módulo \"Professores\", "
                    + "que também registra matrícula e setores.");
        }
        validarUnicidade(req.login(), req.email(), null);
        Usuario u = new Usuario();
        u.setNome(req.nome().trim());
        u.setLogin(req.login().trim().toLowerCase());
        u.setEmail(DtoMapper.vazioParaNulo(req.email()));
        u.setSenhaHash(passwordEncoder.encode(req.senha()));
        u.setPerfil(req.perfil());
        u.setAtivo(true);
        return dto(usuarioRepository.save(u), null);
    }

    @Transactional
    public UsuarioDto.Resposta atualizar(Long id, UsuarioDto.AtualizarRequest req) {
        Usuario u = buscar(id);
        validarUnicidade(req.login(), req.email(), id);
        u.setNome(req.nome().trim());
        u.setLogin(req.login().trim().toLowerCase());
        u.setEmail(DtoMapper.vazioParaNulo(req.email()));
        return dto(u, professorRepository.findByUsuarioId(id).map(p -> p.getId()).orElse(null));
    }

    @Transactional
    public UsuarioDto.Resposta alterarStatus(Long id, boolean ativo) {
        Usuario u = buscar(id);
        if (!ativo) {
            if (u.getId().equals(SecurityUtils.usuarioAtual().getId())) {
                throw new NegocioException("Você não pode desativar o seu próprio usuário.");
            }
            if (u.getPerfil() == Perfil.ADMIN && u.isAtivo()
                    && usuarioRepository.countByPerfilAndAtivoTrue(Perfil.ADMIN) <= 1) {
                throw new NegocioException("É necessário manter ao menos um administrador ativo.");
            }
        }
        u.setAtivo(ativo);
        return dto(u, professorRepository.findByUsuarioId(id).map(p -> p.getId()).orElse(null));
    }

    @Transactional
    public void redefinirSenha(Long id, String novaSenha) {
        Usuario u = buscar(id);
        u.setSenhaHash(passwordEncoder.encode(novaSenha));
        u.setAtualizadoEm(java.time.LocalDateTime.now());
    }

    void validarUnicidade(String login, String email, Long idAtual) {
        String l = login.trim();
        boolean loginEmUso = idAtual == null ? usuarioRepository.existsByLoginIgnoreCase(l)
                : usuarioRepository.existsByLoginIgnoreCaseAndIdNot(l, idAtual);
        if (loginEmUso) {
            throw new NegocioException("O login \"" + l + "\" já está em uso.");
        }
        String e = DtoMapper.vazioParaNulo(email);
        if (e != null) {
            boolean emailEmUso = idAtual == null ? usuarioRepository.existsByEmailIgnoreCase(e)
                    : usuarioRepository.existsByEmailIgnoreCaseAndIdNot(e, idAtual);
            if (emailEmUso) {
                throw new NegocioException("O e-mail \"" + e + "\" já está cadastrado.");
            }
        }
    }

    private Usuario buscar(Long id) {
        return usuarioRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário não encontrado."));
    }

    private static UsuarioDto.Resposta dto(Usuario u, Long professorId) {
        return new UsuarioDto.Resposta(u.getId(), u.getNome(), u.getLogin(), u.getEmail(), u.getPerfil(), u.isAtivo(),
                u.getCriadoEm(), u.getUltimoAcesso(), professorId);
    }
}
