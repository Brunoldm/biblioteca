package br.edu.ifsp.biblioteca.relatorio;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import org.springframework.web.bind.annotation.*;

import br.edu.ifsp.biblioteca.catalogo.Exemplar;
import br.edu.ifsp.biblioteca.circulacao.Emprestimo;
import br.edu.ifsp.biblioteca.circulacao.EmprestimoRepository;
import br.edu.ifsp.biblioteca.usuario.UsuarioService;

@RestController
@RequestMapping("/relatorios")
public class RelatorioController {
    private final UsuarioService usuarios;
    private final EmprestimoRepository emprestimos;

    public RelatorioController(UsuarioService usuarios, EmprestimoRepository emprestimos) {
        this.usuarios = usuarios;
        this.emprestimos = emprestimos;
    }

    @GetMapping("/livros-mais-alugados")
    public List<LivroAlugado> livrosMaisAlugados(@SessionAttribute(name = "usuarioId", required = false) Long sessao) {
        return consultar(sessao).stream()
                .collect(Collectors.groupingBy(e -> e.getExemplar().getLivro(), Collectors.counting()))
                .entrySet().stream()
                .map(item -> new LivroAlugado(item.getKey().getId(), item.getKey().getTitulo(), item.getValue()))
                .sorted(Comparator.comparingLong(LivroAlugado::retiradas).reversed().thenComparing(LivroAlugado::livroId))
                .toList();
    }

    @GetMapping("/usuarios-ativos")
    public List<UsuarioAtivo> usuariosAtivos(@SessionAttribute(name = "usuarioId", required = false) Long sessao) {
        LocalDate inicio = LocalDate.now().minusDays(29);
        Predicate<Emprestimo> retiradaNoPeriodo = emprestimo -> !emprestimo.getDataRetirada().isBefore(inicio);
        return consultar(sessao).stream()
                .filter(retiradaNoPeriodo)
                .collect(Collectors.groupingBy(Emprestimo::getUsuario, Collectors.counting()))
                .entrySet().stream()
                .map(item -> new UsuarioAtivo(item.getKey().getId(), item.getKey().getNome(), item.getValue()))
                .sorted(Comparator.comparingLong(UsuarioAtivo::retiradas).reversed().thenComparing(UsuarioAtivo::usuarioId))
                .toList();
    }

    @GetMapping("/inadimplencia")
    public List<Inadimplencia> inadimplencia(@SessionAttribute(name = "usuarioId", required = false) Long sessao) {
        LocalDate hoje = LocalDate.now();
        Predicate<Emprestimo> emprestimoAtrasado =
                emprestimo -> emprestimo.situacaoEm(hoje) == Emprestimo.Situacao.ATRASADO;
        return consultar(sessao).stream()
                .filter(emprestimoAtrasado)
                .map(e -> new Inadimplencia(e.getId(), e.getUsuario().getId(), e.getUsuario().getNome(),
                        e.getExemplar().getLivro().getTitulo(), e.getDataPrevistaDevolucao(), e.multaEm(hoje)))
                .toList();
    }

    @GetMapping("/movimentacao-acervo")
    public List<Movimentacao> movimentacao(@SessionAttribute(name = "usuarioId", required = false) Long sessao) {
        List<Movimentacao> movimentos = new ArrayList<>();
        for (Emprestimo emprestimo : consultar(sessao)) {
            movimentos.add(movimento(emprestimo, "RETIRADA", emprestimo.getDataRetirada()));
            if (emprestimo.foiDevolvido()) {
                movimentos.add(movimento(emprestimo, "DEVOLUCAO", emprestimo.getDataDevolucao()));
            }
        }
        movimentos.sort(Comparator.comparing(Movimentacao::data).thenComparing(Movimentacao::emprestimoId));
        return movimentos;
    }

    private List<Emprestimo> consultar(Long sessao) {
        usuarios.exigirAdministrador(sessao);
        return emprestimos.findAllByOrderByIdAsc();
    }

    private Movimentacao movimento(Emprestimo emprestimo, String tipo, LocalDate data) {
        Exemplar exemplar = emprestimo.getExemplar();
        return new Movimentacao(emprestimo.getId(), exemplar.getId(), exemplar.getCodigoPatrimonio(),
                exemplar.getLivro().getId(), exemplar.getLivro().getTitulo(), tipo, data);
    }

    public record LivroAlugado(Long livroId, String titulo, long retiradas) {}
    public record UsuarioAtivo(Long usuarioId, String nome, long retiradas) {}
    public record Inadimplencia(Long emprestimoId, Long usuarioId, String nome, String titulo,
                               LocalDate dataPrevistaDevolucao, BigDecimal multaAcumulada) {}
    public record Movimentacao(Long emprestimoId, Long exemplarId, String codigoPatrimonio,
                              Long livroId, String titulo, String tipo, LocalDate data) {}
}
