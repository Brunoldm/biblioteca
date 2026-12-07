package br.edu.ifsp.biblioteca.notificacao;

import br.edu.ifsp.biblioteca.circulacao.Reserva;

public class AvisoReservaDisponivel extends Aviso {
    private final Reserva reserva;

    public AvisoReservaDisponivel(Reserva reserva) {
        this.reserva = reserva;
    }

    @Override
    public String gerarMensagem() {
        return "A reserva de " + reserva.getLivro().getTitulo() + " está pronta para retirada. Exemplar "
                + reserva.getExemplar().getCodigoPatrimonio() + ".";
    }
}
