package br.com.sistemaescolar.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * Metadados de um arquivo enviado. O conteúdo binário fica no diretório de uploads
 * do servidor (caminhoRelativo); o banco guarda apenas as informações e o caminho.
 * Cada anexo pertence a exatamente um registro de origem.
 */
@Entity
@Table(name = "anexos")
@Getter
@Setter
public class Anexo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private CategoriaAnexo categoria;

    @Column(name = "nome_original", nullable = false, length = 255)
    private String nomeOriginal;

    @Column(name = "nome_armazenado", nullable = false, unique = true, length = 100)
    private String nomeArmazenado;

    @Column(name = "caminho_relativo", nullable = false, length = 255)
    private String caminhoRelativo;

    @Column(name = "tipo_mime", nullable = false, length = 120)
    private String tipoMime;

    @Column(name = "tamanho_bytes", nullable = false)
    private long tamanhoBytes;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "enviado_por", nullable = false)
    private Usuario enviadoPor;

    @Column(name = "enviado_em", nullable = false)
    private LocalDateTime enviadoEm;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "aviso_id")
    private Aviso aviso;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "relatorio_id")
    private Relatorio relatorio;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "atestado_id")
    private Atestado atestado;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "solicitacao_folga_id")
    private SolicitacaoFolga solicitacaoFolga;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "manual_id")
    private Manual manual;

    @PrePersist
    void prePersist() {
        if (enviadoEm == null) {
            enviadoEm = LocalDateTime.now();
        }
    }

    public boolean isPdf() {
        return "application/pdf".equalsIgnoreCase(tipoMime);
    }
}
