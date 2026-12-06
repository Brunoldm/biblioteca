package br.edu.ifsp.biblioteca;

import java.time.LocalDate;
import java.util.List;
import java.util.function.Supplier;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import static br.edu.ifsp.biblioteca.Reserva.Situacao.*;

@Service
@Transactional
public class EmprestimoService {
    private static final List<Reserva.Situacao> PENDENTES = List.of(EM_FILA, AGUARDANDO_RETIRADA);

    private final UsuarioService usuarios;
    private final UsuarioRepository contas;
    private final LivroRepository livros;
    private final ExemplarRepository exemplares;
    private final EmprestimoRepository emprestimos;
    private final ReservaRepository reservas;
    private final NotificacaoService notificacoes;

    public EmprestimoService(UsuarioService usuarios, UsuarioRepository contas, LivroRepository livros,
                             ExemplarRepository exemplares, EmprestimoRepository emprestimos,
                             ReservaRepository reservas, NotificacaoService notificacoes) {
        this.usuarios = usuarios;
        this.contas = contas;
        this.livros = livros;
        this.exemplares = exemplares;
        this.emprestimos = emprestimos;
        this.reservas = reservas;
        this.notificacoes = notificacoes;
    }

    public Emprestimo registrarRetirada(Long sessaoId, Long usuarioId, Long exemplarId) {
        usuarios.exigirOperadorOuAdmin(sessaoId);
        Usuario usuario = contas.findById(usuarioId).orElseThrow(naoEncontrado("Usuário"));
        bloquearLivro(exemplares.buscarLivroId(exemplarId).orElseThrow(naoEncontrado("Exemplar")));
        Exemplar exemplar = exemplares.findById(exemplarId).orElseThrow(naoEncontrado("Exemplar"));
        if (exemplar.getStatus() != StatusExemplar.DISPONIVEL) {
            throw conflito("O exemplar precisa estar disponível");
        }
        exemplar.alugar();
        return iniciarEmprestimo(usuario, exemplar);
    }

    public Exemplar cadastrarExemplar(Long sessaoId, Long livroId) {
        usuarios.exigirAdministrador(sessaoId);
        Exemplar exemplar = exemplares.save(new Exemplar(bloquearLivro(livroId)));
        atenderFila(exemplar);
        return exemplar;
    }

    public Reserva solicitar(Long sessaoId, Long livroId) {
        Usuario usuario = usuarios.buscarUsuarioDaSessao(sessaoId);
        Livro livro = bloquearLivro(livroId);
        if (reservas.existsByLivro_IdAndUsuario_IdAndSituacaoIn(livroId, usuario.getId(), PENDENTES)) {
            throw conflito("Já existe uma solicitação pendente para esta obra");
        }

        Reserva reserva = reservas.save(new Reserva(usuario, livro));
        exemplares.findFirstByLivro_IdAndStatusOrderByIdAsc(livroId, StatusExemplar.DISPONIVEL)
                .ifPresent(this::atenderFila);
        return reserva;
    }

    @Transactional(readOnly = true)
    public List<Reserva> listarPendentes(Long sessaoId) {
        usuarios.exigirOperadorOuAdmin(sessaoId);
        return reservas.findBySituacaoInOrderByIdAsc(PENDENTES);
    }

    public Emprestimo confirmarRetirada(Long sessaoId, Long reservaId) {
        usuarios.exigirOperadorOuAdmin(sessaoId);
        bloquearLivro(reservas.buscarLivroId(reservaId).orElseThrow(naoEncontrado("Solicitação")));
        Reserva reserva = reservas.findById(reservaId).orElseThrow(naoEncontrado("Solicitação"));
        if (reserva.getSituacao() != AGUARDANDO_RETIRADA) {
            throw conflito("A solicitação precisa estar aguardando retirada");
        }
        reserva.confirmarRetirada();
        return iniciarEmprestimo(reserva.getUsuario(), reserva.getExemplar());
    }

    public Emprestimo devolver(Long sessaoId, Long id) {
        usuarios.exigirOperadorOuAdmin(sessaoId);
        Emprestimo emprestimo = buscarEmprestimoComLivroBloqueado(id);
        if (emprestimo.getDataDevolucao() != null) {
            throw conflito("O empréstimo já foi devolvido");
        }
        emprestimo.devolver(LocalDate.now());
        atenderFila(emprestimo.getExemplar());
        return emprestimo;
    }

    public Emprestimo renovar(Long sessaoId, Long id) {
        Usuario usuario = usuarios.buscarUsuarioDaSessao(sessaoId);
        Emprestimo emprestimo = buscarEmprestimoComLivroBloqueado(id);
        if (!usuario.getId().equals(emprestimo.getUsuario().getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "O empréstimo pertence a outro usuário");
        }
        LocalDate hoje = LocalDate.now();
        if (emprestimo.situacaoEm(hoje) != Emprestimo.Situacao.ATIVO) {
            throw conflito("Apenas empréstimos ativos e em dia podem ser renovados");
        }
        if (reservas.existsByLivro_IdAndSituacaoIn(emprestimo.getExemplar().getLivro().getId(), PENDENTES)) {
            throw conflito("Há solicitação pendente para esta obra");
        }
        emprestimo.renovar(hoje);
        return emprestimo;
    }

    @Transactional(readOnly = true)
    public List<Emprestimo> historico(Long sessaoId) {
        Usuario usuario = usuarios.buscarUsuarioDaSessao(sessaoId);
        return emprestimos.findByUsuario_IdOrderByIdDesc(usuario.getId());
    }

    public void verificarPrazo(Long id, LocalDate hoje) {
        notificacoes.avisarPrazo(buscarEmprestimoComLivroBloqueado(id), hoje);
    }

    private Emprestimo iniciarEmprestimo(Usuario usuario, Exemplar exemplar) {
        Emprestimo emprestimo = emprestimos.save(new Emprestimo(usuario, exemplar, LocalDate.now()));
        notificacoes.confirmarEmprestimo(emprestimo);
        return emprestimo;
    }

    private void atenderFila(Exemplar exemplar) {
        reservas.findFirstByLivro_IdAndSituacaoOrderByIdAsc(exemplar.getLivro().getId(), EM_FILA)
                .ifPresent(reserva -> {
                    reserva.separar(exemplar);
                    notificacoes.avisarReservaDisponivel(reserva);
                });
    }

    // O bloqueio é sempre na obra e vem antes da leitura do estado de empréstimos e exemplares.
    private Livro bloquearLivro(Long id) {
        return livros.buscarParaAtualizar(id).orElseThrow(naoEncontrado("Livro"));
    }

    private Emprestimo buscarEmprestimoComLivroBloqueado(Long id) {
        bloquearLivro(emprestimos.buscarLivroId(id).orElseThrow(naoEncontrado("Empréstimo")));
        return emprestimos.findById(id).orElseThrow(naoEncontrado("Empréstimo"));
    }

    private static Supplier<ResponseStatusException> naoEncontrado(String recurso) {
        return () -> new ResponseStatusException(HttpStatus.NOT_FOUND, recurso + " não encontrado");
    }

    private static ResponseStatusException conflito(String mensagem) {
        return new ResponseStatusException(HttpStatus.CONFLICT, mensagem);
    }
}
