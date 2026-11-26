package br.com.sistemaescolar.service;

import br.com.sistemaescolar.dto.AnexoDto;
import br.com.sistemaescolar.dto.ManualDto;
import br.com.sistemaescolar.dto.ProfessorDto;
import br.com.sistemaescolar.dto.RelatorioDto;
import br.com.sistemaescolar.dto.SetorDto;
import br.com.sistemaescolar.dto.SolicitacaoDto;
import br.com.sistemaescolar.entity.Atestado;
import br.com.sistemaescolar.entity.Manual;
import br.com.sistemaescolar.entity.Professor;
import br.com.sistemaescolar.entity.Relatorio;
import br.com.sistemaescolar.entity.Setor;
import br.com.sistemaescolar.entity.SolicitacaoFolga;
import br.com.sistemaescolar.entity.SolicitacaoRelatorio;
import br.com.sistemaescolar.entity.Usuario;

import java.util.Collection;
import java.util.Comparator;
import java.util.List;

/** Conversões de entidades para DTOs compartilhadas entre os serviços. */
public final class DtoMapper {

    private DtoMapper() {
    }

    public static List<SetorDto.Resumo> setores(Collection<Setor> setores) {
        return setores.stream()
                .sorted(Comparator.comparing(Setor::getNome, String.CASE_INSENSITIVE_ORDER))
                .map(s -> new SetorDto.Resumo(s.getId(), s.getNome()))
                .toList();
    }

    public static ProfessorDto.Resposta professor(Professor p) {
        Usuario u = p.getUsuario();
        return new ProfessorDto.Resposta(p.getId(), u.getId(), u.getNome(), u.getLogin(), u.getEmail(), u.isAtivo(),
                p.getMatricula(), p.getTelefone(), p.getDisciplina(), p.getDataAdmissao(), setores(p.getSetores()));
    }

    public static RelatorioDto.Resposta relatorio(Relatorio r) {
        SolicitacaoRelatorio s = r.getSolicitacao();
        return new RelatorioDto.Resposta(r.getId(), r.getTitulo(), r.getObservacao(), r.getEnviadoEm(),
                r.getProfessor().getId(), r.getProfessor().getNome(),
                s != null ? s.getId() : null, s != null ? s.getTitulo() : null, s != null ? s.getPrazo() : null,
                r.isForaDoPrazo(), AnexoDto.de(r.getAnexos()));
    }

    public static SolicitacaoDto.Atestado atestado(Atestado a) {
        Professor p = a.getProfessor();
        return new SolicitacaoDto.Atestado(a.getId(), p.getId(), p.getNome(), p.getMatricula(), a.getDataInicio(),
                a.getDataFim(), a.getObservacao(), a.getStatus(), a.getEnviadoEm(),
                a.getDecididoPor() != null ? a.getDecididoPor().getNome() : null, a.getDecididoEm(),
                a.getJustificativa(), AnexoDto.de(a.getAnexos()));
    }

    public static SolicitacaoDto.Folga folga(SolicitacaoFolga f) {
        Professor p = f.getProfessor();
        return new SolicitacaoDto.Folga(f.getId(), p.getId(), p.getNome(), p.getMatricula(), f.getDataFolga(),
                f.getMotivo(), f.getStatus(), f.getCriadoEm(),
                f.getDecididoPor() != null ? f.getDecididoPor().getNome() : null, f.getDecididoEm(),
                f.getJustificativa(), AnexoDto.de(f.getAnexos()));
    }

    public static ManualDto manual(Manual m) {
        AnexoDto arquivo = m.getAnexos().isEmpty() ? null : AnexoDto.de(m.getAnexos().get(m.getAnexos().size() - 1));
        return new ManualDto(m.getId(), m.getTitulo(), m.getDescricao(), m.getCategoria(), m.getCriadoEm(),
                m.getAtualizadoEm(), m.getCriadoPor().getNome(), setores(m.getSetores()), arquivo);
    }

    public static String vazioParaNulo(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
