package br.edu.ifsp.biblioteca.catalogo;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
public class Exemplar {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "livro_id", nullable = false)
    private Livro livro;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false)
    private StatusExemplar status;

    protected Exemplar() {
    }

    public Exemplar(Livro livro) {
        this.livro = livro;
        this.status = StatusExemplar.DISPONIVEL;
    }

    public Long getId() {
        return id;
    }

    public String getCodigoPatrimonio() {
        return "EX-" + id;
    }

    public StatusExemplar getStatus() {
        return status;
    }

    public Livro getLivro() {
        return livro;
    }

    public boolean estaDisponivel() {
        return status == StatusExemplar.DISPONIVEL;
    }

    public void separar() {
        if (!estaDisponivel()) {
            throw new IllegalStateException("O exemplar precisa estar disponível");
        }
        status = StatusExemplar.RESERVADO;
    }

    public void retirarSeparado() {
        boolean exemplarReservado = status == StatusExemplar.RESERVADO;
        if (!exemplarReservado) {
            throw new IllegalStateException("O exemplar precisa estar reservado");
        }
        status = StatusExemplar.ALUGADO;
    }

    public void alugar() {
        if (!estaDisponivel()) {
            throw new IllegalStateException("O exemplar precisa estar disponível.");
        }

        status = StatusExemplar.ALUGADO;
    }

    public void devolver() {
        boolean exemplarAlugado = status == StatusExemplar.ALUGADO;
        if (!exemplarAlugado) {
            throw new IllegalStateException("O exemplar precisa estar alugado.");
        }

        status = StatusExemplar.DISPONIVEL;
    }
}