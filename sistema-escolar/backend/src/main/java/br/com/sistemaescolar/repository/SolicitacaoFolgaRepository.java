package br.com.sistemaescolar.repository;

import br.com.sistemaescolar.entity.SolicitacaoFolga;
import br.com.sistemaescolar.entity.StatusFolga;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface SolicitacaoFolgaRepository extends JpaRepository<SolicitacaoFolga, Long> {

    @Query("""
            select f from SolicitacaoFolga f join fetch f.professor p join fetch p.usuario
            where (:professorId is null or p.id = :professorId)
              and (:status is null or f.status = :status)
              and (:inicio is null or f.dataFolga >= :inicio)
              and (:fim is null or f.dataFolga <= :fim)
            order by f.criadoEm desc
            """)
    List<SolicitacaoFolga> buscar(@Param("professorId") Long professorId,
                                  @Param("status") StatusFolga status,
                                  @Param("inicio") LocalDate inicio,
                                  @Param("fim") LocalDate fim);

    long countByStatus(StatusFolga status);

    long countByProfessorIdAndStatus(Long professorId, StatusFolga status);

    boolean existsByProfessorIdAndDataFolgaAndStatusNot(Long professorId, LocalDate dataFolga, StatusFolga status);

    @Query("select f from SolicitacaoFolga f join fetch f.professor p join fetch p.usuario where f.status = :status order by f.dataFolga asc")
    List<SolicitacaoFolga> findByStatus(@Param("status") StatusFolga status, Pageable pageable);

    @Query("select f from SolicitacaoFolga f join fetch f.professor p join fetch p.usuario order by f.criadoEm desc")
    List<SolicitacaoFolga> findRecentes(Pageable pageable);
}
