package br.com.sistemaescolar.service;

import br.com.sistemaescolar.dto.ProfessorDto;
import br.com.sistemaescolar.entity.Perfil;
import br.com.sistemaescolar.entity.Professor;
import br.com.sistemaescolar.entity.Setor;
import br.com.sistemaescolar.entity.Usuario;
import br.com.sistemaescolar.exception.NegocioException;
import br.com.sistemaescolar.exception.RecursoNaoEncontradoException;
import br.com.sistemaescolar.repository.ProfessorRepository;
import br.com.sistemaescolar.repository.SetorRepository;
import br.com.sistemaescolar.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class ProfessorService {

    private final ProfessorRepository professorRepository;
    private final UsuarioRepository usuarioRepository;
    private final SetorRepository setorRepository;
    private final UsuarioService usuarioService;
    private final PasswordEncoder passwordEncoder;

    @Transactional(readOnly = true)
    public List<ProfessorDto.Resposta> listar(String busca, Long setorId, Boolean ativo) {
        List<Professor> lista = setorId != null ? professorRepository.findBySetorId(setorId)
                : professorRepository.findAllComUsuario();
        String b = busca == null ? null : busca.trim().toLowerCase(Locale.ROOT);
        return lista.stream()
                .filter(p -> ativo == null || p.isAtivo() == ativo)
                .filter(p -> b == null || b.isEmpty()
                        || p.getNome().toLowerCase(Locale.ROOT).contains(b)
                        || p.getMatricula().toLowerCase(Locale.ROOT).contains(b)
                        || (p.getDisciplina() != null && p.getDisciplina().toLowerCase(Locale.ROOT).contains(b)))
                .map(DtoMapper::professor)
                .toList();
    }

    @Transactional(readOnly = true)
    public ProfessorDto.Resposta detalhar(Long id) {
        return DtoMapper.professor(buscar(id));
    }

    @Transactional
    public ProfessorDto.Resposta criar(ProfessorDto.SalvarRequest req) {
        if (req.senha() == null || req.senha().length() < 8) {
            throw new NegocioException("Informe uma senha inicial com pelo menos 8 caracteres.");
        }
        usuarioService.validarUnicidade(req.login(), req.email(), null);
        validarMatricula(req.matricula(), null);

        Usuario u = new Usuario();
        u.setNome(req.nome().trim());
        u.setLogin(req.login().trim().toLowerCase());
        u.setEmail(DtoMapper.vazioParaNulo(req.email()));
        u.setSenhaHash(passwordEncoder.encode(req.senha()));
        u.setPerfil(Perfil.PROFESSOR);
        u.setAtivo(req.ativo() == null || req.ativo());
        usuarioRepository.save(u);

        Professor p = new Professor();
        p.setUsuario(u);
        preencher(p, req);
        p.setSetores(carregarSetores(req.setorIds()));
        return DtoMapper.professor(professorRepository.save(p));
    }

    @Transactional
    public ProfessorDto.Resposta atualizar(Long id, ProfessorDto.SalvarRequest req) {
        Professor p = buscar(id);
        Usuario u = p.getUsuario();
        usuarioService.validarUnicidade(req.login(), req.email(), u.getId());
        validarMatricula(req.matricula(), id);

        u.setNome(req.nome().trim());
        u.setLogin(req.login().trim().toLowerCase());
        u.setEmail(DtoMapper.vazioParaNulo(req.email()));
        if (req.ativo() != null) {
            u.setAtivo(req.ativo());
        }
        if (req.senha() != null && !req.senha().isBlank()) {
            if (req.senha().length() < 8) {
                throw new NegocioException("A nova senha deve ter pelo menos 8 caracteres.");
            }
            u.setSenhaHash(passwordEncoder.encode(req.senha()));
        }
        preencher(p, req);
        if (req.setorIds() != null) {
            p.setSetores(carregarSetores(req.setorIds()));
        }
        return DtoMapper.professor(p);
    }

    @Transactional
    public ProfessorDto.Resposta definirSetores(Long id, List<Long> setorIds) {
        Professor p = buscar(id);
        p.setSetores(carregarSetores(setorIds));
        return DtoMapper.professor(p);
    }

    Professor buscar(Long id) {
        return professorRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Professor não encontrado."));
    }

    private void preencher(Professor p, ProfessorDto.SalvarRequest req) {
        p.setMatricula(req.matricula().trim());
        p.setTelefone(DtoMapper.vazioParaNulo(req.telefone()));
        p.setDisciplina(DtoMapper.vazioParaNulo(req.disciplina()));
        p.setDataAdmissao(req.dataAdmissao());
    }

    private void validarMatricula(String matricula, Long idAtual) {
        String m = matricula.trim();
        boolean emUso = idAtual == null ? professorRepository.existsByMatriculaIgnoreCase(m)
                : professorRepository.existsByMatriculaIgnoreCaseAndIdNot(m, idAtual);
        if (emUso) {
            throw new NegocioException("A matrícula \"" + m + "\" já está cadastrada.");
        }
    }

    private Set<Setor> carregarSetores(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return new HashSet<>();
        }
        Set<Long> unicos = new HashSet<>(ids);
        List<Setor> setores = setorRepository.findAllById(unicos);
        if (setores.size() != unicos.size()) {
            throw new NegocioException("Um ou mais setores informados não existem.");
        }
        return new HashSet<>(setores);
    }
}
