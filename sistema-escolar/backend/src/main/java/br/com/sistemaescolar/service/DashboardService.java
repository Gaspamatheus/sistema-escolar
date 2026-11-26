package br.com.sistemaescolar.service;

import br.com.sistemaescolar.dto.AvisoDto;
import br.com.sistemaescolar.dto.DashboardDto;
import br.com.sistemaescolar.dto.NotificacaoDto;
import br.com.sistemaescolar.dto.RelatorioDto;
import br.com.sistemaescolar.entity.Atestado;
import br.com.sistemaescolar.entity.AvisoVisualizacao;
import br.com.sistemaescolar.entity.Professor;
import br.com.sistemaescolar.entity.Relatorio;
import br.com.sistemaescolar.entity.SolicitacaoFolga;
import br.com.sistemaescolar.entity.StatusAtestado;
import br.com.sistemaescolar.entity.StatusEntrega;
import br.com.sistemaescolar.entity.StatusFolga;
import br.com.sistemaescolar.exception.RecursoNaoEncontradoException;
import br.com.sistemaescolar.repository.AtestadoRepository;
import br.com.sistemaescolar.repository.AvisoRepository;
import br.com.sistemaescolar.repository.AvisoVisualizacaoRepository;
import br.com.sistemaescolar.repository.ManualRepository;
import br.com.sistemaescolar.repository.ProfessorRepository;
import br.com.sistemaescolar.repository.RelatorioRepository;
import br.com.sistemaescolar.repository.SetorRepository;
import br.com.sistemaescolar.repository.SolicitacaoFolgaRepository;
import br.com.sistemaescolar.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

@Service
@RequiredArgsConstructor
public class DashboardService {

    private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final ProfessorRepository professorRepository;
    private final SetorRepository setorRepository;
    private final ManualRepository manualRepository;
    private final UsuarioRepository usuarioRepository;
    private final AvisoRepository avisoRepository;
    private final AvisoVisualizacaoRepository visualizacaoRepository;
    private final RelatorioRepository relatorioRepository;
    private final AtestadoRepository atestadoRepository;
    private final SolicitacaoFolgaRepository folgaRepository;
    private final SetorService setorService;
    private final AvisoService avisoService;
    private final ManualService manualService;
    private final SolicitacaoRelatorioService solicitacaoService;
    private final NotificacaoService notificacaoService;
    private final ContextoUsuarioService contexto;

    @Transactional(readOnly = true)
    public DashboardDto.Admin admin() {
        long ativos = professorRepository.countAtivos();
        return new DashboardDto.Admin(ativos, professorRepository.count() - ativos, setorRepository.count(),
                manualRepository.count(), usuarioRepository.count(), setorService.listar(false),
                manualRepository.findRecentes(PageRequest.of(0, 5)).stream().map(DtoMapper::manual).toList());
    }

    @Transactional(readOnly = true)
    public DashboardDto.Diretora diretora() {
        var top5 = PageRequest.of(0, 5);
        List<RelatorioDto.Atraso> atrasos = solicitacaoService.atrasos();
        return new DashboardDto.Diretora(
                avisoRepository.count(), avisoService.recentes(5),
                relatorioRepository.count(), solicitacaoService.contarPendentes(), atrasos.size(),
                atestadoRepository.countByStatus(StatusAtestado.PENDENTE),
                folgaRepository.countByStatus(StatusFolga.PENDENTE),
                professorRepository.countAtivos(),
                relatorioRepository.findRecentes(top5).stream().map(DtoMapper::relatorio).toList(),
                atrasos.stream().limit(10).toList(),
                atestadoRepository.findByStatus(StatusAtestado.PENDENTE, top5).stream().map(DtoMapper::atestado).toList(),
                folgaRepository.findByStatus(StatusFolga.PENDENTE, top5).stream().map(DtoMapper::folga).toList(),
                atividadesRecentes());
    }

    private List<DashboardDto.Atividade> atividadesRecentes() {
        var top = PageRequest.of(0, 10);
        List<DashboardDto.Atividade> todas = new ArrayList<>();
        relatorioRepository.findRecentes(top).forEach(r -> todas.add(atividadeRelatorio(r)));
        atestadoRepository.findRecentes(top).forEach(a -> todas.add(atividadeAtestado(a)));
        folgaRepository.findRecentes(top).forEach(f -> todas.add(atividadeFolga(f)));
        visualizacaoRepository.findRecentes(top).forEach(v -> todas.add(atividadeLeitura(v)));
        return ordenar(todas.stream(), 15);
    }

    @Transactional(readOnly = true)
    public DashboardDto.Professor professor() {
        Professor prof = contexto.professor();
        List<AvisoDto.Resposta> avisos = avisoService.listar(null);
        long naoLidos = avisos.stream().filter(a -> !Boolean.TRUE.equals(a.lido())).count();
        List<RelatorioDto.Solicitacao> solicitacoes = solicitacaoService.solicitacoesDoProfessor(prof);
        List<RelatorioDto.Solicitacao> abertas = solicitacoes.stream()
                .filter(s -> s.meuStatus() != StatusEntrega.ENTREGUE)
                .sorted(Comparator.comparing(RelatorioDto.Solicitacao::prazo))
                .toList();
        long atrasadas = abertas.stream().filter(s -> s.meuStatus() == StatusEntrega.ATRASADO).count();

        List<DashboardDto.Atividade> documentos = new ArrayList<>();
        relatorioRepository.buscar(prof.getId(), null, null, null).stream().limit(5)
                .forEach(r -> documentos.add(atividadeRelatorio(r)));
        atestadoRepository.buscar(prof.getId(), null, null, null).stream().limit(5)
                .forEach(a -> documentos.add(atividadeAtestado(a)));
        folgaRepository.buscar(prof.getId(), null, null, null).stream().limit(5)
                .forEach(f -> documentos.add(atividadeFolga(f)));

        List<NotificacaoDto> notificacoes = notificacaoService.listar(false, 0, 5).content();
        return new DashboardDto.Professor(naoLidos, avisos.stream().limit(5).toList(),
                abertas.size() - atrasadas, atrasadas, abertas,
                atestadoRepository.countByProfessorIdAndStatus(prof.getId(), StatusAtestado.PENDENTE),
                folgaRepository.countByProfessorIdAndStatus(prof.getId(), StatusFolga.PENDENTE),
                manualService.listar(null, null, null).size(),
                ordenar(documentos.stream(), 8), notificacoes, notificacaoService.contarNaoLidas());
    }

    /** Acompanhamento das atividades de um professor (visão da diretora). */
    @Transactional(readOnly = true)
    public DashboardDto.AtividadesProfessor atividadesProfessor(Long professorId) {
        Professor prof = professorRepository.findById(professorId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Professor não encontrado."));
        List<RelatorioDto.Solicitacao> solicitacoes = solicitacaoService.solicitacoesDoProfessor(prof);
        List<Relatorio> relatorios = relatorioRepository.buscar(prof.getId(), null, null, null);
        List<Atestado> atestados = atestadoRepository.buscar(prof.getId(), null, null, null);
        List<SolicitacaoFolga> folgas = folgaRepository.buscar(prof.getId(), null, null, null);
        List<AvisoVisualizacao> leituras = visualizacaoRepository.findByProfessorId(prof.getId());

        List<DashboardDto.Atividade> linha = new ArrayList<>();
        relatorios.forEach(r -> linha.add(atividadeRelatorio(r)));
        atestados.forEach(a -> linha.add(atividadeAtestado(a)));
        folgas.forEach(f -> linha.add(atividadeFolga(f)));
        leituras.forEach(v -> linha.add(new DashboardDto.Atividade("LEITURA_AVISO",
                "Leu o aviso \"" + v.getAviso().getTitulo() + "\"", prof.getNome(), v.getVisualizadoEm(),
                "/avisos/" + v.getAviso().getId())));

        return new DashboardDto.AtividadesProfessor(DtoMapper.professor(prof), avisoRepository.count(),
                leituras.size(),
                solicitacoes.stream().filter(s -> s.meuStatus() == StatusEntrega.ENTREGUE).count(),
                solicitacoes.stream().filter(s -> s.meuStatus() == StatusEntrega.PENDENTE).count(),
                solicitacoes.stream().filter(s -> s.meuStatus() == StatusEntrega.ATRASADO).count(),
                solicitacoes,
                relatorios.stream().map(DtoMapper::relatorio).toList(),
                atestados.stream().map(DtoMapper::atestado).toList(),
                folgas.stream().map(DtoMapper::folga).toList(),
                ordenar(linha.stream(), 50));
    }

    private static List<DashboardDto.Atividade> ordenar(Stream<DashboardDto.Atividade> s, int limite) {
        return s.sorted(Comparator.comparing(DashboardDto.Atividade::dataHora).reversed()).limit(limite).toList();
    }

    private static DashboardDto.Atividade atividadeRelatorio(Relatorio r) {
        String desc = "Enviou o relatório \"" + r.getTitulo() + "\"" + (r.isForaDoPrazo() ? " (fora do prazo)" : "");
        String link = r.getSolicitacao() != null ? "/relatorios/solicitacoes/" + r.getSolicitacao().getId()
                : "/relatorios?id=" + r.getId();
        return new DashboardDto.Atividade("RELATORIO", desc, r.getProfessor().getNome(), r.getEnviadoEm(), link);
    }

    private static DashboardDto.Atividade atividadeAtestado(Atestado a) {
        String desc = "Enviou atestado médico (" + a.getDataInicio().format(DATA)
                + (a.getDataFim().equals(a.getDataInicio()) ? "" : " a " + a.getDataFim().format(DATA)) + ") — "
                + rotulo(a.getStatus().name());
        return new DashboardDto.Atividade("ATESTADO", desc, a.getProfessor().getNome(), a.getEnviadoEm(),
                "/atestados?id=" + a.getId());
    }

    private static DashboardDto.Atividade atividadeFolga(SolicitacaoFolga f) {
        String desc = "Solicitou folga para " + f.getDataFolga().format(DATA) + " — " + rotulo(f.getStatus().name());
        return new DashboardDto.Atividade("FOLGA", desc, f.getProfessor().getNome(), f.getCriadoEm(),
                "/folgas?id=" + f.getId());
    }

    private static DashboardDto.Atividade atividadeLeitura(AvisoVisualizacao v) {
        return new DashboardDto.Atividade("LEITURA_AVISO", "Leu o aviso \"" + v.getAviso().getTitulo() + "\"",
                v.getProfessor().getNome(), v.getVisualizadoEm(), "/avisos/" + v.getAviso().getId());
    }

    private static String rotulo(String status) {
        return status.charAt(0) + status.substring(1).toLowerCase();
    }
}
