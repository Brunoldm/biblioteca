package br.edu.ifsp.biblioteca.notificacao;

import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.SessionAttribute;

@RestController
public class NotificacaoController {
    private final NotificacaoService notificacoes;

    public NotificacaoController(NotificacaoService notificacoes) {
        this.notificacoes = notificacoes;
    }

    @GetMapping("/usuarios/me/notificacoes")
    public List<Notificacao> listar(@SessionAttribute(name = "usuarioId", required = false) Long sessao) {
        return notificacoes.listarMinhas(sessao);
    }
}
