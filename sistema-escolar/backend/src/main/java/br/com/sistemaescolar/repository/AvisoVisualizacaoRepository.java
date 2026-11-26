package br.com.sistemaescolar.repository;

import br.com.sistemaescolar.entity.AvisoVisualizacao;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface AvisoVisualizacaoRepository extends JpaRepository<AvisoVisualizacao, Long> {

    Optional<AvisoVisualizacao> findByAvisoIdAndProfessorId(Long avisoId, Long professorId);

    @Query("select v from AvisoVisualizacao v join fetch v.professor p join fetch p.usuario where v.aviso.id = :avisoId")
    List<AvisoVisualizacao> findByAvisoId(@Param("avisoId") Long avisoId);

    @Query("select v from AvisoVisualizacao v join fetch v.aviso where v.professor.id = :professorId")
    List<AvisoVisualizacao> findByProfessorId(@Param("professorId") Long professorId);

    /** Contagem de visualizações por aviso, considerando apenas professores ativos. */
    @Query("""
            select v.aviso.id, count(v) from AvisoVisualizacao v
            where v.professor.usuario.ativo = true
            group by v.aviso.id
            """)
    List<Object[]> contarPorAviso();

    long countByProfessorId(Long professorId);

    /** Registra a leitura de forma idempotente (aberturas simultâneas não geram erro nem duplicidade). */
    @org.springframework.data.jpa.repository.Modifying
    @Query(value = """
            insert ignore into avisos_visualizacoes (aviso_id, professor_id, visualizado_em)
            values (:avisoId, :professorId, :agora)
            """, nativeQuery = true)
    int registrar(@Param("avisoId") Long avisoId, @Param("professorId") Long professorId,
                  @Param("agora") java.time.LocalDateTime agora);

    @Query("""
            select v from AvisoVisualizacao v join fetch v.aviso join fetch v.professor p join fetch p.usuario
            order by v.visualizadoEm desc
            """)
    List<AvisoVisualizacao> findRecentes(Pageable pageable);
}
