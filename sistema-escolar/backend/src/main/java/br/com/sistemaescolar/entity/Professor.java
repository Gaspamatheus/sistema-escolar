package br.com.sistemaescolar.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "professores")
@Getter
@Setter
public class Professor {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false, unique = true)
    private Usuario usuario;

    @Column(nullable = false, unique = true, length = 30)
    private String matricula;

    @Column(length = 20)
    private String telefone;

    @Column(length = 100)
    private String disciplina;

    @Column(name = "data_admissao")
    private LocalDate dataAdmissao;

    @Column(name = "criado_em", nullable = false)
    private LocalDateTime criadoEm;

    @ManyToMany
    @JoinTable(name = "professor_setor",
            joinColumns = @JoinColumn(name = "professor_id"),
            inverseJoinColumns = @JoinColumn(name = "setor_id"))
    private Set<Setor> setores = new HashSet<>();

    @PrePersist
    void prePersist() {
        if (criadoEm == null) {
            criadoEm = LocalDateTime.now();
        }
    }

    public String getNome() {
        return usuario != null ? usuario.getNome() : null;
    }

    public boolean isAtivo() {
        return usuario != null && usuario.isAtivo();
    }
}
