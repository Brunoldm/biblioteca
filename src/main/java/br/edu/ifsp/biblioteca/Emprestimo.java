package br.edu.ifsp.biblioteca;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

import jakarta.persistence.*;

@Entity
public class Emprestimo {
    private static final int DIAS_PRAZO = 7;
    private static final BigDecimal MULTA_DIARIA = new BigDecimal("2.00");

    public enum Situacao { ATIVO, ATRASADO, DEVOLVIDO }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "exemplar_id", nullable = false)
    private Exemplar exemplar;

    @Column(nullable = false)
    private LocalDate dataRetirada;

    @Column(nullable = false)
    private LocalDate dataPrevistaDevolucao;

    private LocalDate dataDevolucao;

    @Column(precision = 15, scale = 2)
    private BigDecimal multaFinal;

    protected Emprestimo() {
    }

    public Emprestimo(Usuario usuario, Exemplar exemplar, LocalDate dataRetirada) {
        this.usuario = usuario;
        this.exemplar = exemplar;
        this.dataRetirada = dataRetirada;
        this.dataPrevistaDevolucao = dataRetirada.plusDays(DIAS_PRAZO);
    }

    public void renovar(LocalDate hoje) {
        if (situacaoEm(hoje) != Situacao.ATIVO) {
            throw new IllegalStateException("Apenas empréstimos ativos e em dia podem ser renovados");
        }
        dataPrevistaDevolucao = dataPrevistaDevolucao.plusDays(DIAS_PRAZO);
    }

    public void devolver(LocalDate hoje) {
        if (dataDevolucao != null) {
            throw new IllegalStateException("O empréstimo já foi devolvido");
        }
        exemplar.devolver();
        multaFinal = multaEm(hoje);
        dataDevolucao = hoje;
    }

    public Situacao situacaoEm(LocalDate hoje) {
        if (dataDevolucao != null) {
            return Situacao.DEVOLVIDO;
        }
        return hoje.isAfter(dataPrevistaDevolucao) ? Situacao.ATRASADO : Situacao.ATIVO;
    }

    public BigDecimal multaEm(LocalDate hoje) {
        if (dataDevolucao != null) {
            return multaFinal;
        }
        long diasAtraso = Math.max(0, ChronoUnit.DAYS.between(dataPrevistaDevolucao, hoje));
        return MULTA_DIARIA.multiply(BigDecimal.valueOf(diasAtraso));
    }

    public Long getId() { return id; }
    public Usuario getUsuario() { return usuario; }
    public Exemplar getExemplar() { return exemplar; }
    public LocalDate getDataRetirada() { return dataRetirada; }
    public LocalDate getDataPrevistaDevolucao() { return dataPrevistaDevolucao; }
    public LocalDate getDataDevolucao() { return dataDevolucao; }
}
