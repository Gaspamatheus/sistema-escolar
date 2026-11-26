package br.com.sistemaescolar.service;

import br.com.sistemaescolar.entity.Perfil;
import br.com.sistemaescolar.entity.Professor;
import br.com.sistemaescolar.entity.Usuario;
import br.com.sistemaescolar.exception.AcessoNegadoException;
import br.com.sistemaescolar.repository.ProfessorRepository;
import br.com.sistemaescolar.repository.UsuarioRepository;
import br.com.sistemaescolar.security.SecurityUtils;
import br.com.sistemaescolar.security.UsuarioAutenticado;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

/** Acesso às entidades do usuário autenticado na requisição atual. */
@Service
@RequiredArgsConstructor
public class ContextoUsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final ProfessorRepository professorRepository;

    public UsuarioAutenticado principal() {
        return SecurityUtils.usuarioAtual();
    }

    public Usuario usuario() {
        return usuarioRepository.getReferenceById(principal().getId());
    }

    public boolean is(Perfil perfil) {
        return principal().is(perfil);
    }

    /** Professor vinculado ao usuário logado; falha se o usuário não for professor. */
    public Professor professor() {
        UsuarioAutenticado u = principal();
        if (!u.is(Perfil.PROFESSOR)) {
            throw new AcessoNegadoException("Funcionalidade disponível apenas para professores.");
        }
        return professorRepository.findByUsuarioId(u.getId())
                .orElseThrow(() -> new AcessoNegadoException("Cadastro de professor não encontrado para este usuário."));
    }

    /** Setores ativos do professor logado. */
    public List<Long> setoresDoProfessor() {
        return professorRepository.findSetorIds(professor().getId());
    }
}
