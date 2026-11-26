package br.com.sistemaescolar.repository;

import br.com.sistemaescolar.entity.SolicitacaoRelatorio;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface SolicitacaoRelatorioRepository extends JpaRepository<SolicitacaoRelatorio, Long> {

    @Query("select s from SolicitacaoRelatorio s join fetch s.criadoPor order by s.prazo desc")
    List<SolicitacaoRelatorio> findAllOrdenadas();

    @Query("""
            select s from SolicitacaoRelatorio s join fetch s.criadoPor
            where exists (select d from SolicitacaoRelatorioProfessor d
                          where d.solicitacao = s and d.professor.id = :professorId)
            order by s.prazo desc
            """)
    List<SolicitacaoRelatorio> findByDestinatario(@Param("professorId") Long professorId);
}
