package br.com.sistemaescolar.service;

import br.com.sistemaescolar.entity.SolicitacaoRelatorio;
import br.com.sistemaescolar.entity.SolicitacaoRelatorioProfessor;
import br.com.sistemaescolar.entity.TipoNotificacao;
import br.com.sistemaescolar.repository.SolicitacaoRelatorioProfessorRepository;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Controle automático de prazos: periodicamente identifica destinatários que não entregaram o relatório
 * dentro do prazo, notifica cada professor atrasado e envia à diretora um resumo por solicitação.
 * Cada atraso é notificado uma única vez (coluna notificado_atraso).
 */
@Component
@RequiredArgsConstructor
public class ControlePrazosScheduler {

    private static final Logger log = LoggerFactory.getLogger(ControlePrazosScheduler.class);

    private final SolicitacaoRelatorioProfessorRepository destinatarioRepository;
    private final NotificacaoService notificacaoService;

    @Scheduled(initialDelay = 15_000, fixedDelayString = "${app.prazos.intervalo-verificacao-ms:300000}")
    @Transactional
    public void verificarPrazos() {
        List<SolicitacaoRelatorioProfessor> atrasados =
                destinatarioRepository.findAtrasadosNaoNotificados(LocalDateTime.now());
        if (atrasados.isEmpty()) {
            return;
        }
        Map<SolicitacaoRelatorio, List<SolicitacaoRelatorioProfessor>> porSolicitacao = atrasados.stream()
                .collect(Collectors.groupingBy(SolicitacaoRelatorioProfessor::getSolicitacao, LinkedHashMap::new,
                        Collectors.toList()));

        porSolicitacao.forEach((s, lista) -> {
            String prazo = s.getPrazo().format(SolicitacaoRelatorioService.FORMATO_DATA_HORA);
            for (SolicitacaoRelatorioProfessor d : lista) {
                if (d.getProfessor().isAtivo()) {
                    notificacaoService.notificar(d.getProfessor().getUsuario(), TipoNotificacao.RELATORIO_ATRASADO,
                            "Relatório em atraso: " + s.getTitulo(),
                            "O prazo de entrega (" + prazo + ") venceu e seu relatório ainda não foi enviado.",
                            "/relatorios/solicitacoes/" + s.getId());
                }
                d.setNotificadoAtraso(true);
            }
            if (s.getCriadoPor().isAtivo()) {
                String nomes = lista.stream().map(d -> d.getProfessor().getNome()).collect(Collectors.joining(", "));
                notificacaoService.notificar(s.getCriadoPor(), TipoNotificacao.PRAZO_ENCERRADO,
                        "Prazo encerrado: " + s.getTitulo(),
                        lista.size() + " professor(es) não entregaram dentro do prazo: " + nomes + ".",
                        "/relatorios/solicitacoes/" + s.getId());
            }
        });
        log.info("Controle de prazos: {} entrega(s) em atraso notificadas.", atrasados.size());
    }
}
