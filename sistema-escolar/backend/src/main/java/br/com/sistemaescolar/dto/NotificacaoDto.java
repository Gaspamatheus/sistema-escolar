package br.com.sistemaescolar.dto;

import br.com.sistemaescolar.entity.Notificacao;
import br.com.sistemaescolar.entity.TipoNotificacao;

import java.time.LocalDateTime;

public record NotificacaoDto(Long id, TipoNotificacao tipo, String titulo, String mensagem, String link,
                             boolean lida, LocalDateTime criadoEm, LocalDateTime lidaEm) {

    public static NotificacaoDto de(Notificacao n) {
        return new NotificacaoDto(n.getId(), n.getTipo(), n.getTitulo(), n.getMensagem(), n.getLink(), n.isLida(),
                n.getCriadoEm(), n.getLidaEm());
    }
}
