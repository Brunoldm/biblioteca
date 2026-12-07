package br.edu.ifsp.biblioteca.catalogo;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.bind.annotation.SessionAttribute;

import br.edu.ifsp.biblioteca.circulacao.EmprestimoService;

@RestController
@RequestMapping("/livros/{livroId}/exemplares")
public class ExemplarController {

    private final LivroRepository livroRepository;
    private final ExemplarRepository exemplarRepository;
    private final EmprestimoService emprestimoService;

    public ExemplarController(LivroRepository livroRepository,
                              ExemplarRepository exemplarRepository,
                              EmprestimoService emprestimoService) {
        this.livroRepository = livroRepository;
        this.exemplarRepository = exemplarRepository;
        this.emprestimoService = emprestimoService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ExemplarResposta cadastrar(
            @PathVariable("livroId") Long livroId,
            @SessionAttribute(name = "usuarioId", required = false) Long usuarioId) {

        return paraResposta(emprestimoService.cadastrarExemplar(usuarioId, livroId));
    }

    @GetMapping
    public List<ExemplarResposta> listar(@PathVariable("livroId") Long livroId) {
        buscarLivro(livroId);

        return exemplarRepository.findByLivro_IdOrderByIdAsc(livroId)
                .stream()
                .map(this::paraResposta)
                .toList();
    }

    private Livro buscarLivro(Long livroId) {
        return livroRepository.findById(livroId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Livro não encontrado"));
    }

    private ExemplarResposta paraResposta(Exemplar exemplar) {
        return new ExemplarResposta(
                exemplar.getId(),
                exemplar.getCodigoPatrimonio(),
                exemplar.getStatus()
        );
    }

    public record ExemplarResposta(Long id, String codigoPatrimonio,
                                   StatusExemplar status) {
    }
}