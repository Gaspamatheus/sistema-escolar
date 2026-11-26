package br.com.sistemaescolar.repository;

import br.com.sistemaescolar.entity.Setor;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface SetorRepository extends JpaRepository<Setor, Long> {

    boolean existsByNomeIgnoreCase(String nome);

    boolean existsByNomeIgnoreCaseAndIdNot(String nome, Long id);

    List<Setor> findAllByOrderByNomeAsc();

    List<Setor> findByAtivoTrueOrderByNomeAsc();

    @Query("select s.id, count(p) from Setor s left join s.professores p group by s.id")
    List<Object[]> contarProfessoresPorSetor();

    @Query("select s.id, count(m) from Setor s left join s.manuais m group by s.id")
    List<Object[]> contarManuaisPorSetor();
}
