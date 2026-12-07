package br.edu.ifsp.biblioteca.notificacao;

import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Service;

import br.edu.ifsp.biblioteca.circulacao.Emprestimo;
import br.edu.ifsp.biblioteca.circulacao.Reserva;
import br.edu.ifsp.biblioteca.usuario.Usuario;
import br.edu.ifsp.biblioteca.usuario.UsuarioService;

@Service
public class NotificacaoService {
    private final NotificacaoRepository notificacoes;
    private final UsuarioService usuarios;

    public NotificacaoService(NotificacaoRepository notificacoes, UsuarioService usuarios) {
        this.notificacoes = notificacoes;
        this.usuarios = usuarios;
    }

    public void confirmarEmprestimo(Emprestimo emprestimo) {
        registrar(emprestimo.getUsuario(), Notificacao.Tipo.CONFIRMACAO_EMPRESTIMO,
                "confirmacao-" + emprestimo.getId(),
                "Retirada confirmada para " + emprestimo.getExemplar().getLivro().getTitulo()
                        + ". Devolução prevista para " + emprestimo.getDataPrevistaDevolucao() + ".");
    }

    public void avisarReservaDisponivel(Reserva reserva) {
        registrarAviso(reserva.getUsuario(), Notificacao.Tipo.RESERVA_DISPONIVEL,
                "reserva-" + reserva.getId(), new AvisoReservaDisponivel(reserva));
    }

    public void avisarPrazo(Emprestimo emprestimo, LocalDate hoje) {
        if (emprestimo.foiDevolvido()) {
            return;
        }
        LocalDate prazo = emprestimo.getDataPrevistaDevolucao();
        String referencia = emprestimo.getId() + "-" + prazo;
        boolean prazoVencido = hoje.isAfter(prazo);
        if (prazoVencido) {
            registrar(emprestimo.getUsuario(), Notificacao.Tipo.ATRASO, "atraso-" + referencia,
                    "A devolução de " + emprestimo.getExemplar().getLivro().getTitulo()
                            + " está atrasada desde o término do prazo em " + prazo + ".");
            return;
        }

        boolean vencimentoProximo = !prazo.isAfter(hoje.plusDays(2));
        if (vencimentoProximo) {
            registrarAviso(emprestimo.getUsuario(), Notificacao.Tipo.VENCIMENTO_PROXIMO,
                    "vencimento-" + referencia, new AvisoVencimento(emprestimo));
        }
    }

    private void registrarAviso(Usuario usuario, Notificacao.Tipo tipo, String chave, Aviso aviso) {
        registrar(usuario, tipo, chave, aviso.gerarMensagem());
    }

    private void registrar(Usuario usuario, Notificacao.Tipo tipo, String chave, String mensagem) {
        boolean avisoJaRegistrado = notificacoes.existsByChaveEvento(chave);
        if (!avisoJaRegistrado) {
            notificacoes.save(new Notificacao(usuario, tipo, chave, mensagem));
        }
    }

    public List<Notificacao> listarMinhas(Long sessaoId) {
        Usuario usuario = usuarios.buscarUsuarioDaSessao(sessaoId);
        return notificacoes.findByUsuario_IdOrderByIdDesc(usuario.getId());
    }
}
