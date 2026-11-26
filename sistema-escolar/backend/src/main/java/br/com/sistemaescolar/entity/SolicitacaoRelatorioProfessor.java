package br.com.sistemaescolar.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "solicitacao_relatorio_professores",
        uniqueConstraints = @UniqueConstraint(name = "uk_srp", columnNames = {"solicitacao_id", "professor_id"}))
@Getter
@Setter
public class SolicitacaoRelatorioProfessor {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "solicitacao_id", nullable = false)
    private SolicitacaoRelatorio solicitacao;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "professor_id", nullable = false)
    private Professor professor;

    @Column(name = "notificado_atraso", nullable = false)
    private boolean notificadoAtraso = false;
}
