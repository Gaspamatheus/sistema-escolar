package br.com.sistemaescolar.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "atestados")
@Getter
@Setter
public class Atestado {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "professor_id", nullable = false)
    private Professor professor;

    @Column(name = "data_inicio", nullable = false)
    private LocalDate dataInicio;

    @Column(name = "data_fim", nullable = false)
    private LocalDate dataFim;

    @Column(columnDefinition = "TEXT")
    private String observacao;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatusAtestado status = StatusAtestado.PENDENTE;

    @Column(name = "enviado_em", nullable = false)
    private LocalDateTime enviadoEm;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "decidido_por")
    private Usuario decididoPor;

    @Column(name = "decidido_em")
    private LocalDateTime decididoEm;

    @Column(columnDefinition = "TEXT")
    private String justificativa;

    @OneToMany(mappedBy = "atestado", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id ASC")
    private List<Anexo> anexos = new ArrayList<>();

    @PrePersist
    void prePersist() {
        if (enviadoEm == null) {
            enviadoEm = LocalDateTime.now();
        }
    }
}
