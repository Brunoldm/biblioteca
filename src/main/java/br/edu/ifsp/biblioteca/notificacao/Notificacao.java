package br.edu.ifsp.biblioteca.notificacao;

import java.time.LocalDateTime;
import jakarta.persistence.*;

import br.edu.ifsp.biblioteca.usuario.Usuario;

@Entity
public class Notificacao {
    public enum Tipo { CONFIRMACAO_EMPRESTIMO, RESERVA_DISPONIVEL, VENCIMENTO_PROXIMO, ATRASO }

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Usuario usuario;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Tipo tipo;

    @Column(nullable = false, unique = true, length = 100)
    private String chaveEvento;

    @Column(nullable = false, length = 500)
    private String mensagem;

    @Column(nullable = false)
    private LocalDateTime dataCriacao;

    protected Notificacao() {
    }

    public Notificacao(Usuario usuario, Tipo tipo, String chaveEvento, String mensagem) {
        this.usuario = usuario;
        this.tipo = tipo;
        this.chaveEvento = chaveEvento;
        this.mensagem = mensagem;
        this.dataCriacao = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public Tipo getTipo() { return tipo; }
    public String getMensagem() { return mensagem; }
    public LocalDateTime getDataCriacao() { return dataCriacao; }
}
