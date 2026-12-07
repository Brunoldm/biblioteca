package br.edu.ifsp.biblioteca.usuario;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.CookieManager;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.LocalDate;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import br.edu.ifsp.biblioteca.notificacao.AvisosAgendados;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "spring.datasource.url=jdbc:h2:mem:biblioteca-tests",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "biblioteca.admin.email=",
        "logging.level.org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping=WARN"
})
class BibliotecaApplicationTests {
    private static final JsonMapper JSON = new JsonMapper();
    private static final String SENHA = "teste-1234";

    @LocalServerPort
    private int porta;

    @Autowired
    private UsuarioRepository usuarios;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private AvisosAgendados avisos;

    @Test
    void percorreFilaRetiradaDevolucaoEPermissoes() throws Exception {
        Conta admin = cadastrar("admin-fila", PapelUsuario.ADMIN);
        Conta operador = cadastrar("operador-fila", PapelUsuario.LEITOR);
        Conta leitor = cadastrar("leitor-fila", PapelUsuario.LEITOR);
        Conta primeiro = cadastrar("primeiro-fila", PapelUsuario.LEITOR);
        Conta segundo = cadastrar("segundo-fila", PapelUsuario.LEITOR);

        Cliente clienteSemSessao = new Cliente();
        requisicao(clienteSemSessao, "POST", "/usuarios/login",
                Map.of("email", "leitor-fila@example.com", "senha", "senha-incorreta"), 401);
        requisicao(clienteSemSessao, "GET", "/usuarios/me", null, 401);
        requisicao(clienteSemSessao, "GET", "/usuarios/me/emprestimos", null, 401);
        requisicao(leitor.cliente(), "GET", "/solicitacoes/pendentes", null, 403);
        requisicao(leitor.cliente(), "PUT", "/usuarios/" + leitor.id() + "/operador", null, 403);
        requisicao(admin.cliente(), "PUT", "/usuarios/" + operador.id() + "/operador", null, 200);
        long livro = livro(admin, "Roteiro IFSP");
        long exemplar = exemplar(admin, livro);

        JsonNode consulta = requisicao(new Cliente(), "GET", "/livros?titulo=roteiro", null, 200).get(0);
        assertThat(consulta.get("exemplaresCadastrados").asLong()).isEqualTo(1);
        assertThat(consulta.get("exemplaresDisponiveis").asLong()).isEqualTo(1);

        long emprestimo = retirar(operador, leitor, exemplar);
        String rota = "/emprestimos/" + emprestimo;
        JsonNode renovado = requisicao(leitor.cliente(), "POST", rota + "/renovacao", null, 200);
        assertThat(renovado.get("dataPrevistaDevolucao").asString())
                .isEqualTo(LocalDate.parse(renovado.get("dataRetirada").asString()).plusDays(14).toString());

        long reserva1 = solicitar(primeiro, livro, "EM_FILA");
        long reserva2 = solicitar(segundo, livro, "EM_FILA");
        requisicao(primeiro.cliente(), "POST", "/solicitacoes", Map.of("livroId", livro), 409);
        requisicao(operador.cliente(), "POST", "/solicitacoes/" + reserva1 + "/retirada", null, 409);
        requisicao(primeiro.cliente(), "POST", rota + "/renovacao", null, 403);
        requisicao(leitor.cliente(), "POST", rota + "/renovacao", null, 409);
        assertThat(requisicao(primeiro.cliente(), "GET", "/usuarios/me/emprestimos", null, 200).size()).isZero();
        requisicao(leitor.cliente(), "POST", rota + "/devolucao", null, 403);
        assertThat(requisicao(operador.cliente(), "POST", rota + "/devolucao", null, 200).get("situacao").asString())
                .isEqualTo("DEVOLVIDO");
        requisicao(operador.cliente(), "POST", rota + "/devolucao", null, 409);
        requisicao(operador.cliente(), "POST", "/emprestimos", Map.of("usuarioId", segundo.id(), "exemplarId", exemplar), 409);

        JsonNode pendentes = requisicao(operador.cliente(), "GET", "/solicitacoes/pendentes", null, 200);
        assertThat(pendentes.get(0).get("id").asLong()).isEqualTo(reserva1);
        assertThat(pendentes.get(0).get("situacao").asString()).isEqualTo("AGUARDANDO_RETIRADA");
        assertThat(pendentes.get(1).get("id").asLong()).isEqualTo(reserva2);
        assertThat(pendentes.get(1).get("situacao").asString()).isEqualTo("EM_FILA");
        assertThat(requisicao(primeiro.cliente(), "GET", "/usuarios/me/notificacoes", null, 200)
                .get(0).get("tipo").asString()).isEqualTo("RESERVA_DISPONIVEL");
        assertThat(requisicao(segundo.cliente(), "GET", "/usuarios/me/notificacoes", null, 200).size()).isZero();

        String retirada = "/solicitacoes/" + reserva1 + "/retirada";
        JsonNode novo = requisicao(operador.cliente(), "POST", retirada, null, 201);
        assertThat(novo.get("usuarioId").asLong()).isEqualTo(primeiro.id());
        assertThat(novo.get("exemplarId").asLong()).isEqualTo(exemplar);
        assertThat(novo.get("dataPrevistaDevolucao").asString())
                .isEqualTo(LocalDate.parse(novo.get("dataRetirada").asString()).plusDays(7).toString());
        requisicao(operador.cliente(), "POST", retirada, null, 409);
        exemplar(admin, livro);
        assertThat(requisicao(segundo.cliente(), "GET", "/usuarios/me/notificacoes", null, 200)
                .get(0).get("tipo").asString()).isEqualTo("RESERVA_DISPONIVEL");

        for (String relatorio : new String[] {"livros-mais-alugados", "usuarios-ativos", "inadimplencia", "movimentacao-acervo"}) {
            requisicao(operador.cliente(), "GET", "/relatorios/" + relatorio, null, 403);
            assertThat(requisicao(admin.cliente(), "GET", "/relatorios/" + relatorio, null, 200).isArray()).isTrue();
        }
        requisicao(leitor.cliente(), "POST", "/usuarios/logout", null, 204);
        requisicao(leitor.cliente(), "GET", "/usuarios/me", null, 401);
    }

    @Test
    void calculaMultaEGeraAvisosUmaVezPorPrazo() throws Exception {
        Conta admin = cadastrar("admin-prazo", PapelUsuario.ADMIN);
        Conta leitor = cadastrar("leitor-prazo", PapelUsuario.LEITOR);
        long livro = livro(admin, "Prazos");
        long emprestimo = retirar(admin, leitor, exemplar(admin, livro));
        LocalDate hoje = LocalDate.now();
        jdbc.update("update emprestimo set data_prevista_devolucao = ? where id = ?", hoje.plusDays(2), emprestimo);
        avisos.verificarPrazos();
        avisos.verificarPrazos();

        jdbc.update("update emprestimo set data_retirada = ?, data_prevista_devolucao = ? where id = ?",
                hoje.minusDays(10), hoje.minusDays(3), emprestimo);
        avisos.verificarPrazos();
        avisos.verificarPrazos();
        JsonNode notificacoes = requisicao(leitor.cliente(), "GET", "/usuarios/me/notificacoes", null, 200);
        assertThat(notificacoes.size()).isEqualTo(3);
        assertThat(notificacoes.get(0).get("tipo").asString()).isEqualTo("ATRASO");
        assertThat(notificacoes.get(1).get("tipo").asString()).isEqualTo("VENCIMENTO_PROXIMO");
        assertThat(notificacoes.get(2).get("tipo").asString()).isEqualTo("CONFIRMACAO_EMPRESTIMO");

        JsonNode aberto = requisicao(leitor.cliente(), "GET", "/usuarios/me/emprestimos", null, 200).get(0);
        assertThat(aberto.get("situacao").asString()).isEqualTo("ATRASADO");
        assertThat(aberto.get("multa").decimalValue()).isEqualByComparingTo("6.00");
        JsonNode devedores = requisicao(admin.cliente(), "GET", "/relatorios/inadimplencia", null, 200);
        assertThat(devedores.get(0).get("emprestimoId").asLong()).isEqualTo(emprestimo);
        requisicao(leitor.cliente(), "POST", "/emprestimos/" + emprestimo + "/renovacao", null, 409);
        JsonNode devolvido = requisicao(admin.cliente(), "POST", "/emprestimos/" + emprestimo + "/devolucao", null, 200);
        assertThat(devolvido.get("dataDevolucao").asString()).isEqualTo(hoje.toString());
        assertThat(jdbc.queryForObject("select multa_final from emprestimo where id = ?",
                java.math.BigDecimal.class, emprestimo)).isEqualByComparingTo("6.00");
        assertThat(requisicao(admin.cliente(), "GET", "/relatorios/inadimplencia", null, 200).size()).isZero();
    }

    @Test
    void separaUmaCopiaEmSolicitacoesConcorrentes() throws Exception {
        Conta admin = cadastrar("admin-concorrencia", PapelUsuario.ADMIN);
        Conta leitor1 = cadastrar("leitor-um-concorrencia", PapelUsuario.LEITOR);
        Conta leitor2 = cadastrar("leitor-dois-concorrencia", PapelUsuario.LEITOR);
        long livro = livro(admin, "Concorrência");
        long exemplar = exemplar(admin, livro);

        var corpo = Map.of("livroId", livro);
        var primeira = leitor1.cliente().enviar("POST", "/solicitacoes", corpo);
        var segunda = leitor2.cliente().enviar("POST", "/solicitacoes", corpo);
        var resposta1 = primeira.get();
        var resposta2 = segunda.get();
        assertThat(resposta1.statusCode()).isEqualTo(201);
        assertThat(resposta2.statusCode()).isEqualTo(201);
        var estados = java.util.List.of(JSON.readTree(resposta1.body()).get("situacao").asString(),
                JSON.readTree(resposta2.body()).get("situacao").asString());
        assertThat(estados).containsExactlyInAnyOrder("AGUARDANDO_RETIRADA", "EM_FILA");
        requisicao(admin.cliente(), "POST", "/emprestimos", Map.of("usuarioId", leitor1.id(), "exemplarId", exemplar), 409);

        long outroLivro = livro(admin, "Retirada concorrente");
        long outraCopia = exemplar(admin, outroLivro);
        var retirada1 = admin.cliente().enviar("POST", "/emprestimos",
                Map.of("usuarioId", leitor1.id(), "exemplarId", outraCopia));
        var retirada2 = admin.cliente().enviar("POST", "/emprestimos",
                Map.of("usuarioId", leitor2.id(), "exemplarId", outraCopia));
        assertThat(java.util.List.of(retirada1.get().statusCode(), retirada2.get().statusCode()))
                .containsExactlyInAnyOrder(201, 409);
    }

    private Conta cadastrar(String nome, PapelUsuario papel) throws Exception {
        Cliente cliente = new Cliente();
        String email = nome + "@example.com";
        long id = requisicao(cliente, "POST", "/usuarios", Map.of("nome", nome, "email", email, "senha", SENHA), 201)
                .get("id").asLong();
        boolean deveCriarAdministrador = papel == PapelUsuario.ADMIN;
        if (deveCriarAdministrador) {
            Usuario conta = usuarios.findById(id).orElseThrow();
            conta.tornarAdministrador();
            usuarios.save(conta);
        }
        requisicao(cliente, "POST", "/usuarios/login", Map.of("email", email, "senha", SENHA), 200);
        return new Conta(id, cliente);
    }

    private long livro(Conta admin, String titulo) throws Exception {
        return requisicao(admin.cliente(), "POST", "/livros", Map.of("titulo", titulo, "autor", "Autor"), 201)
                .get("id").asLong();
    }

    private long exemplar(Conta admin, long livro) throws Exception {
        return requisicao(admin.cliente(), "POST", "/livros/" + livro + "/exemplares", null, 201).get("id").asLong();
    }

    private long solicitar(Conta leitor, long livro, String situacao) throws Exception {
        JsonNode resposta = requisicao(leitor.cliente(), "POST", "/solicitacoes", Map.of("livroId", livro), 201);
        assertThat(resposta.get("situacao").asString()).isEqualTo(situacao);
        return resposta.get("id").asLong();
    }

    private long retirar(Conta equipe, Conta leitor, long exemplar) throws Exception {
        return requisicao(equipe.cliente(), "POST", "/emprestimos",
                Map.of("usuarioId", leitor.id(), "exemplarId", exemplar), 201).get("id").asLong();
    }

    private JsonNode requisicao(Cliente cliente, String metodo, String caminho, Map<String, ?> corpo, int status)
            throws Exception {
        var resposta = cliente.enviar(metodo, caminho, corpo).get();
        assertThat(resposta.statusCode()).as("%s %s - %s", metodo, caminho, resposta.body()).isEqualTo(status);
        boolean respostaTemCorpo = !resposta.body().isEmpty();
        return respostaTemCorpo ? JSON.readTree(resposta.body()) : null;
    }

    private record Conta(long id, Cliente cliente) {}

    private class Cliente {
        private final HttpClient http = HttpClient.newBuilder().cookieHandler(new CookieManager()).build();

        CompletableFuture<HttpResponse<String>> enviar(String metodo, String caminho, Map<String, ?> corpo) {
            var requisicao = HttpRequest.newBuilder(URI.create("http://localhost:" + porta + caminho))
                    .timeout(Duration.ofSeconds(10));
            var dados = HttpRequest.BodyPublishers.noBody();
            boolean requisicaoTemCorpo = corpo != null;
            if (requisicaoTemCorpo) {
                requisicao.header("Content-Type", "application/json");
                dados = HttpRequest.BodyPublishers.ofString(JSON.writeValueAsString(corpo));
            }
            return http.sendAsync(requisicao.method(metodo, dados).build(), HttpResponse.BodyHandlers.ofString());
        }
    }
}
