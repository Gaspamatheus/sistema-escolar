package br.com.sistemaescolar.service;

import br.com.sistemaescolar.dto.ProfessorDto;
import br.com.sistemaescolar.dto.SetorDto;
import br.com.sistemaescolar.entity.Professor;
import br.com.sistemaescolar.entity.Setor;
import br.com.sistemaescolar.exception.NegocioException;
import br.com.sistemaescolar.exception.RecursoNaoEncontradoException;
import br.com.sistemaescolar.repository.ProfessorRepository;
import br.com.sistemaescolar.repository.SetorRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class SetorService {

    private final SetorRepository setorRepository;
    private final ProfessorRepository professorRepository;

    @Transactional(readOnly = true)
    public List<SetorDto.Resposta> listar(boolean apenasAtivos) {
        Map<Long, Long> professores = contagem(setorRepository.contarProfessoresPorSetor());
        Map<Long, Long> manuais = contagem(setorRepository.contarManuaisPorSetor());
        List<Setor> setores = apenasAtivos ? setorRepository.findByAtivoTrueOrderByNomeAsc()
                : setorRepository.findAllByOrderByNomeAsc();
        return setores.stream().map(s -> dto(s, professores, manuais)).toList();
    }

    @Transactional
    public SetorDto.Resposta criar(SetorDto.SalvarRequest req) {
        String nome = req.nome().trim();
        if (setorRepository.existsByNomeIgnoreCase(nome)) {
            throw new NegocioException("Já existe um setor com o nome \"" + nome + "\".");
        }
        Setor s = new Setor();
        s.setNome(nome);
        s.setDescricao(DtoMapper.vazioParaNulo(req.descricao()));
        s.setAtivo(req.ativo() == null || req.ativo());
        return dto(setorRepository.save(s), Map.of(), Map.of());
    }

    @Transactional
    public SetorDto.Resposta atualizar(Long id, SetorDto.SalvarRequest req) {
        Setor s = buscar(id);
        String nome = req.nome().trim();
        if (setorRepository.existsByNomeIgnoreCaseAndIdNot(nome, id)) {
            throw new NegocioException("Já existe um setor com o nome \"" + nome + "\".");
        }
        s.setNome(nome);
        s.setDescricao(DtoMapper.vazioParaNulo(req.descricao()));
        if (req.ativo() != null) {
            s.setAtivo(req.ativo());
        }
        return dto(s, contagem(setorRepository.contarProfessoresPorSetor()),
                contagem(setorRepository.contarManuaisPorSetor()));
    }

    @Transactional
    public void excluir(Long id) {
        Setor s = buscar(id);
        if (!s.getProfessores().isEmpty() || !s.getManuais().isEmpty()) {
            throw new NegocioException("O setor possui professores ou manuais vinculados. "
                    + "Remova os vínculos ou desative o setor.");
        }
        setorRepository.delete(s);
    }

    @Transactional(readOnly = true)
    public List<ProfessorDto.Resposta> professoresDoSetor(Long id) {
        buscar(id);
        return professorRepository.findBySetorId(id).stream().map(DtoMapper::professor).toList();
    }

    /** Define exatamente quais professores pertencem ao setor (adiciona e remove vínculos). */
    @Transactional
    public List<ProfessorDto.Resposta> vincularProfessores(Long id, List<Long> professorIds) {
        Setor setor = buscar(id);
        Set<Long> desejados = new HashSet<>(professorIds);
        List<Professor> novos = professorRepository.findAllById(desejados);
        if (novos.size() != desejados.size()) {
            throw new NegocioException("Um ou mais professores informados não existem.");
        }
        for (Professor atual : professorRepository.findBySetorId(id)) {
            if (!desejados.contains(atual.getId())) {
                atual.getSetores().removeIf(s -> s.getId().equals(id));
            }
        }
        for (Professor p : novos) {
            if (p.getSetores().stream().noneMatch(s -> s.getId().equals(id))) {
                p.getSetores().add(setor);
            }
        }
        professorRepository.flush();
        return professorRepository.findBySetorId(id).stream().map(DtoMapper::professor).toList();
    }

    private Setor buscar(Long id) {
        return setorRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Setor não encontrado."));
    }

    private static Map<Long, Long> contagem(List<Object[]> linhas) {
        Map<Long, Long> m = new HashMap<>();
        for (Object[] l : linhas) {
            m.put((Long) l[0], (Long) l[1]);
        }
        return m;
    }

    private static SetorDto.Resposta dto(Setor s, Map<Long, Long> professores, Map<Long, Long> manuais) {
        return new SetorDto.Resposta(s.getId(), s.getNome(), s.getDescricao(), s.isAtivo(), s.getCriadoEm(),
                professores.getOrDefault(s.getId(), 0L), manuais.getOrDefault(s.getId(), 0L));
    }
}
