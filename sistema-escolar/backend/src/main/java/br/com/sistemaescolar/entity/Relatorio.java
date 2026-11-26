package br.com.sistemaescolar.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "relatorios",
        uniqueConstraints = @UniqueConstraint(name = "uk_relatorio_solicitacao_professor",
                columnNames = {"solicitacao_id", "professor_id"}))
@Getter
@Setter
public class Relatorio {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "solicitacao_id")
    private SolicitacaoRelatorio solicitacao;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "professor_id", nullable = false)
    private Professor professor;

    @Column(nullable = false, length = 200)
    private String titulo;

    @Column(columnDefinition = "TEXT")
    private String observacao;

    @Column(name = "enviado_em", nullable = false)
    private LocalDateTime enviadoEm;

    @OneToMany(mappedBy = "relatorio", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id ASC")
    private List<Anexo> anexos = new ArrayList<>();

    @PrePersist
    void prePersist() {
        if (enviadoEm == null) {
            enviadoEm = LocalDateTime.now();
        }
    }

    public boolean isForaDoPrazo() {
        return solicitacao != null && enviadoEm != null && enviadoEm.isAfter(solicitacao.getPrazo());
    }
}
