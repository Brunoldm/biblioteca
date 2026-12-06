package br.edu.ifsp.biblioteca;

import java.time.LocalDateTime;
import jakarta.persistence.*;

@Entity
public class Reserva {
    public enum Situacao { EM_FILA, AGUARDANDO_RETIRADA, ATENDIDA }

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Usuario usuario;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Livro livro;

    @ManyToOne(fetch = FetchType.LAZY)
    private Exemplar exemplar;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Situacao situacao;

    @Column(nullable = false)
    private LocalDateTime dataSolicitacao;

    protected Reserva() {
    }

    public Reserva(Usuario usuario, Livro livro) {
        this.usuario = usuario;
        this.livro = livro;
        this.dataSolicitacao = LocalDateTime.now();
        this.situacao = Situacao.EM_FILA;
    }

    public void separar(Exemplar exemplar) {
        if (situacao != Situacao.EM_FILA || !livro.getId().equals(exemplar.getLivro().getId())) {
            throw new IllegalStateException("Reserva incompatível com a separação");
        }
        exemplar.separar();
        this.exemplar = exemplar;
        situacao = Situacao.AGUARDANDO_RETIRADA;
    }

    public void confirmarRetirada() {
        if (situacao != Situacao.AGUARDANDO_RETIRADA) {
            throw new IllegalStateException("A solicitação precisa ter um exemplar separado");
        }
        exemplar.retirarSeparado();
        situacao = Situacao.ATENDIDA;
    }

    public Long getId() { return id; }
    public Usuario getUsuario() { return usuario; }
    public Livro getLivro() { return livro; }
    public Exemplar getExemplar() { return exemplar; }
    public Situacao getSituacao() { return situacao; }
    public LocalDateTime getDataSolicitacao() { return dataSolicitacao; }
}
