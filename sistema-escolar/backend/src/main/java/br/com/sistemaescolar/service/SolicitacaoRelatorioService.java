package br.com.sistemaescolar.service;

import br.com.sistemaescolar.dto.RelatorioDto;
import br.com.sistemaescolar.entity.Perfil;
import br.com.sistemaescolar.entity.Professor;
import br.com.sistemaescolar.entity.Relatorio;
import br.com.sistemaescolar.entity.SolicitacaoRelatorio;
import br.com.sistemaescolar.entity.SolicitacaoRelatorioProfessor;
import br.com.sistemaescolar.entity.StatusEntrega;
import br.com.sistemaescolar.entity.TipoNotificacao;
import br.com.sistemaescolar.exception.AcessoNegadoException;
import br.com.sistemaescolar.exception.NegocioException;
import br.com.sistemaescolar.exception.RecursoNaoEncontradoException;
import br.com.sistemaescolar.repository.ProfessorRepository;
import br.com.sistemaescolar.repository.RelatorioRepository;
import br.com.sistemaescolar.repository.SolicitacaoRelatorioProfessorRepository;
import br.com.sistemaescolar.repository.SolicitacaoRelatorioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Solicitações de relatórios criadas pela diretora e controle automático de prazos.
 * O status de cada destinatário é calculado individualmente a partir do prazo e da existência de entrega.
 */
@Service
@RequiredArgsConstructor
public class SolicitacaoRelatorioService {

    static final DateTimeFormatter FORMATO_DATA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy 'às' HH:mm");

    private final SolicitacaoRelatorioRepository solicitacaoRepository;
    private final SolicitacaoRelatorioProfessorRepository destinatarioRepository;
    private final RelatorioRepository relatorioRepository;
    private final ProfessorRepository professorRepository;
    private final NotificacaoService notificacaoService;
    private final ContextoUsuarioService contexto;

    /** Regra central do controle de prazos. */
    public static StatusEntrega calcularStatus(SolicitacaoRelatorio s, Relatorio entrega, LocalDateTime agora) {
        if (entrega != null) {
            return StatusEntrega.ENTREGUE;
        }
        return s.isPrazoVencido(agora) ? StatusEntrega.ATRASADO : StatusEntrega.PENDENTE;
    }

    @Transactional
    public RelatorioDto.Solicitacao criar(RelatorioDto.SolicitacaoRequest req) {
        LocalDateTime agora = LocalDateTime.now();
        if (!req.prazo().isAfter(agora)) {
            throw new NegocioException("O prazo de entrega deve ser uma data/hora futura.");
        }
        Set<Long> ids = new LinkedHashSet<>(req.professorIds());
        List<Professor> professores = professorRepository.findAllByIdComUsuario(ids);
        if (professores.size() != ids.size()) {
            throw new NegocioException("Um ou mais professores selecionados não existem.");
        }
        if (professores.stream().anyMatch(p -> !p.isAtivo())) {
            throw new NegocioException("Não é possível solicitar relatórios a professores inativos.");
        }

        SolicitacaoRelatorio s = new SolicitacaoRelatorio();
        s.setTitulo(req.titulo().trim());
        s.setDescricao(DtoMapper.vazioParaNulo(req.descricao()));
        s.setPrazo(req.prazo().withNano(0));
        s.setCriadoPor(contexto.usuario());
        for (Professor p : professores) {
            SolicitacaoRelatorioProfessor d = new SolicitacaoRelatorioProfessor();
            d.setSolicitacao(s);
            d.setProfessor(p);
            s.getDestinatarios().add(d);
        }
        solicitacaoRepository.save(s);

        for (Professor p : professores) {
            notificacaoService.notificar(p.getUsuario(), TipoNotificacao.SOLICITACAO_RELATORIO,
                    "Nova solicitação de relatório: " + s.getTitulo(),
                    "A direção solicitou um relatório. Prazo de entrega: " + s.getPrazo().format(FORMATO_DATA_HORA) + ".",
                    "/relatorios/solicitacoes/" + s.getId());
        }
        return detalharDiretora(s, agora);
    }

    @Transactional(readOnly = true)
    public List<RelatorioDto.Solicitacao> listar() {
        LocalDateTime agora = LocalDateTime.now();
        if (contexto.is(Perfil.PROFESSOR)) {
            Professor prof = contexto.professor();
            return solicitacaoRepository.findByDestinatario(prof.getId()).stream()
                    .map(s -> visaoProfessor(s, prof, agora))
                    .toList();
        }
        Map<Long, List<SolicitacaoRelatorioProfessor>> destinatarios = destinatarioRepository.findAllComDetalhes()
                .stream().collect(Collectors.groupingBy(d -> d.getSolicitacao().getId()));
        Map<String, Relatorio> entregas = new HashMap<>();
        for (Relatorio r : relatorioRepository.findVinculadosASolicitacao()) {
            entregas.put(chave(r.getSolicitacao().getId(), r.getProfessor().getId()), r);
        }
        return solicitacaoRepository.findAllOrdenadas().stream()
                .map(s -> resumoDiretora(s, destinatarios.getOrDefault(s.getId(), List.of()), entregas, agora))
                .toList();
    }

    @Transactional(readOnly = true)
    public RelatorioDto.Solicitacao detalhar(Long id) {
        SolicitacaoRelatorio s = buscar(id);
        LocalDateTime agora = LocalDateTime.now();
        if (contexto.is(Perfil.PROFESSOR)) {
            Professor prof = contexto.professor();
            if (destinatarioRepository.findBySolicitacaoIdAndProfessorId(id, prof.getId()).isEmpty()) {
                throw new AcessoNegadoException("Esta solicitação não foi direcionada a você.");
            }
            return visaoProfessor(s, prof, agora);
        }
        return detalharDiretora(s, agora);
    }

    /** Professores que não entregaram dentro do prazo (painel de controle de prazos). */
    @Transactional(readOnly = true)
    public List<RelatorioDto.Atraso> atrasos() {
        LocalDateTime agora = LocalDateTime.now();
        return destinatarioRepository.findAtrasados(agora).stream()
                .map(d -> new RelatorioDto.Atraso(d.getSolicitacao().getId(), d.getSolicitacao().getTitulo(),
                        d.getSolicitacao().getPrazo(), d.getProfessor().getId(), d.getProfessor().getNome(),
                        Math.max(0, ChronoUnit.DAYS.between(d.getSolicitacao().getPrazo(), agora))))
                .toList();
    }

    @Transactional(readOnly = true)
    public long contarPendentes() {
        return destinatarioRepository.contarPendentes(LocalDateTime.now());
    }

    /** Situação de cada solicitação para um professor específico (painel do professor e acompanhamento). */
    @Transactional(readOnly = true)
    public List<RelatorioDto.Solicitacao> solicitacoesDoProfessor(Professor prof) {
        LocalDateTime agora = LocalDateTime.now();
        return solicitacaoRepository.findByDestinatario(prof.getId()).stream()
                .map(s -> visaoProfessor(s, prof, agora))
                .toList();
    }

    private RelatorioDto.Solicitacao visaoProfessor(SolicitacaoRelatorio s, Professor prof, LocalDateTime agora) {
        Relatorio entrega = relatorioRepository.findBySolicitacaoIdAndProfessorId(s.getId(), prof.getId()).orElse(null);
        StatusEntrega status = calcularStatus(s, entrega, agora);
        return new RelatorioDto.Solicitacao(s.getId(), s.getTitulo(), s.getDescricao(), s.getCriadoEm(), s.getPrazo(),
                s.getCriadoPor().getNome(), s.isPrazoVencido(agora), 1,
                status == StatusEntrega.ENTREGUE ? 1 : 0,
                status == StatusEntrega.PENDENTE ? 1 : 0,
                status == StatusEntrega.ATRASADO ? 1 : 0,
                status, entrega != null ? entrega.getId() : null, null);
    }

    private RelatorioDto.Solicitacao resumoDiretora(SolicitacaoRelatorio s, List<SolicitacaoRelatorioProfessor> dests,
                                                    Map<String, Relatorio> entregas, LocalDateTime agora) {
        long entregues = 0, pendentes = 0, atrasados = 0;
        for (SolicitacaoRelatorioProfessor d : dests) {
            switch (calcularStatus(s, entregas.get(chave(s.getId(), d.getProfessor().getId())), agora)) {
                case ENTREGUE -> entregues++;
                case PENDENTE -> pendentes++;
                case ATRASADO -> atrasados++;
            }
        }
        return new RelatorioDto.Solicitacao(s.getId(), s.getTitulo(), s.getDescricao(), s.getCriadoEm(), s.getPrazo(),
                s.getCriadoPor().getNome(), s.isPrazoVencido(agora), dests.size(), entregues, pendentes, atrasados,
                null, null, null);
    }

    private RelatorioDto.Solicitacao detalharDiretora(SolicitacaoRelatorio s, LocalDateTime agora) {
        Map<Long, Relatorio> entregas = relatorioRepository.findBySolicitacaoId(s.getId()).stream()
                .collect(Collectors.toMap(r -> r.getProfessor().getId(), r -> r));
        List<RelatorioDto.Destinatario> linhas = destinatarioRepository.findBySolicitacaoId(s.getId()).stream()
                .map(d -> {
                    Professor p = d.getProfessor();
                    Relatorio r = entregas.get(p.getId());
                    StatusEntrega st = calcularStatus(s, r, agora);
                    return new RelatorioDto.Destinatario(p.getId(), p.getNome(), p.getMatricula(), st,
                            r != null && r.isForaDoPrazo(), r != null ? r.getId() : null,
                            r != null ? r.getEnviadoEm() : null);
                })
                .sorted(Comparator.comparing((RelatorioDto.Destinatario d) -> ordem(d.status()))
                        .thenComparing(RelatorioDto.Destinatario::nome, String.CASE_INSENSITIVE_ORDER))
                .toList();
        long entregues = linhas.stream().filter(l -> l.status() == StatusEntrega.ENTREGUE).count();
        long pendentes = linhas.stream().filter(l -> l.status() == StatusEntrega.PENDENTE).count();
        long atrasados = linhas.stream().filter(l -> l.status() == StatusEntrega.ATRASADO).count();
        return new RelatorioDto.Solicitacao(s.getId(), s.getTitulo(), s.getDescricao(), s.getCriadoEm(), s.getPrazo(),
                s.getCriadoPor().getNome(), s.isPrazoVencido(agora), linhas.size(), entregues, pendentes, atrasados,
                null, null, linhas);
    }

    private static int ordem(StatusEntrega st) {
        return switch (st) {
            case ATRASADO -> 0;
            case PENDENTE -> 1;
            case ENTREGUE -> 2;
        };
    }

    private static String chave(Long solicitacaoId, Long professorId) {
        return solicitacaoId + ":" + professorId;
    }

    SolicitacaoRelatorio buscar(Long id) {
        return solicitacaoRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Solicitação de relatório não encontrada."));
    }
}
