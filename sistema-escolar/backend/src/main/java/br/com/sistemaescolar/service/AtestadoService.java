package br.com.sistemaescolar.service;

import br.com.sistemaescolar.dto.SolicitacaoDto;
import br.com.sistemaescolar.entity.Atestado;
import br.com.sistemaescolar.entity.CategoriaAnexo;
import br.com.sistemaescolar.entity.Perfil;
import br.com.sistemaescolar.entity.Professor;
import br.com.sistemaescolar.entity.StatusAtestado;
import br.com.sistemaescolar.entity.TipoNotificacao;
import br.com.sistemaescolar.exception.AcessoNegadoException;
import br.com.sistemaescolar.exception.NegocioException;
import br.com.sistemaescolar.exception.RecursoNaoEncontradoException;
import br.com.sistemaescolar.repository.AtestadoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Atestados médicos: dados sensíveis. Somente a diretora e o próprio professor têm acesso.
 */
@Service
@RequiredArgsConstructor
public class AtestadoService {

    private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final AtestadoRepository atestadoRepository;
    private final AnexoService anexoService;
    private final NotificacaoService notificacaoService;
    private final ContextoUsuarioService contexto;

    @Transactional
    public SolicitacaoDto.Atestado enviar(LocalDate dataInicio, LocalDate dataFim, String observacao,
                                          MultipartFile arquivo) {
        Professor prof = contexto.professor();
        if (dataInicio == null || dataFim == null) {
            throw new NegocioException("Informe o período de afastamento (data inicial e final).");
        }
        if (dataFim.isBefore(dataInicio)) {
            throw new NegocioException("A data final não pode ser anterior à data inicial.");
        }
        if (arquivo == null || arquivo.isEmpty()) {
            throw new NegocioException("Anexe o documento do atestado médico (PDF, JPG ou PNG).");
        }
        if (observacao != null && observacao.length() > 2000) {
            throw new NegocioException("A observação deve ter no máximo 2.000 caracteres.");
        }
        Atestado a = new Atestado();
        a.setProfessor(prof);
        a.setDataInicio(dataInicio);
        a.setDataFim(dataFim);
        a.setObservacao(DtoMapper.vazioParaNulo(observacao));
        a.setStatus(StatusAtestado.PENDENTE);
        atestadoRepository.save(a);
        a.getAnexos().addAll(anexoService.criar(List.of(arquivo), CategoriaAnexo.ATESTADO, prof.getUsuario(),
                an -> an.setAtestado(a)));

        notificacaoService.notificarDiretoras(TipoNotificacao.ATESTADO_RECEBIDO, "Novo atestado médico",
                prof.getNome() + " enviou um atestado (" + periodo(a) + ") para análise.", "/atestados?id=" + a.getId());
        return DtoMapper.atestado(a);
    }

    @Transactional(readOnly = true)
    public List<SolicitacaoDto.Atestado> listar(Long professorId, StatusAtestado status, LocalDate inicio,
                                                LocalDate fim) {
        Long filtroProfessor = contexto.is(Perfil.PROFESSOR) ? contexto.professor().getId() : professorId;
        return atestadoRepository.buscar(filtroProfessor, status,
                        inicio != null ? inicio.atStartOfDay() : null,
                        fim != null ? fim.plusDays(1).atStartOfDay() : null)
                .stream().map(DtoMapper::atestado).toList();
    }

    @Transactional(readOnly = true)
    public SolicitacaoDto.Atestado detalhar(Long id) {
        Atestado a = buscar(id);
        verificarAcesso(a);
        return DtoMapper.atestado(a);
    }

    @Transactional
    public SolicitacaoDto.Atestado decidir(Long id, SolicitacaoDto.DecisaoRequest req) {
        Atestado a = buscar(id);
        if (a.getStatus() != StatusAtestado.PENDENTE) {
            throw new NegocioException("Este atestado já foi analisado.");
        }
        String justificativa = DtoMapper.vazioParaNulo(req.justificativa());
        if (!req.aprovado() && justificativa == null) {
            throw new NegocioException("Informe a justificativa da reprovação.");
        }
        a.setStatus(req.aprovado() ? StatusAtestado.APROVADO : StatusAtestado.REPROVADO);
        a.setJustificativa(justificativa);
        a.setDecididoPor(contexto.usuario());
        a.setDecididoEm(LocalDateTime.now());

        String resultado = req.aprovado() ? "aprovado" : "reprovado";
        notificacaoService.notificar(a.getProfessor().getUsuario(), TipoNotificacao.ATESTADO_DECIDIDO,
                "Atestado " + resultado,
                "Seu atestado (" + periodo(a) + ") foi " + resultado + "."
                        + (justificativa != null ? " Justificativa: " + justificativa : ""),
                "/atestados?id=" + a.getId());
        return DtoMapper.atestado(a);
    }

    private void verificarAcesso(Atestado a) {
        if (contexto.is(Perfil.DIRETORA)) {
            return;
        }
        if (contexto.is(Perfil.PROFESSOR) && a.getProfessor().getId().equals(contexto.professor().getId())) {
            return;
        }
        throw new AcessoNegadoException("Você não tem permissão para acessar este atestado.");
    }

    private Atestado buscar(Long id) {
        return atestadoRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Atestado não encontrado."));
    }

    private static String periodo(Atestado a) {
        return a.getDataInicio().equals(a.getDataFim()) ? a.getDataInicio().format(DATA)
                : a.getDataInicio().format(DATA) + " a " + a.getDataFim().format(DATA);
    }
}
