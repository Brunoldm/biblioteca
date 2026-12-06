package br.edu.ifsp.biblioteca;

public class AvisoVencimento extends Aviso {
    private final Emprestimo emprestimo;

    public AvisoVencimento(Emprestimo emprestimo) {
        this.emprestimo = emprestimo;
    }

    @Override
    public String gerarMensagem() {
        return "O empréstimo de " + emprestimo.getExemplar().getLivro().getTitulo()
                + " vence em " + emprestimo.getDataPrevistaDevolucao() + ".";
    }
}
