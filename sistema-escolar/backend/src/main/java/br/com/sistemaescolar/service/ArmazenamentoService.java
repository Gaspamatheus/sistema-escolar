package br.com.sistemaescolar.service;

import br.com.sistemaescolar.config.AppProperties;
import br.com.sistemaescolar.entity.CategoriaAnexo;
import br.com.sistemaescolar.exception.NegocioException;
import br.com.sistemaescolar.exception.RecursoNaoEncontradoException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Armazena os arquivos enviados em um diretório privado do servidor (fora de qualquer pasta pública).
 * Os arquivos só podem ser obtidos pela API, que valida as permissões antes de entregá-los.
 */
@Service
public class ArmazenamentoService {

    private static final Logger log = LoggerFactory.getLogger(ArmazenamentoService.class);

    /** Extensões aceitas e o tipo MIME atribuído pelo servidor (não confiamos no tipo informado pelo navegador). */
    private static final Map<String, String> MIME_POR_EXTENSAO = Map.ofEntries(
            Map.entry("pdf", "application/pdf"),
            Map.entry("doc", "application/msword"),
            Map.entry("docx", "application/vnd.openxmlformats-officedocument.wordprocessingml.document"),
            Map.entry("xls", "application/vnd.ms-excel"),
            Map.entry("xlsx", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"),
            Map.entry("ppt", "application/vnd.ms-powerpoint"),
            Map.entry("pptx", "application/vnd.openxmlformats-officedocument.presentationml.presentation"),
            Map.entry("odt", "application/vnd.oasis.opendocument.text"),
            Map.entry("ods", "application/vnd.oasis.opendocument.spreadsheet"),
            Map.entry("txt", "text/plain"),
            Map.entry("jpg", "image/jpeg"),
            Map.entry("jpeg", "image/jpeg"),
            Map.entry("png", "image/png"));

    private static final Set<String> EXTENSOES_GERAIS = MIME_POR_EXTENSAO.keySet();
    private static final Set<String> EXTENSOES_ATESTADO = Set.of("pdf", "jpg", "jpeg", "png");

    private final Path raiz;
    private final long tamanhoMaximo;

    public record ArquivoSalvo(String nomeOriginal, String nomeArmazenado, String caminhoRelativo,
                               String tipoMime, long tamanhoBytes) {
    }

    public ArmazenamentoService(AppProperties props) {
        this.raiz = Paths.get(props.getUpload().getDiretorio()).toAbsolutePath().normalize();
        this.tamanhoMaximo = props.getUpload().getTamanhoMaximoBytes();
        try {
            Files.createDirectories(raiz);
        } catch (IOException e) {
            throw new UncheckedIOException("Não foi possível criar o diretório de uploads: " + raiz, e);
        }
        log.info("Diretório de armazenamento de arquivos: {}", raiz);
    }

    public Set<String> extensoesPermitidas(CategoriaAnexo categoria) {
        return categoria == CategoriaAnexo.ATESTADO ? EXTENSOES_ATESTADO : EXTENSOES_GERAIS;
    }

    public ArquivoSalvo salvar(MultipartFile arquivo, CategoriaAnexo categoria) {
        if (arquivo == null || arquivo.isEmpty()) {
            throw new NegocioException("O arquivo enviado está vazio.");
        }
        if (arquivo.getSize() > tamanhoMaximo) {
            throw new NegocioException("O arquivo \"" + arquivo.getOriginalFilename()
                    + "\" excede o tamanho máximo de " + (tamanhoMaximo / (1024 * 1024)) + " MB.");
        }
        String nomeOriginal = sanitizarNome(arquivo.getOriginalFilename());
        String extensao = extensao(nomeOriginal);
        Set<String> permitidas = extensoesPermitidas(categoria);
        if (!permitidas.contains(extensao)) {
            throw new NegocioException("Tipo de arquivo não permitido: ." + (extensao.isEmpty() ? "?" : extensao)
                    + ". Extensões aceitas: " + String.join(", ", permitidas.stream().sorted().toList()) + ".");
        }
        validarConteudo(arquivo, extensao, nomeOriginal);

        String nomeArmazenado = UUID.randomUUID().toString().replace("-", "") + "." + extensao;
        LocalDate hoje = LocalDate.now();
        String caminhoRelativo = String.format("%s/%d/%02d/%s",
                categoria.name().toLowerCase(Locale.ROOT), hoje.getYear(), hoje.getMonthValue(), nomeArmazenado);
        Path destino = resolverSeguro(caminhoRelativo);
        try {
            Files.createDirectories(destino.getParent());
            try (InputStream in = arquivo.getInputStream()) {
                Files.copy(in, destino, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            throw new UncheckedIOException("Falha ao gravar o arquivo enviado.", e);
        }
        // Se a transação do banco falhar, o arquivo gravado é removido para não ficar órfão.
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCompletion(int status) {
                    if (status != STATUS_COMMITTED) {
                        excluirAgora(caminhoRelativo);
                    }
                }
            });
        }
        return new ArquivoSalvo(nomeOriginal, nomeArmazenado, caminhoRelativo,
                MIME_POR_EXTENSAO.get(extensao), arquivo.getSize());
    }

    public Resource carregar(String caminhoRelativo) {
        Path arquivo = resolverSeguro(caminhoRelativo);
        if (!Files.isRegularFile(arquivo)) {
            throw new RecursoNaoEncontradoException("Arquivo não encontrado no servidor.");
        }
        return new FileSystemResource(arquivo);
    }

    /** Remove o arquivo do disco somente após a confirmação (commit) da transação atual. */
    public void excluirAposCommit(String caminhoRelativo) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    excluirAgora(caminhoRelativo);
                }
            });
        } else {
            excluirAgora(caminhoRelativo);
        }
    }

    private void excluirAgora(String caminhoRelativo) {
        try {
            Files.deleteIfExists(resolverSeguro(caminhoRelativo));
        } catch (IOException | RuntimeException e) {
            log.warn("Não foi possível remover o arquivo {}: {}", caminhoRelativo, e.getMessage());
        }
    }

    private Path resolverSeguro(String caminhoRelativo) {
        Path p = raiz.resolve(caminhoRelativo).normalize();
        if (!p.startsWith(raiz)) {
            throw new NegocioException("Caminho de arquivo inválido.");
        }
        return p;
    }

    private static String sanitizarNome(String nome) {
        if (nome == null || nome.isBlank()) {
            throw new NegocioException("Nome de arquivo inválido.");
        }
        String n = nome.replace('\\', '/');
        n = n.substring(n.lastIndexOf('/') + 1);
        n = n.replaceAll("[\\p{Cntrl}\"<>|:*?]", "_").trim();
        if (n.isEmpty() || n.equals(".") || n.equals("..")) {
            throw new NegocioException("Nome de arquivo inválido.");
        }
        if (n.length() > 200) {
            String ext = extensao(n);
            n = n.substring(0, 190) + (ext.isEmpty() ? "" : "." + ext);
        }
        return n;
    }

    private static String extensao(String nome) {
        int i = nome.lastIndexOf('.');
        return i < 0 ? "" : nome.substring(i + 1).toLowerCase(Locale.ROOT);
    }

    /** Confere a "assinatura" (primeiros bytes) do arquivo para evitar arquivos com extensão falsificada. */
    private static void validarConteudo(MultipartFile arquivo, String extensao, String nome) {
        byte[] cabecalho = new byte[8];
        int lidos;
        try (InputStream in = arquivo.getInputStream()) {
            lidos = in.readNBytes(cabecalho, 0, cabecalho.length);
        } catch (IOException e) {
            throw new NegocioException("Não foi possível ler o arquivo enviado.");
        }
        byte[] h = Arrays.copyOf(cabecalho, lidos);
        boolean valido = switch (extensao) {
            case "pdf" -> comeca(h, 0x25, 0x50, 0x44, 0x46);                     // %PDF
            case "png" -> comeca(h, 0x89, 0x50, 0x4E, 0x47);                     // .PNG
            case "jpg", "jpeg" -> comeca(h, 0xFF, 0xD8, 0xFF);
            case "docx", "xlsx", "pptx", "odt", "ods" -> comeca(h, 0x50, 0x4B);  // ZIP (PK)
            case "doc", "xls", "ppt" -> comeca(h, 0xD0, 0xCF, 0x11, 0xE0);       // OLE2
            default -> true;
        };
        if (!valido) {
            throw new NegocioException("O conteúdo do arquivo \"" + nome + "\" não corresponde à extensão ." + extensao + ".");
        }
    }

    private static boolean comeca(byte[] dados, int... assinatura) {
        if (dados.length < assinatura.length) {
            return false;
        }
        for (int i = 0; i < assinatura.length; i++) {
            if ((dados[i] & 0xFF) != assinatura[i]) {
                return false;
            }
        }
        return true;
    }
}
