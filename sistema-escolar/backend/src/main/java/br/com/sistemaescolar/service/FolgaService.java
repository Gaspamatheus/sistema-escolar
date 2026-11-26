package br.com.sistemaescolar.service;

import br.com.sistemaescolar.dto.SolicitacaoDto;
import br.com.sistemaescolar.entity.CategoriaAnexo;
import br.com.sistemaescolar.entity.Perfil;
import br.com.sistemaescolar.entity.Professor;
import br.com.sistemaescolar.entity.SolicitacaoFolga;
import br.com.sistemaescolar.entity.StatusFolga;
import br.com.sistemaescolar.entity.TipoNotificacao;
import br.com.sistemaescolar.exception.AcessoNegadoException;
import br.com.sistemaescolar.exception.NegocioException;
import br.com.sistemaescolar.exception.RecursoNaoEncontradoException;
import br.com.sistemaescolar.repository.SolicitacaoFolgaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
@RequiredArgsConstructor
public class FolgaService {

    private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final SolicitacaoFolgaRepository folgaRepository;
    private final AnexoService anexoService;
    private final NotificacaoService notificacaoService;
    private final ContextoUsuarioService contexto;

    @Transactional
    public SolicitacaoDto.Folga solicitar(LocalDate dataFolga, String motivo, MultipartFile arquivo) {
        Professor prof = contexto.professor();
        if (dataFolga == null) {
            throw new NegocioException("Informe a data desejada para a folga.");
        }
        if (dataFolga.isBefore(LocalDate.now())) {
            throw new NegocioException("A data da folga não pode estar no passado.");
        }
        if (motivo == null || motivo.isBlank()) {
            throw new NegocioException("Informe o motivo da solicitação.");
        }
        if (motivo.length() > 2000) {
            throw new NegocioException("O motivo deve ter no máximo 2.000 caracteres.");
        }
        if (folgaRepository.existsByProfessorIdAndDataFolgaAndStatusNot(prof.getId(), dataFolga, StatusFolga.REPROVADA)) {
            throw new NegocioException("Você já possui uma solicitação de folga pendente ou aprovada para esta data.");
        }
        SolicitacaoFolga f = new SolicitacaoFolga();
        f.setProfessor(prof);
        f.setDataFolga(dataFolga);
        f.setMotivo(motivo.trim());
        f.setStatus(StatusFolga.PENDENTE);
        folgaRepository.save(f);
        if (arquivo != null && !arquivo.isEmpty()) {
            f.getAnexos().addAll(anexoService.criar(List.of(arquivo), CategoriaAnexo.FOLGA, prof.getUsuario(),
                    a -> a.setSolicitacaoFolga(f)));
        }
        notificacaoService.notificarDiretoras(TipoNotificacao.FOLGA_RECEBIDA, "Nova solicitação de folga",
                prof.getNome() + " solicitou folga para " + f.getDataFolga().format(DATA) + ".",
                "/folgas?id=" + f.getId());
        return DtoMapper.folga(f);
    }

    @Transactional(readOnly = true)
    public List<SolicitacaoDto.Folga> listar(Long professorId, StatusFolga status, LocalDate inicio, LocalDate fim) {
        Long filtroProfessor = contexto.is(Perfil.PROFESSOR) ? contexto.professor().getId() : professorId;
        return folgaRepository.buscar(filtroProfessor, status, inicio, fim).stream().map(DtoMapper::folga).toList();
    }

    @Transactional(readOnly = true)
    public SolicitacaoDto.Folga detalhar(Long id) {
        SolicitacaoFolga f = buscar(id);
        if (contexto.is(Perfil.PROFESSOR) && !f.getProfessor().getId().equals(contexto.professor().getId())) {
            throw new AcessoNegadoException("Você não tem permissão para acessar esta solicitação.");
        }
        return DtoMapper.folga(f);
    }

    @Transactional
    public SolicitacaoDto.Folga decidir(Long id, SolicitacaoDto.DecisaoRequest req) {
        SolicitacaoFolga f = buscar(id);
        if (f.getStatus() != StatusFolga.PENDENTE) {
            throw new NegocioException("Esta solicitação de folga já foi analisada.");
        }
        String justificativa = DtoMapper.vazioParaNulo(req.justificativa());
        if (!req.aprovado() && justificativa == null) {
            throw new NegocioException("Informe a justificativa da reprovação.");
        }
        f.setStatus(req.aprovado() ? StatusFolga.APROVADA : StatusFolga.REPROVADA);
        f.setJustificativa(justificativa);
        f.setDecididoPor(contexto.usuario());
        f.setDecididoEm(LocalDateTime.now());

        String resultado = req.aprovado() ? "aprovada" : "reprovada";
        notificacaoService.notificar(f.getProfessor().getUsuario(), TipoNotificacao.FOLGA_DECIDIDA,
                "Folga " + resultado,
                "Sua solicitação de folga para " + f.getDataFolga().format(DATA) + " foi " + resultado + "."
                        + (justificativa != null ? " Justificativa: " + justificativa : ""),
                "/folgas?id=" + f.getId());
        return DtoMapper.folga(f);
    }

    private SolicitacaoFolga buscar(Long id) {
        return folgaRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Solicitação de folga não encontrada."));
    }
}
