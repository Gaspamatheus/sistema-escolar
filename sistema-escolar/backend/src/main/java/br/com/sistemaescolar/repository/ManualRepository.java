package br.com.sistemaescolar.repository;

import br.com.sistemaescolar.entity.Manual;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface ManualRepository extends JpaRepository<Manual, Long> {

    @Query("""
            select distinct m from Manual m left join m.setores s
            where (:categoria is null or m.categoria = :categoria)
              and (:setorId is null or s.id = :setorId)
              and (:busca is null or lower(m.titulo) like lower(concat('%', :busca, '%'))
                   or lower(m.descricao) like lower(concat('%', :busca, '%')))
            order by m.categoria, m.titulo
            """)
    List<Manual> buscarTodos(@Param("categoria") String categoria,
                             @Param("setorId") Long setorId,
                             @Param("busca") String busca);

    /** Manuais visíveis para um conjunto de setores (os setores do professor). */
    @Query("""
            select distinct m from Manual m join m.setores s
            where s.id in :setoresPermitidos
              and (:categoria is null or m.categoria = :categoria)
              and (:setorId is null or s.id = :setorId)
              and (:busca is null or lower(m.titulo) like lower(concat('%', :busca, '%'))
                   or lower(m.descricao) like lower(concat('%', :busca, '%')))
            order by m.categoria, m.titulo
            """)
    List<Manual> buscarPorSetores(@Param("setoresPermitidos") Collection<Long> setoresPermitidos,
                                  @Param("categoria") String categoria,
                                  @Param("setorId") Long setorId,
                                  @Param("busca") String busca);

    @Query("select count(m) > 0 from Manual m join m.setores s where m.id = :manualId and s.id in :setores")
    boolean visivelParaSetores(@Param("manualId") Long manualId, @Param("setores") Collection<Long> setores);

    @Query("select distinct m.categoria from Manual m order by m.categoria")
    List<String> listarCategorias();

    @Query("select m from Manual m order by coalesce(m.atualizadoEm, m.criadoEm) desc")
    List<Manual> findRecentes(Pageable pageable);
}
