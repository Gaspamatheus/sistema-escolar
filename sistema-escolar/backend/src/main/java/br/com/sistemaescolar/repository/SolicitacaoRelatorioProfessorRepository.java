package br.com.sistemaescolar.repository;

import br.com.sistemaescolar.entity.SolicitacaoRelatorioProfessor;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface SolicitacaoRelatorioProfessorRepository extends JpaRepository<SolicitacaoRelatorioProfessor, Long> {

    Optional<SolicitacaoRelatorioProfessor> findBySolicitacaoIdAndProfessorId(Long solicitacaoId, Long professorId);

    @Query("""
            select d from SolicitacaoRelatorioProfessor d
            join fetch d.professor p join fetch p.usuario
            where d.solicitacao.id = :solicitacaoId
            order by p.usuario.nome
            """)
    List<SolicitacaoRelatorioProfessor> findBySolicitacaoId(@Param("solicitacaoId") Long solicitacaoId);

    @Query("""
            select d from SolicitacaoRelatorioProfessor d
            join fetch d.solicitacao s join fetch d.professor p join fetch p.usuario
            """)
    List<SolicitacaoRelatorioProfessor> findAllComDetalhes();

    @Query("""
            select d from SolicitacaoRelatorioProfessor d join fetch d.solicitacao s
            where d.professor.id = :professorId
            """)
    List<SolicitacaoRelatorioProfessor> findByProfessorId(@Param("professorId") Long professorId);

    /** Destinatários sem entrega cujo prazo ainda não venceu. */
    @Query("""
            select count(d) from SolicitacaoRelatorioProfessor d
            where d.solicitacao.prazo >= :agora
              and not exists (select r from Relatorio r
                              where r.solicitacao = d.solicitacao and r.professor = d.professor)
            """)
    long contarPendentes(@Param("agora") LocalDateTime agora);

    /** Destinatários sem entrega cujo prazo já venceu (atrasados). */
    @Query("""
            select d from SolicitacaoRelatorioProfessor d
            join fetch d.solicitacao s join fetch d.professor p join fetch p.usuario
            where s.prazo < :agora
              and not exists (select r from Relatorio r
                              where r.solicitacao = d.solicitacao and r.professor = d.professor)
            order by s.prazo asc
            """)
    List<SolicitacaoRelatorioProfessor> findAtrasados(@Param("agora") LocalDateTime agora);

    @Query("""
            select d from SolicitacaoRelatorioProfessor d
            join fetch d.solicitacao s join fetch d.professor p join fetch p.usuario
            where s.prazo < :agora and d.notificadoAtraso = false
              and not exists (select r from Relatorio r
                              where r.solicitacao = d.solicitacao and r.professor = d.professor)
            """)
    List<SolicitacaoRelatorioProfessor> findAtrasadosNaoNotificados(@Param("agora") LocalDateTime agora);
}
