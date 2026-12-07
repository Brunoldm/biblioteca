package br.edu.ifsp.biblioteca.notificacao;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NotificacaoRepository extends JpaRepository<Notificacao, Long> {
    boolean existsByChaveEvento(String chaveEvento);

    List<Notificacao> findByUsuario_IdOrderByIdDesc(Long usuarioId);
}
