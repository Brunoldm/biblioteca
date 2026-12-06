package br.edu.ifsp.biblioteca;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.SessionAttribute;

@RestController
public class LivroController {

    private final LivroRepository livroRepository;
    private final UsuarioService usuarioService;
    private final ExemplarRepository exemplarRepository;

    public LivroController(LivroRepository livroRepository, UsuarioService usuarioService,
                           ExemplarRepository exemplarRepository) {
        this.livroRepository = livroRepository;
        this.usuarioService = usuarioService;
        this.exemplarRepository = exemplarRepository;
    }

    @GetMapping("/livros/exemplo")
    public Livro buscarExemplo() {
        return new Livro("A Revolução dos Bichos", "George Orwell");
    }

    @PostMapping("/livros")
    @ResponseStatus(HttpStatus.CREATED)
    public LivroResposta cadastrar(
            @RequestBody CadastroLivro dados,
            @SessionAttribute(name = "usuarioId", required = false) Long usuarioId) {

        usuarioService.exigirAdministrador(usuarioId);
        Livro livro = new Livro(
                dados.titulo(),
                dados.autor(),
                dados.editora(),
                dados.anoPublicacao(),
                dados.isbn(),
                dados.sinopse(),
                dados.capaUrl(),
                dados.categoria()
        );

        return paraResposta(livroRepository.save(livro));
    }

    @GetMapping("/livros")
    public List<LivroResposta> listar(@RequestParam(name = "titulo", required = false) String titulo) {
        List<Livro> livros = titulo == null || titulo.isBlank() ? livroRepository.findAll()
                : livroRepository.findByTituloContainingIgnoreCase(titulo.strip());
        return livros.stream().map(this::paraResposta).toList();
    }

    private LivroResposta paraResposta(Livro livro) {
        Long id = livro.getId();
        ExemplarRepository.Contagem contagem = exemplarRepository.contarPorLivro(id, StatusExemplar.DISPONIVEL);
        return new LivroResposta(id, livro.getTitulo(), livro.getAutor(), livro.getEditora(),
                livro.getAnoPublicacao(), livro.getIsbn(), livro.getSinopse(), livro.getCapaUrl(),
                livro.getCategoria(), contagem.getCadastrados(), contagem.getDisponiveis());
    }

    public record LivroResposta(Long id, String titulo, String autor, String editora,
            Integer anoPublicacao, String isbn, String sinopse, String capaUrl, String categoria,
            long exemplaresCadastrados, long exemplaresDisponiveis) {
    }

    public record CadastroLivro(
            String titulo,
            String autor,
            String editora,
            Integer anoPublicacao,
            String isbn,
            String sinopse,
            String capaUrl,
            String categoria
    ) {
    }
}