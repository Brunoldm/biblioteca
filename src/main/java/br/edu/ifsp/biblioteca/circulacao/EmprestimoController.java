package br.edu.ifsp.biblioteca.circulacao;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import br.edu.ifsp.biblioteca.catalogo.Exemplar;

@RestController
public class EmprestimoController {
    private final EmprestimoService circulacao;

    public EmprestimoController(EmprestimoService circulacao) {
        this.circulacao = circulacao;
    }

    @PostMapping("/emprestimos")
    @ResponseStatus(HttpStatus.CREATED)
    public EmprestimoResposta registrarRetirada(@SessionAttribute(name = "usuarioId", required = false) Long sessao,
                                                @Valid @RequestBody RegistroRetirada dados) {
        return resposta(circulacao.registrarRetirada(sessao, dados.usuarioId(), dados.exemplarId()));
    }

    @GetMapping("/usuarios/me/emprestimos")
    public List<EmprestimoResposta> historico(@SessionAttribute(name = "usuarioId", required = false) Long sessao) {
        LocalDate hoje = LocalDate.now();
        return circulacao.historico(sessao).stream().map(e -> resposta(e, hoje)).toList();
    }

    @PostMapping("/emprestimos/{id}/devolucao")
    public EmprestimoResposta devolver(@SessionAttribute(name = "usuarioId", required = false) Long sessao,
                                      @PathVariable Long id) {
        return resposta(circulacao.devolver(sessao, id));
    }

    @PostMapping("/emprestimos/{id}/renovacao")
    public EmprestimoResposta renovar(@SessionAttribute(name = "usuarioId", required = false) Long sessao,
                                     @PathVariable Long id) {
        return resposta(circulacao.renovar(sessao, id));
    }

    @PostMapping("/solicitacoes")
    @ResponseStatus(HttpStatus.CREATED)
    public ReservaResposta solicitar(@SessionAttribute(name = "usuarioId", required = false) Long sessao,
                                    @Valid @RequestBody Solicitacao dados) {
        return reservaResposta(circulacao.solicitar(sessao, dados.livroId()));
    }

    @GetMapping("/solicitacoes/pendentes")
    public List<ReservaResposta> listarPendentes(@SessionAttribute(name = "usuarioId", required = false) Long sessao) {
        return circulacao.listarPendentes(sessao).stream().map(EmprestimoController::reservaResposta).toList();
    }

    @PostMapping("/solicitacoes/{id}/retirada")
    @ResponseStatus(HttpStatus.CREATED)
    public EmprestimoResposta confirmarRetirada(@SessionAttribute(name = "usuarioId", required = false) Long sessao,
                                                @PathVariable Long id) {
        return resposta(circulacao.confirmarRetirada(sessao, id));
    }

    private static EmprestimoResposta resposta(Emprestimo emprestimo) {
        return resposta(emprestimo, LocalDate.now());
    }

    private static EmprestimoResposta resposta(Emprestimo emprestimo, LocalDate hoje) {
        Exemplar exemplar = emprestimo.getExemplar();
        return new EmprestimoResposta(emprestimo.getId(), emprestimo.getUsuario().getId(), exemplar.getId(),
                exemplar.getCodigoPatrimonio(), exemplar.getLivro().getId(), exemplar.getLivro().getTitulo(),
                emprestimo.getDataRetirada(), emprestimo.getDataPrevistaDevolucao(), emprestimo.getDataDevolucao(),
                emprestimo.situacaoEm(hoje), emprestimo.multaEm(hoje));
    }

    private static ReservaResposta reservaResposta(Reserva reserva) {
        Exemplar exemplar = reserva.getExemplar();
        boolean temExemplarVinculado = exemplar != null;
        Long exemplarId = temExemplarVinculado ? exemplar.getId() : null;
        return new ReservaResposta(reserva.getId(), reserva.getUsuario().getId(), reserva.getLivro().getId(),
                reserva.getLivro().getTitulo(), exemplarId,
                reserva.getSituacao(), reserva.getDataSolicitacao());
    }

    public record RegistroRetirada(@NotNull @Positive Long usuarioId, @NotNull @Positive Long exemplarId) {
    }

    public record Solicitacao(@NotNull @Positive Long livroId) {
    }

    public record EmprestimoResposta(Long id, Long usuarioId, Long exemplarId, String codigoPatrimonio,
            Long livroId, String titulo, LocalDate dataRetirada, LocalDate dataPrevistaDevolucao,
            LocalDate dataDevolucao, Emprestimo.Situacao situacao, BigDecimal multa) {
    }

    public record ReservaResposta(Long id, Long usuarioId, Long livroId, String titulo, Long exemplarId,
            Reserva.Situacao situacao, LocalDateTime dataSolicitacao) {
    }
}
