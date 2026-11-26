package br.com.sistemaescolar.service;

import br.com.sistemaescolar.dto.DocumentoDto;
import br.com.sistemaescolar.dto.PageResponse;
import br.com.sistemaescolar.entity.Anexo;
import br.com.sistemaescolar.entity.CategoriaAnexo;
import br.com.sistemaescolar.entity.Manual;
import br.com.sistemaescolar.entity.Perfil;
import br.com.sistemaescolar.entity.Professor;
import br.com.sistemaescolar.entity.Setor;
import br.com.sistemaescolar.exception.NegocioException;
import br.com.sistemaescolar.repository.AnexoRepository;
import br.com.sistemaescolar.repository.ProfessorRepository;
import br.com.sistemaescolar.security.UsuarioAutenticado;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Pesquisa e filtragem de documentos (anexos) por professor, setor, período e categoria,
 * sempre restrita ao que o perfil do usuário logado pode acessar.
 */
@Service
@RequiredArgsConstructor
public class DocumentoService {

    private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final AnexoRepository anexoRepository;
    private final ProfessorRepository professorRepository;
    private final ContextoUsuarioService contexto;

    @Transactional(readOnly = true)
    public PageResponse<DocumentoDto> pesquisar(CategoriaAnexo categoria, Long professorId, Long setorId,
                                                LocalDate inicio, LocalDate fim, String busca,
                                                int pagina, int tamanho) {
        if (inicio != null && fim != null && fim.isBefore(inicio)) {
            throw new NegocioException("A data final do filtro não pode ser anterior à data inicial.");
        }
        Specification<Anexo> spec = Specification.where(permissoes());
        if (categoria != null) {
            spec = spec.and((r, q, cb) -> cb.equal(r.get("categoria"), categoria));
        }
        if (professorId != null) {
            Long usuarioId = professorRepository.findById(professorId).map(p -> p.getUsuario().getId()).orElse(-1L);
            spec = spec.and((r, q, cb) -> cb.equal(r.get("enviadoPor").get("id"), usuarioId));
        }
        if (setorId != null) {
            spec = spec.and(doSetor(setorId));
        }
        if (inicio != null) {
            spec = spec.and((r, q, cb) -> cb.greaterThanOrEqualTo(r.get("enviadoEm"), inicio.atStartOfDay()));
        }
        if (fim != null) {
            spec = spec.and((r, q, cb) -> cb.lessThan(r.get("enviadoEm"), fim.plusDays(1).atStartOfDay()));
        }
        String b = DtoMapper.vazioParaNulo(busca);
        if (b != null) {
            String padrao = "%" + b.toLowerCase(Locale.ROOT) + "%";
            spec = spec.and((r, q, cb) -> cb.like(cb.lower(r.get("nomeOriginal")), padrao));
        }
        var pageable = PageRequest.of(Math.max(pagina, 0), Math.min(Math.max(tamanho, 1), 100),
                Sort.by(Sort.Direction.DESC, "enviadoEm").and(Sort.by(Sort.Direction.DESC, "id")));
        Page<Anexo> page = anexoRepository.findAll(spec, pageable);
        return PageResponse.de(page, this::dto);
    }

    /** Restrições por perfil: o filtro nunca retorna documentos que o usuário não poderia abrir. */
    private Specification<Anexo> permissoes() {
        UsuarioAutenticado u = contexto.principal();
        if (u.is(Perfil.DIRETORA)) {
            return (r, q, cb) -> cb.conjunction();
        }
        if (u.is(Perfil.ADMIN)) {
            return (r, q, cb) -> cb.equal(r.get("categoria"), CategoriaAnexo.MANUAL);
        }
        List<Long> setores = contexto.setoresDoProfessor();
        Long uid = u.getId();
        return (r, q, cb) -> {
            Predicate proprios = cb.and(
                    r.get("categoria").in(Set.of(CategoriaAnexo.RELATORIO, CategoriaAnexo.ATESTADO, CategoriaAnexo.FOLGA)),
                    cb.equal(r.get("enviadoPor").get("id"), uid));
            Predicate avisos = cb.equal(r.get("categoria"), CategoriaAnexo.AVISO);
            if (setores.isEmpty()) {
                return cb.or(proprios, avisos);
            }
            Predicate manuais = cb.and(cb.equal(r.get("categoria"), CategoriaAnexo.MANUAL),
                    cb.exists(manualNosSetores(r, q, cb, setores)));
            return cb.or(proprios, avisos, manuais);
        };
    }

    private static Specification<Anexo> doSetor(Long setorId) {
        return (r, q, cb) -> {
            Subquery<Long> professorNoSetor = q.subquery(Long.class);
            Root<Professor> p = professorNoSetor.from(Professor.class);
            Join<Professor, Setor> ps = p.join("setores");
            professorNoSetor.select(p.get("id"))
                    .where(cb.equal(p.get("usuario"), r.get("enviadoPor")), cb.equal(ps.get("id"), setorId));
            return cb.or(cb.exists(professorNoSetor), cb.exists(manualNosSetores(r, q, cb, List.of(setorId))));
        };
    }

    private static Subquery<Long> manualNosSetores(Root<Anexo> r, CriteriaQuery<?> q, CriteriaBuilder cb,
                                                   Collection<Long> setores) {
        Subquery<Long> sq = q.subquery(Long.class);
        Root<Manual> m = sq.from(Manual.class);
        Join<Manual, Setor> ms = m.join("setores");
        sq.select(m.get("id")).where(cb.equal(m, r.get("manual")), ms.get("id").in(setores));
        return sq;
    }

    private DocumentoDto dto(Anexo a) {
        Long refId = null;
        String refTitulo = null;
        Professor prof = null;
        List<String> setores = List.of();
        switch (a.getCategoria()) {
            case AVISO -> {
                refId = a.getAviso().getId();
                refTitulo = a.getAviso().getTitulo();
            }
            case RELATORIO -> {
                refId = a.getRelatorio().getId();
                refTitulo = a.getRelatorio().getTitulo();
                prof = a.getRelatorio().getProfessor();
            }
            case ATESTADO -> {
                refId = a.getAtestado().getId();
                refTitulo = "Atestado médico — " + a.getAtestado().getDataInicio().format(DATA)
                        + (a.getAtestado().getDataFim().equals(a.getAtestado().getDataInicio()) ? ""
                        : " a " + a.getAtestado().getDataFim().format(DATA));
                prof = a.getAtestado().getProfessor();
            }
            case FOLGA -> {
                refId = a.getSolicitacaoFolga().getId();
                refTitulo = "Solicitação de folga — " + a.getSolicitacaoFolga().getDataFolga().format(DATA);
                prof = a.getSolicitacaoFolga().getProfessor();
            }
            case MANUAL -> {
                refId = a.getManual().getId();
                refTitulo = a.getManual().getTitulo() + " (" + a.getManual().getCategoria() + ")";
                setores = nomes(a.getManual().getSetores());
            }
        }
        if (prof != null) {
            setores = nomes(prof.getSetores());
        }
        return new DocumentoDto(a.getId(), a.getNomeOriginal(), a.getTipoMime(), a.getTamanhoBytes(), a.isPdf(),
                a.getCategoria(), a.getEnviadoEm(), a.getEnviadoPor().getNome(),
                prof != null ? prof.getId() : null, prof != null ? prof.getNome() : null, setores, refId, refTitulo);
    }

    private static List<String> nomes(Collection<Setor> setores) {
        return setores.stream().map(Setor::getNome).sorted(Comparator.comparing(String::toLowerCase)).toList();
    }
}
