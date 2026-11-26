package br.com.sistemaescolar.service;

import br.com.sistemaescolar.dto.RelatorioDto;
import br.com.sistemaescolar.entity.CategoriaAnexo;
import br.com.sistemaescolar.entity.Perfil;
import br.com.sistemaescolar.entity.Professor;
import br.com.sistemaescolar.entity.Relatorio;
import br.com.sistemaescolar.entity.SolicitacaoRelatorio;
import br.com.sistemaescolar.entity.TipoNotificacao;
import br.com.sistemaescolar.exception.AcessoNegadoException;
import br.com.sistemaescolar.exception.NegocioException;
import br.com.sistemaescolar.exception.RecursoNaoEncontradoException;
import br.com.sistemaescolar.repository.RelatorioRepository;
import br.com.sistemaescolar.repository.SolicitacaoRelatorioProfessorRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class RelatorioService {

    private final RelatorioRepository relatorioRepository;
    private final SolicitacaoRelatorioProfessorRepository destinatarioRepository;
    private final SolicitacaoRelatorioService solicitacaoService;
    private final AnexoService anexoService;
    private final NotificacaoService notificacaoService;
    private final ContextoUsuarioService contexto;

    /**
     * Envio de relatório pelo professor. Quando vinculado a uma solicitação, o professor precisa ser destinatário
     * e só pode entregar uma vez. Entregas após o prazo são aceitas e marcadas como fora do prazo.
     */
    @Transactional
    public RelatorioDto.Resposta enviar(Long solicitacaoId, String titulo, String observacao,
                                        List<MultipartFile> arquivos) {
        Professor prof = contexto.professor();
        if (AnexoService.filtrar(arquivos).isEmpty()) {
            throw new NegocioException("Anexe ao menos um arquivo ao relatório.");
        }
        SolicitacaoRelatorio solicitacao = null;
        if (solicitacaoId != null) {
            solicitacao = solicitacaoService.buscar(solicitacaoId);
            if (destinatarioRepository.findBySolicitacaoIdAndProfessorId(solicitacaoId, prof.getId()).isEmpty()) {
                throw new AcessoNegadoException("Esta solicitação não foi direcionada a você.");
            }
            if (relatorioRepository.existsBySolicitacaoIdAndProfessorId(solicitacaoId, prof.getId())) {
                throw new NegocioException("Você já enviou o relatório desta solicitação.");
            }
        }
        String t = DtoMapper.vazioParaNulo(titulo);
        if (t == null) {
            if (solicitacao == null) {
                throw new NegocioException("Informe o título do relatório.");
            }
            t = solicitacao.getTitulo();
        }
        if (t.length() > 200) {
            throw new NegocioException("O título deve ter no máximo 200 caracteres.");
        }
        if (observacao != null && observacao.length() > 5000) {
            throw new NegocioException("A observação deve ter no máximo 5.000 caracteres.");
        }

        Relatorio r = new Relatorio();
        r.setSolicitacao(solicitacao);
        r.setProfessor(prof);
        r.setTitulo(t);
        r.setObservacao(DtoMapper.vazioParaNulo(observacao));
        r.setEnviadoEm(LocalDateTime.now());
        relatorioRepository.saveAndFlush(r);
        r.getAnexos().addAll(anexoService.criar(arquivos, CategoriaAnexo.RELATORIO, prof.getUsuario(),
                a -> a.setRelatorio(r)));

        String msg = prof.getNome() + " enviou o relatório \"" + r.getTitulo() + "\""
                + (r.isForaDoPrazo() ? " (fora do prazo)." : ".");
        if (solicitacao != null && solicitacao.getCriadoPor().isAtivo()) {
            notificacaoService.notificar(solicitacao.getCriadoPor(), TipoNotificacao.RELATORIO_RECEBIDO,
                    "Relatório recebido", msg, "/relatorios/solicitacoes/" + solicitacao.getId());
        } else {
            notificacaoService.notificarDiretoras(TipoNotificacao.RELATORIO_RECEBIDO, "Relatório recebido", msg,
                    "/relatorios?id=" + r.getId());
        }
        return DtoMapper.relatorio(r);
    }

    /** Diretora consulta todos (com filtros); professor consulta apenas os próprios. */
    @Transactional(readOnly = true)
    public List<RelatorioDto.Resposta> listar(Long professorId, Long solicitacaoId, LocalDate inicio, LocalDate fim) {
        Long filtroProfessor = contexto.is(Perfil.PROFESSOR) ? contexto.professor().getId() : professorId;
        return relatorioRepository.buscar(filtroProfessor, solicitacaoId,
                        inicio != null ? inicio.atStartOfDay() : null,
                        fim != null ? fim.plusDays(1).atStartOfDay() : null)
                .stream().map(DtoMapper::relatorio).toList();
    }

    @Transactional(readOnly = true)
    public RelatorioDto.Resposta detalhar(Long id) {
        Relatorio r = relatorioRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Relatório não encontrado."));
        if (contexto.is(Perfil.PROFESSOR) && !r.getProfessor().getId().equals(contexto.professor().getId())) {
            throw new AcessoNegadoException("Você não tem permissão para acessar este relatório.");
        }
        return DtoMapper.relatorio(r);
    }
}
