package br.com.sistemaescolar.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "avisos_visualizacoes",
        uniqueConstraints = @UniqueConstraint(name = "uk_aviso_professor", columnNames = {"aviso_id", "professor_id"}))
@Getter
@Setter
public class AvisoVisualizacao {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "aviso_id", nullable = false)
    private Aviso aviso;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "professor_id", nullable = false)
    private Professor professor;

    @Column(name = "visualizado_em", nullable = false)
    private LocalDateTime visualizadoEm;
}
