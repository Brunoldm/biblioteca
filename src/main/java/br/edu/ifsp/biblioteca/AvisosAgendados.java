package br.edu.ifsp.biblioteca;

import java.time.LocalDate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class AvisosAgendados {
    private final EmprestimoRepository emprestimos;
    private final EmprestimoService circulacao;

    public AvisosAgendados(EmprestimoRepository emprestimos, EmprestimoService circulacao) {
        this.emprestimos = emprestimos;
        this.circulacao = circulacao;
    }

    @Scheduled(fixedDelayString = "${biblioteca.avisos.intervalo-ms:300000}")
    public void verificarPrazos() {
        LocalDate hoje = LocalDate.now();
        for (Long id : emprestimos.buscarAbertosComPrazoAte(hoje.plusDays(2))) {
            circulacao.verificarPrazo(id, hoje);
        }
    }
}
