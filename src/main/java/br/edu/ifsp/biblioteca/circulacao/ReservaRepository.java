package br.edu.ifsp.biblioteca.circulacao;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface ReservaRepository extends JpaRepository<Reserva, Long> {
    boolean existsByLivro_IdAndUsuario_IdAndSituacaoIn(
            Long livroId, Long usuarioId, Collection<Reserva.Situacao> situacoes);

    boolean existsByLivro_IdAndSituacaoIn(Long livroId, Collection<Reserva.Situacao> situacoes);

    Optional<Reserva> findFirstByLivro_IdAndSituacaoOrderByIdAsc(Long livroId, Reserva.Situacao situacao);

    List<Reserva> findBySituacaoInOrderByIdAsc(Collection<Reserva.Situacao> situacoes);

    @Query("select r.livro.id from Reserva r where r.id = :id")
    Optional<Long> buscarLivroId(Long id);
}
