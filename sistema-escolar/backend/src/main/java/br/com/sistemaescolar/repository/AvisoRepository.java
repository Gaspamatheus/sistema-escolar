package br.com.sistemaescolar.repository;

import br.com.sistemaescolar.entity.Aviso;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface AvisoRepository extends JpaRepository<Aviso, Long> {

    @Query("""
            select a from Aviso a join fetch a.autor
            where (:busca is null or lower(a.titulo) like lower(concat('%', :busca, '%'))
                   or lower(a.conteudo) like lower(concat('%', :busca, '%')))
            order by a.publicadoEm desc
            """)
    List<Aviso> buscar(@Param("busca") String busca);

    @Query("select a from Aviso a join fetch a.autor order by a.publicadoEm desc")
    List<Aviso> findRecentes(Pageable pageable);
}
