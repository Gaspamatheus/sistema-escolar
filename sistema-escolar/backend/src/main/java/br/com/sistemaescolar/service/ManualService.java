package br.com.sistemaescolar.service;

import br.com.sistemaescolar.dto.ManualDto;
import br.com.sistemaescolar.entity.CategoriaAnexo;
import br.com.sistemaescolar.entity.Manual;
import br.com.sistemaescolar.entity.Perfil;
import br.com.sistemaescolar.entity.Professor;
import br.com.sistemaescolar.entity.Setor;
import br.com.sistemaescolar.entity.TipoNotificacao;
import br.com.sistemaescolar.entity.Usuario;
import br.com.sistemaescolar.exception.AcessoNegadoException;
import br.com.sistemaescolar.exception.NegocioException;
import br.com.sistemaescolar.exception.RecursoNaoEncontradoException;
import br.com.sistemaescolar.repository.ManualRepository;
import br.com.sistemaescolar.repository.ProfessorRepository;
import br.com.sistemaescolar.repository.SetorRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class ManualService {

    private final ManualRepository manualRepository;
    private final SetorRepository setorRepository;
    private final ProfessorRepository professorRepository;
    private final AnexoService anexoService;
    private final NotificacaoService notificacaoService;
    private final ContextoUsuarioService contexto;

    /** Administrador e diretora veem todos; professores apenas os manuais dos seus setores. */
    @Transactional(readOnly = true)
    public List<ManualDto> listar(String categoria, Long setorId, String busca) {
        String cat = DtoMapper.vazioParaNulo(categoria);
        String b = DtoMapper.vazioParaNulo(busca);
        List<Manual> manuais;
        if (contexto.is(Perfil.PROFESSOR)) {
            List<Long> setores = contexto.setoresDoProfessor();
            if (setores.isEmpty()) {
                return List.of();
            }
            manuais = manualRepository.buscarPorSetores(setores, cat, setorId, b);
        } else {
            manuais = manualRepository.buscarTodos(cat, setorId, b);
        }
        return manuais.stream().map(DtoMapper::manual).toList();
    }

    @Transactional(readOnly = true)
    public ManualDto detalhar(Long id) {
        Manual m = buscar(id);
        verificarVisibilidade(m);
        return DtoMapper.manual(m);
    }

    @Transactional(readOnly = true)
    public List<String> categorias() {
        return manualRepository.listarCategorias();
    }

    @Transactional
    public ManualDto criar(String titulo, String descricao, String categoria, List<Long> setorIds,
                           MultipartFile arquivo) {
        validarCampos(titulo, categoria);
        if (arquivo == null || arquivo.isEmpty()) {
            throw new NegocioException("Anexe o arquivo do manual.");
        }
        Usuario admin = contexto.usuario();
        Manual m = new Manual();
        m.setTitulo(titulo.trim());
        m.setDescricao(DtoMapper.vazioParaNulo(descricao));
        m.setCategoria(categoria.trim());
        m.setCriadoPor(admin);
        m.setSetores(carregarSetores(setorIds));
        manualRepository.save(m);
        m.getAnexos().addAll(anexoService.criar(List.of(arquivo), CategoriaAnexo.MANUAL, admin, a -> a.setManual(m)));
        notificarProfessores(m, m.getSetores(), "Novo manual disponível");
        return DtoMapper.manual(m);
    }

    @Transactional
    public ManualDto atualizar(Long id, String titulo, String descricao, String categoria, List<Long> setorIds,
                               MultipartFile arquivo) {
        validarCampos(titulo, categoria);
        Manual m = buscar(id);
        Set<Setor> setoresAnteriores = new HashSet<>(m.getSetores());
        m.setTitulo(titulo.trim());
        m.setDescricao(DtoMapper.vazioParaNulo(descricao));
        m.setCategoria(categoria.trim());
        m.setSetores(carregarSetores(setorIds));
        m.setAtualizadoEm(java.time.LocalDateTime.now());
        boolean arquivoNovo = arquivo != null && !arquivo.isEmpty();
        if (arquivoNovo) {
            anexoService.excluirArquivos(new ArrayList<>(m.getAnexos()));
            m.getAnexos().clear();
            manualRepository.flush();
            m.getAnexos().addAll(anexoService.criar(List.of(arquivo), CategoriaAnexo.MANUAL, contexto.usuario(),
                    a -> a.setManual(m)));
            notificarProfessores(m, m.getSetores(), "Manual atualizado");
        } else {
            Set<Setor> adicionados = new HashSet<>(m.getSetores());
            adicionados.removeAll(setoresAnteriores);
            if (!adicionados.isEmpty()) {
                notificarProfessores(m, adicionados, "Novo manual disponível");
            }
        }
        return DtoMapper.manual(m);
    }

    @Transactional
    public void excluir(Long id) {
        Manual m = buscar(id);
        anexoService.excluirArquivos(new ArrayList<>(m.getAnexos()));
        manualRepository.delete(m);
    }

    private void verificarVisibilidade(Manual m) {
        if (contexto.is(Perfil.PROFESSOR)) {
            List<Long> setores = contexto.setoresDoProfessor();
            if (setores.isEmpty() || !manualRepository.visivelParaSetores(m.getId(), setores)) {
                throw new AcessoNegadoException("Este manual não está disponível para o seu setor.");
            }
        }
    }

    private void notificarProfessores(Manual m, Set<Setor> setores, String titulo) {
        Map<Long, Usuario> destinatarios = new LinkedHashMap<>();
        for (Setor s : setores) {
            if (!s.isAtivo()) {
                continue;
            }
            for (Professor p : professorRepository.findBySetorId(s.getId())) {
                if (p.isAtivo()) {
                    destinatarios.putIfAbsent(p.getUsuario().getId(), p.getUsuario());
                }
            }
        }
        notificacaoService.notificarTodos(destinatarios.values(), TipoNotificacao.MANUAL_DISPONIBILIZADO, titulo,
                "O manual \"" + m.getTitulo() + "\" (" + m.getCategoria() + ") está disponível para consulta.",
                "/manuais?id=" + m.getId());
    }

    private static void validarCampos(String titulo, String categoria) {
        if (titulo == null || titulo.isBlank()) {
            throw new NegocioException("Informe o título do manual.");
        }
        if (titulo.trim().length() > 200) {
            throw new NegocioException("O título deve ter no máximo 200 caracteres.");
        }
        if (categoria == null || categoria.isBlank()) {
            throw new NegocioException("Informe a categoria do manual.");
        }
        if (categoria.trim().length() > 80) {
            throw new NegocioException("A categoria deve ter no máximo 80 caracteres.");
        }
    }

    private Set<Setor> carregarSetores(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            throw new NegocioException("Selecione ao menos um setor que poderá visualizar o manual.");
        }
        Set<Long> unicos = new HashSet<>(ids);
        List<Setor> setores = setorRepository.findAllById(unicos);
        if (setores.size() != unicos.size()) {
            throw new NegocioException("Um ou mais setores informados não existem.");
        }
        return new HashSet<>(setores);
    }

    private Manual buscar(Long id) {
        return manualRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Manual não encontrado."));
    }
}
