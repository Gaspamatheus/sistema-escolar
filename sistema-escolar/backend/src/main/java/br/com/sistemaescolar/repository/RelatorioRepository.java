package br.com.sistemaescolar.repository;

import br.com.sistemaescolar.entity.Relatorio;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface RelatorioRepository extends JpaRepository<Relatorio, Long> {

    Optional<Relatorio> findBySolicitacaoIdAndProfessorId(Long solicitacaoId, Long professorId);

    boolean existsBySolicitacaoIdAndProfessorId(Long solicitacaoId, Long professorId);

    @Query("select r from Relatorio r join fetch r.professor p join fetch p.usuario where r.solicitacao.id = :solicitacaoId")
    List<Relatorio> findBySolicitacaoId(@Param("solicitacaoId") Long solicitacaoId);

    @Query("select r from Relatorio r where r.solicitacao is not null")
    List<Relatorio> findVinculadosASolicitacao();

    @Query("""
            select r from Relatorio r
            join fetch r.professor p join fetch p.usuario u
            left join fetch r.solicitacao s
            where (:professorId is null or p.id = :professorId)
              and (:solicitacaoId is null or s.id = :solicitacaoId)
              and (:inicio is null or r.enviadoEm >= :inicio)
              and (:fim is null or r.enviadoEm < :fim)
            order by r.enviadoEm desc
            """)
    List<Relatorio> buscar(@Param("professorId") Long professorId,
                           @Param("solicitacaoId") Long solicitacaoId,
                           @Param("inicio") LocalDateTime inicio,
                           @Param("fim") LocalDateTime fim);

    @Query("""
            select r from Relatorio r join fetch r.professor p join fetch p.usuario left join fetch r.solicitacao
            order by r.enviadoEm desc
            """)
    List<Relatorio> findRecentes(Pageable pageable);

    long countByProfessorId(Long professorId);
}
