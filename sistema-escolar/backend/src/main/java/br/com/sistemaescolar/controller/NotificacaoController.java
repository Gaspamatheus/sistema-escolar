package br.com.sistemaescolar.controller;

import br.com.sistemaescolar.dto.NotificacaoDto;
import br.com.sistemaescolar.dto.PageResponse;
import br.com.sistemaescolar.service.NotificacaoService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/notificacoes")
@RequiredArgsConstructor
public class NotificacaoController {

    private final NotificacaoService notificacaoService;

    @GetMapping
    public PageResponse<NotificacaoDto> listar(@RequestParam(defaultValue = "false") boolean apenasNaoLidas,
                                               @RequestParam(defaultValue = "0") int pagina,
                                               @RequestParam(defaultValue = "20") int tamanho) {
        return notificacaoService.listar(apenasNaoLidas, pagina, tamanho);
    }

    @GetMapping("/nao-lidas/contagem")
    public Map<String, Long> contagem() {
        return Map.of("total", notificacaoService.contarNaoLidas());
    }

    @PatchMapping("/{id}/lida")
    public NotificacaoDto marcarLida(@PathVariable Long id) {
        return notificacaoService.marcarComoLida(id);
    }

    @PatchMapping("/lidas")
    public Map<String, Integer> marcarTodas() {
        return Map.of("atualizadas", notificacaoService.marcarTodasComoLidas());
    }
}
