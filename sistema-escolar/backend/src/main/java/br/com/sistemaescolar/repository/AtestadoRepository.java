package br.com.sistemaescolar.repository;

import br.com.sistemaescolar.entity.Atestado;
import br.com.sistemaescolar.entity.StatusAtestado;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface AtestadoRepository extends JpaRepository<Atestado, Long> {

    @Query("""
            select a from Atestado a join fetch a.professor p join fetch p.usuario
            where (:professorId is null or p.id = :professorId)
              and (:status is null or a.status = :status)
              and (:inicio is null or a.enviadoEm >= :inicio)
              and (:fim is null or a.enviadoEm < :fim)
            order by a.enviadoEm desc
            """)
    List<Atestado> buscar(@Param("professorId") Long professorId,
                          @Param("status") StatusAtestado status,
                          @Param("inicio") LocalDateTime inicio,
                          @Param("fim") LocalDateTime fim);

    long countByStatus(StatusAtestado status);

    long countByProfessorIdAndStatus(Long professorId, StatusAtestado status);

    @Query("select a from Atestado a join fetch a.professor p join fetch p.usuario where a.status = :status order by a.enviadoEm asc")
    List<Atestado> findByStatus(@Param("status") StatusAtestado status, Pageable pageable);

    @Query("select a from Atestado a join fetch a.professor p join fetch p.usuario order by a.enviadoEm desc")
    List<Atestado> findRecentes(Pageable pageable);
}
