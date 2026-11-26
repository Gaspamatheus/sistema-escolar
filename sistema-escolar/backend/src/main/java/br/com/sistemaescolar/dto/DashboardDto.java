package br.com.sistemaescolar.dto;

import java.time.LocalDateTime;
import java.util.List;

public final class DashboardDto {

    private DashboardDto() {
    }

    /** Item genérico da linha do tempo de atividades. */
    public record Atividade(String tipo, String descricao, String professorNome, LocalDateTime dataHora, String link) {
    }

    public record Admin(long professoresAtivos, long professoresInativos, long setores, long manuais,
                        long usuarios, List<SetorDto.Resposta> setoresResumo, List<ManualDto> manuaisRecentes) {
    }

    public record Diretora(long totalAvisos, List<AvisoDto.Resposta> avisosRecentes,
                           long relatoriosRecebidos, long relatoriosPendentes, long relatoriosAtrasados,
                           long atestadosPendentes, long folgasPendentes, long professoresAtivos,
                           List<RelatorioDto.Resposta> relatoriosRecentes,
                           List<RelatorioDto.Atraso> atrasos,
                           List<SolicitacaoDto.Atestado> atestadosAguardando,
                           List<SolicitacaoDto.Folga> folgasAguardando,
                           List<Atividade> atividadesRecentes) {
    }

    public record Professor(long avisosNaoLidos, List<AvisoDto.Resposta> avisosRecentes,
                            long solicitacoesPendentes, long solicitacoesAtrasadas,
                            List<RelatorioDto.Solicitacao> solicitacoesAbertas,
                            long atestadosPendentes, long folgasPendentes, long manuaisDisponiveis,
                            List<Atividade> documentosRecentes,
                            List<NotificacaoDto> notificacoes, long notificacoesNaoLidas) {
    }

    /** Acompanhamento individual de um professor (visão da diretora). */
    public record AtividadesProfessor(ProfessorDto.Resposta professor, long totalAvisos, long avisosLidos,
                                      long entregues, long pendentes, long atrasados,
                                      List<RelatorioDto.Solicitacao> solicitacoes,
                                      List<RelatorioDto.Resposta> relatorios,
                                      List<SolicitacaoDto.Atestado> atestados,
                                      List<SolicitacaoDto.Folga> folgas,
                                      List<Atividade> linhaDoTempo) {
    }
}
