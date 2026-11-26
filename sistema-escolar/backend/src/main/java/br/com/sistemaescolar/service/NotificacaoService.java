package br.com.sistemaescolar.service;

import br.com.sistemaescolar.dto.NotificacaoDto;
import br.com.sistemaescolar.dto.PageResponse;
import br.com.sistemaescolar.entity.Notificacao;
import br.com.sistemaescolar.entity.Perfil;
import br.com.sistemaescolar.entity.TipoNotificacao;
import br.com.sistemaescolar.entity.Usuario;
import br.com.sistemaescolar.exception.RecursoNaoEncontradoException;
import br.com.sistemaescolar.repository.NotificacaoRepository;
import br.com.sistemaescolar.repository.UsuarioRepository;
import br.com.sistemaescolar.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Collection;

@Service
@RequiredArgsConstructor
public class NotificacaoService {

    private final NotificacaoRepository notificacaoRepository;
    private final UsuarioRepository usuarioRepository;

    @Transactional
    public void notificar(Usuario usuario, TipoNotificacao tipo, String titulo, String mensagem, String link) {
        Notificacao n = new Notificacao();
        n.setUsuario(usuario);
        n.setTipo(tipo);
        n.setTitulo(limitar(titulo, 200));
        n.setMensagem(limitar(mensagem, 500));
        n.setLink(link);
        notificacaoRepository.save(n);
    }

    @Transactional
    public void notificarTodos(Collection<Usuario> usuarios, TipoNotificacao tipo, String titulo, String mensagem,
                               String link) {
        usuarios.forEach(u -> notificar(u, tipo, titulo, mensagem, link));
    }

    @Transactional
    public void notificarDiretoras(TipoNotificacao tipo, String titulo, String mensagem, String link) {
        notificarTodos(usuarioRepository.findByPerfilAndAtivoTrue(Perfil.DIRETORA), tipo, titulo, mensagem, link);
    }

    @Transactional(readOnly = true)
    public PageResponse<NotificacaoDto> listar(boolean apenasNaoLidas, int pagina, int tamanho) {
        Long uid = SecurityUtils.usuarioAtual().getId();
        var pageable = PageRequest.of(Math.max(pagina, 0), Math.min(Math.max(tamanho, 1), 100));
        var page = apenasNaoLidas
                ? notificacaoRepository.findByUsuarioIdAndLidaFalseOrderByCriadoEmDesc(uid, pageable)
                : notificacaoRepository.findByUsuarioIdOrderByCriadoEmDesc(uid, pageable);
        return PageResponse.de(page, NotificacaoDto::de);
    }

    @Transactional(readOnly = true)
    public long contarNaoLidas() {
        return notificacaoRepository.countByUsuarioIdAndLidaFalse(SecurityUtils.usuarioAtual().getId());
    }

    @Transactional
    public NotificacaoDto marcarComoLida(Long id) {
        Long uid = SecurityUtils.usuarioAtual().getId();
        Notificacao n = notificacaoRepository.findByIdAndUsuarioId(id, uid)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Notificação não encontrada."));
        if (!n.isLida()) {
            n.setLida(true);
            n.setLidaEm(LocalDateTime.now());
        }
        return NotificacaoDto.de(n);
    }

    @Transactional
    public int marcarTodasComoLidas() {
        return notificacaoRepository.marcarTodasComoLidas(SecurityUtils.usuarioAtual().getId(), LocalDateTime.now());
    }

    private static String limitar(String s, int max) {
        if (s == null) {
            return "";
        }
        return s.length() <= max ? s : s.substring(0, max - 1) + "…";
    }
}
