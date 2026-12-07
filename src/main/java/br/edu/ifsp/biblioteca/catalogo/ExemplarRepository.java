package br.edu.ifsp.biblioteca.catalogo;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface ExemplarRepository extends JpaRepository<Exemplar, Long> {
    List<Exemplar> findByLivro_IdOrderByIdAsc(Long livroId);

    Optional<Exemplar> findFirstByLivro_IdAndStatusOrderByIdAsc(Long livroId, StatusExemplar status);

    @Query("""
            select count(e) as cadastrados,
                   count(case when e.status = :status then 1 else null end) as disponiveis
            from Exemplar e where e.livro.id = :livroId
            """)
    Contagem contarPorLivro(Long livroId, StatusExemplar status);

    interface Contagem {
        long getCadastrados();
        long getDisponiveis();
    }

    @Query("select e.livro.id from Exemplar e where e.id = :id")
    Optional<Long> buscarLivroId(Long id);
}
