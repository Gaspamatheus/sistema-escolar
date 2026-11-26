package br.com.sistemaescolar.repository;

import br.com.sistemaescolar.entity.Professor;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ProfessorRepository extends JpaRepository<Professor, Long> {

    @Query("select p from Professor p join fetch p.usuario where p.usuario.id = :usuarioId")
    Optional<Professor> findByUsuarioId(@Param("usuarioId") Long usuarioId);

    boolean existsByMatriculaIgnoreCase(String matricula);

    boolean existsByMatriculaIgnoreCaseAndIdNot(String matricula, Long id);

    @Query("select p from Professor p join fetch p.usuario u order by u.nome")
    List<Professor> findAllComUsuario();

    @Query("select p from Professor p join fetch p.usuario u where u.ativo = true order by u.nome")
    List<Professor> findAtivos();

    @Query("select count(p) from Professor p where p.usuario.ativo = true")
    long countAtivos();

    @Query("select p from Professor p join fetch p.usuario u where p.id in :ids")
    List<Professor> findAllByIdComUsuario(@Param("ids") Collection<Long> ids);

    @Query("select p from Professor p join fetch p.usuario u join p.setores s where s.id = :setorId order by u.nome")
    List<Professor> findBySetorId(@Param("setorId") Long setorId);

    @Query("select s.id from Professor p join p.setores s where p.id = :professorId and s.ativo = true")
    List<Long> findSetorIds(@Param("professorId") Long professorId);
}
