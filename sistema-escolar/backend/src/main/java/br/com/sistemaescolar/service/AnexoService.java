package br.com.sistemaescolar.service;

import br.com.sistemaescolar.entity.Anexo;
import br.com.sistemaescolar.entity.CategoriaAnexo;
import br.com.sistemaescolar.entity.Perfil;
import br.com.sistemaescolar.entity.Professor;
import br.com.sistemaescolar.entity.Usuario;
import br.com.sistemaescolar.exception.AcessoNegadoException;
import br.com.sistemaescolar.exception.NegocioException;
import br.com.sistemaescolar.exception.RecursoNaoEncontradoException;
import br.com.sistemaescolar.repository.AnexoRepository;
import br.com.sistemaescolar.repository.ManualRepository;
import br.com.sistemaescolar.security.UsuarioAutenticado;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * Criação de anexos e controle de acesso aos arquivos.
 * Nenhum arquivo é servido sem passar pela verificação de permissão deste serviço.
 */
@Service
@RequiredArgsConstructor
public class AnexoService {

    public static final int MAXIMO_ARQUIVOS_POR_ENVIO = 5;

    private final AnexoRepository anexoRepository;
    private final ManualRepository manualRepository;
    private final ArmazenamentoService armazenamento;
    private final ContextoUsuarioService contexto;

    public record ArquivoDownload(Resource recurso, String nomeOriginal, String tipoMime, long tamanho) {
    }

    /** Grava os arquivos e cria os anexos vinculados ao registro de origem (via {@code vincular}). */
    public List<Anexo> criar(List<MultipartFile> arquivos, CategoriaAnexo categoria, Usuario enviadoPor,
                             Consumer<Anexo> vincular) {
        List<MultipartFile> validos = filtrar(arquivos);
        if (validos.size() > MAXIMO_ARQUIVOS_POR_ENVIO) {
            throw new NegocioException("Envie no máximo " + MAXIMO_ARQUIVOS_POR_ENVIO + " arquivos por vez.");
        }
        List<Anexo> criados = new ArrayList<>();
        for (MultipartFile f : validos) {
            ArmazenamentoService.ArquivoSalvo salvo = armazenamento.salvar(f, categoria);
            Anexo a = new Anexo();
            a.setCategoria(categoria);
            a.setNomeOriginal(salvo.nomeOriginal());
            a.setNomeArmazenado(salvo.nomeArmazenado());
            a.setCaminhoRelativo(salvo.caminhoRelativo());
            a.setTipoMime(salvo.tipoMime());
            a.setTamanhoBytes(salvo.tamanhoBytes());
            a.setEnviadoPor(enviadoPor);
            vincular.accept(a);
            criados.add(anexoRepository.save(a));
        }
        return criados;
    }

    public static List<MultipartFile> filtrar(List<MultipartFile> arquivos) {
        if (arquivos == null) {
            return List.of();
        }
        return arquivos.stream().filter(Objects::nonNull).filter(f -> !f.isEmpty()).toList();
    }

    public void excluirArquivos(List<Anexo> anexos) {
        anexos.forEach(a -> armazenamento.excluirAposCommit(a.getCaminhoRelativo()));
    }

    @Transactional(readOnly = true)
    public ArquivoDownload obterArquivo(Long anexoId) {
        Anexo a = anexoRepository.findById(anexoId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Arquivo não encontrado."));
        verificarAcesso(a);
        Resource r = armazenamento.carregar(a.getCaminhoRelativo());
        return new ArquivoDownload(r, a.getNomeOriginal(), a.getTipoMime(), a.getTamanhoBytes());
    }

    /** Regras de acesso a arquivos por categoria e perfil. */
    public void verificarAcesso(Anexo a) {
        UsuarioAutenticado u = contexto.principal();
        boolean permitido = switch (a.getCategoria()) {
            case AVISO -> u.is(Perfil.DIRETORA) || u.is(Perfil.PROFESSOR);
            case RELATORIO -> u.is(Perfil.DIRETORA) || ehDono(u, a.getRelatorio().getProfessor());
            // Atestados contêm dados sensíveis de saúde: somente a diretora e o próprio professor.
            case ATESTADO -> u.is(Perfil.DIRETORA) || ehDono(u, a.getAtestado().getProfessor());
            case FOLGA -> u.is(Perfil.DIRETORA) || ehDono(u, a.getSolicitacaoFolga().getProfessor());
            case MANUAL -> u.is(Perfil.ADMIN) || u.is(Perfil.DIRETORA)
                    || (u.is(Perfil.PROFESSOR) && manualVisivelAoProfessor(a.getManual().getId()));
        };
        if (!permitido) {
            throw new AcessoNegadoException("Você não tem permissão para acessar este arquivo.");
        }
    }

    private boolean manualVisivelAoProfessor(Long manualId) {
        List<Long> setores = contexto.setoresDoProfessor();
        return !setores.isEmpty() && manualRepository.visivelParaSetores(manualId, setores);
    }

    private static boolean ehDono(UsuarioAutenticado u, Professor p) {
        return u.is(Perfil.PROFESSOR) && p != null && p.getUsuario().getId().equals(u.getId());
    }
}
