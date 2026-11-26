package br.com.sistemaescolar.service;

import br.com.sistemaescolar.dto.AnexoDto;
import br.com.sistemaescolar.dto.AvisoDto;
import br.com.sistemaescolar.entity.Aviso;
import br.com.sistemaescolar.entity.AvisoVisualizacao;
import br.com.sistemaescolar.entity.CategoriaAnexo;
import br.com.sistemaescolar.entity.Perfil;
import br.com.sistemaescolar.entity.Professor;
import br.com.sistemaescolar.entity.TipoNotificacao;
import br.com.sistemaescolar.entity.Usuario;
import br.com.sistemaescolar.exception.NegocioException;
import br.com.sistemaescolar.exception.RecursoNaoEncontradoException;
import br.com.sistemaescolar.repository.AvisoRepository;
import br.com.sistemaescolar.repository.AvisoVisualizacaoRepository;
import br.com.sistemaescolar.repository.ProfessorRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AvisoService {

    private final AvisoRepository avisoRepository;
    private final AvisoVisualizacaoRepository visualizacaoRepository;
    private final ProfessorRepository professorRepository;
    private final AnexoService anexoService;
    private final NotificacaoService notificacaoService;
    private final ContextoUsuarioService contexto;

    @Transactional(readOnly = true)
    public List<AvisoDto.Resposta> listar(String busca) {
        return montarLista(avisoRepository.buscar(DtoMapper.vazioParaNulo(busca)));
    }

    @Transactional(readOnly = true)
    public List<AvisoDto.Resposta> recentes(int quantidade) {
        return montarLista(avisoRepository.findRecentes(PageRequest.of(0, quantidade)));
    }

    private List<AvisoDto.Resposta> montarLista(List<Aviso> avisos) {
        if (contexto.is(Perfil.PROFESSOR)) {
            Professor prof = contexto.professor();
            Map<Long, LocalDateTime> lidos = visualizacaoRepository.findByProfessorId(prof.getId()).stream()
                    .collect(Collectors.toMap(v -> v.getAviso().getId(), AvisoVisualizacao::getVisualizadoEm));
            return avisos.stream().map(a -> dtoProfessor(a, lidos.get(a.getId()))).toList();
        }
        Map<Long, Long> contagem = contagemVisualizacoes();
        long totalProfessores = professorRepository.countAtivos();
        return avisos.stream()
                .map(a -> dtoDiretora(a, contagem.getOrDefault(a.getId(), 0L), totalProfessores))
                .toList();
    }

    /**
     * Abre um aviso. Quando o usuário é professor, a leitura é registrada aqui (abertura efetiva do aviso),
     * e não na listagem.
     */
    @Transactional
    public AvisoDto.Resposta abrir(Long id) {
        Aviso aviso = buscar(id);
        if (contexto.is(Perfil.PROFESSOR)) {
            Professor prof = contexto.professor();
            AvisoVisualizacao v = visualizacaoRepository.findByAvisoIdAndProfessorId(id, prof.getId())
                    .orElseGet(() -> registrarVisualizacao(aviso, prof));
            return dtoProfessor(aviso, v.getVisualizadoEm());
        }
        return dtoDiretora(aviso, contagemVisualizacoes().getOrDefault(id, 0L), professorRepository.countAtivos());
    }

    private AvisoVisualizacao registrarVisualizacao(Aviso aviso, Professor prof) {
        visualizacaoRepository.registrar(aviso.getId(), prof.getId(), LocalDateTime.now());
        return visualizacaoRepository.findByAvisoIdAndProfessorId(aviso.getId(), prof.getId()).orElseThrow();
    }

    @Transactional
    public AvisoDto.Resposta publicar(String titulo, String conteudo, List<MultipartFile> arquivos) {
        if (titulo == null || titulo.isBlank()) {
            throw new NegocioException("Informe o título do aviso.");
        }
        if (titulo.trim().length() > 200) {
            throw new NegocioException("O título deve ter no máximo 200 caracteres.");
        }
        if (conteudo == null || conteudo.isBlank()) {
            throw new NegocioException("Informe o conteúdo do aviso.");
        }
        if (conteudo.length() > 20000) {
            throw new NegocioException("O conteúdo deve ter no máximo 20.000 caracteres.");
        }
        Usuario autor = contexto.usuario();
        Aviso aviso = new Aviso();
        aviso.setTitulo(titulo.trim());
        aviso.setConteudo(conteudo.trim());
        aviso.setAutor(autor);
        avisoRepository.save(aviso);
        aviso.getAnexos().addAll(anexoService.criar(arquivos, CategoriaAnexo.AVISO, autor, a -> a.setAviso(aviso)));

        List<Usuario> professores = professorRepository.findAtivos().stream().map(Professor::getUsuario).toList();
        notificacaoService.notificarTodos(professores, TipoNotificacao.AVISO_PUBLICADO, "Novo aviso: " + aviso.getTitulo(),
                "A direção publicou um novo aviso. Abra-o para ler o conteúdo completo.", "/avisos/" + aviso.getId());
        return dtoDiretora(aviso, 0L, professores.size());
    }

    /** Lista de professores ativos indicando quem visualizou e quando. */
    @Transactional(readOnly = true)
    public AvisoDto.RelatorioLeitura leitura(Long id) {
        Aviso aviso = buscar(id);
        Map<Long, AvisoVisualizacao> porProfessor = visualizacaoRepository.findByAvisoId(id).stream()
                .collect(Collectors.toMap(v -> v.getProfessor().getId(), Function.identity()));
        List<AvisoDto.Visualizacao> linhas = professorRepository.findAtivos().stream()
                .map(p -> {
                    AvisoVisualizacao v = porProfessor.get(p.getId());
                    return new AvisoDto.Visualizacao(p.getId(), p.getNome(), p.getMatricula(), v != null,
                            v != null ? v.getVisualizadoEm() : null);
                })
                .sorted(Comparator.comparing(AvisoDto.Visualizacao::visualizado).reversed()
                        .thenComparing(AvisoDto.Visualizacao::nome, String.CASE_INSENSITIVE_ORDER))
                .toList();
        long visualizaram = linhas.stream().filter(AvisoDto.Visualizacao::visualizado).count();
        return new AvisoDto.RelatorioLeitura(aviso.getId(), aviso.getTitulo(), aviso.getPublicadoEm(), linhas.size(),
                visualizaram, linhas);
    }

    private Map<Long, Long> contagemVisualizacoes() {
        Map<Long, Long> m = new HashMap<>();
        for (Object[] l : visualizacaoRepository.contarPorAviso()) {
            m.put((Long) l[0], (Long) l[1]);
        }
        return m;
    }

    private Aviso buscar(Long id) {
        return avisoRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Aviso não encontrado."));
    }

    private static AvisoDto.Resposta dtoProfessor(Aviso a, LocalDateTime visualizadoEm) {
        return new AvisoDto.Resposta(a.getId(), a.getTitulo(), a.getConteudo(), a.getPublicadoEm(),
                a.getAutor().getNome(), AnexoDto.de(a.getAnexos()), visualizadoEm != null, visualizadoEm, null, null);
    }

    private static AvisoDto.Resposta dtoDiretora(Aviso a, long visualizacoes, long totalProfessores) {
        return new AvisoDto.Resposta(a.getId(), a.getTitulo(), a.getConteudo(), a.getPublicadoEm(),
                a.getAutor().getNome(), AnexoDto.de(a.getAnexos()), null, null, visualizacoes, totalProfessores);
    }
}
