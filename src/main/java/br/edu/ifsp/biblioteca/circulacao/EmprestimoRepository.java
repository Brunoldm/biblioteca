package br.edu.ifsp.biblioteca.circulacao;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface EmprestimoRepository extends JpaRepository<Emprestimo, Long> {
    @EntityGraph(attributePaths = {"exemplar", "exemplar.livro"})
    List<Emprestimo> findByUsuario_IdOrderByIdDesc(Long usuarioId);

    @Query("select e.exemplar.livro.id from Emprestimo e where e.id = :id")
    Optional<Long> buscarLivroId(Long id);

    @Query("""
            select e.id from Emprestimo e
            where e.dataDevolucao is null and e.dataPrevistaDevolucao <= :limite
            """)
    List<Long> buscarAbertosComPrazoAte(LocalDate limite);

    @EntityGraph(attributePaths = {"usuario", "exemplar", "exemplar.livro"})
    List<Emprestimo> findAllByOrderByIdAsc();
}
