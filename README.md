# Biblioteca IFSP

API REST de circulação de acervo físico. O usuário solicita pela API e a retirada e a devolução ocorrem no balcão. O catálogo usa o campo `capaUrl`. A contagem de exemplares vem das cópias cadastradas.

## Executar no Eclipse

1. Importe a pasta como projeto Maven existente em **File → Import → Maven → Existing Maven Projects**.
2. Selecione um JDK 21 nas propriedades do projeto.
3. Execute `BibliotecaApplication.java` com **Run As → Java Application**. O Spring Boot inicia em `http://localhost:8080`. A configuração padrão usa `biblioteca-data.mv.db`, na pasta de trabalho do projeto.
4. Siga o [roteiro para Postman](POSTMAN.md). Para usar o banco atual, entre com a sua conta ADMIN cadastrada. Quando precisar configurar a promoção na inicialização, informe `biblioteca.admin.email` em `biblioteca-local.properties` na raiz do projeto ou nos argumentos de execução do Eclipse.

Para uma demonstração em banco novo, coloque `--spring.datasource.url=jdbc:h2:file:./target/biblioteca-demo --biblioteca.admin.email=` em **Run Configurations → Arguments → Program arguments**. Crie a conta administrativa por `POST /usuarios`, pare a aplicação e execute de novo com o e-mail cadastrado em `--biblioteca.admin.email=...` e a mesma URL do H2. O restante da configuração continua igual.

Com Maven, a partir da pasta do projeto, execute `mvn spring-boot:run`. Execute `mvn test` para rodar os testes HTTP com Tomcat em porta aleatória e H2 em memória.

## Regras de circulação

- O cadastro público cria um LEITOR. Um ADMIN pode promover uma conta existente a OPERADOR com `PUT /usuarios/{id}/operador`.
- O empréstimo começa na retirada e dura sete dias corridos. A data prevista pode ser estendida por sete dias a cada renovação permitida. O dono deve estar em dia e a obra deve estar sem solicitações pendentes, incluindo as que já aguardam retirada.
- A solicitação online separa uma cópia disponível ou entra na fila por ordem de entrada. Cada conta pode ter uma solicitação pendente por obra. Uma devolução ou o cadastro de uma nova cópia atende a fila antes de disponibilizar a cópia ao público.
- O empréstimo é gratuito. A multa começa no dia seguinte ao prazo, a R$ 2,00 por dia corrido. O valor exibido é atualizado enquanto o empréstimo está aberto e fixado ao devolver.
- As notificações de retirada confirmada e reserva disponível são gravadas na transação do evento. A rotina verifica os prazos a cada cinco minutos por padrão. Ela gera um aviso entre dois dias antes e o próprio dia do vencimento e um aviso de atraso a partir do dia seguinte. Cada tipo é emitido uma vez por empréstimo e data prevista. Os avisos já registrados permanecem consultáveis após a renovação ou devolução.
- Uma cópia separada aguarda a confirmação da equipe. O fluxo da atividade dispensa prazo de expiração e cancelamento de solicitações.

## Critérios dos relatórios

| Rota de ADMIN | Critério |
| --- | --- |
| `GET /relatorios/livros-mais-alugados` | Total histórico de retiradas confirmadas por obra, em ordem decrescente. |
| `GET /relatorios/usuarios-ativos` | Usuários com pelo menos uma retirada nos últimos 30 dias corridos, contando hoje. Inclui empréstimos devolvidos no período ou ainda abertos, desde que a retirada esteja no intervalo. |
| `GET /relatorios/inadimplencia` | Empréstimos ainda abertos com prazo anterior a hoje, com a multa acumulada. |
| `GET /relatorios/movimentacao-acervo` | Histórico de retiradas e devoluções por exemplar, em ordem de data. |

## Guia de estudo para a apresentação

A classe de entrada `BibliotecaApplication` fica no pacote raiz `br.edu.ifsp.biblioteca`. Os demais arquivos estão organizados por funcionalidade.

| Pacote | O que encontrar |
| --- | --- |
| `usuario` | Cadastro, login, sessão, perfil e papéis. |
| `catalogo` | Livros, exemplares e disponibilidade. |
| `circulacao` | Empréstimos, reservas, renovações e devoluções. |
| `notificacao` | Geração, consulta e agendamento de avisos. |
| `relatorio` | Relatórios de circulação para ADMIN. |

1. Leia `UsuarioController` e `UsuarioService`. Siga o login até a gravação de `usuarioId` na sessão e depois até a verificação de papel.
2. Leia `Livro`, `Exemplar`, `Emprestimo` e `Reserva`. **Abstração e associação** aparecem nos conceitos do domínio. `Livro` descreve a obra, cada `Exemplar` representa uma cópia física e aponta para o livro, e `Emprestimo` associa uma cópia a um usuário. O empréstimo registra a retirada, o prazo e a devolução.
3. Leia `Exemplar.alugar()`, `Exemplar.devolver()` e `Emprestimo.renovar()`. **Encapsulamento** aparece nos atributos privados e nas mudanças de estado feitas por métodos que verificam as condições da operação.
4. Leia `EmprestimoController`, `EmprestimoService` e `LivroRepository.buscarParaAtualizar()`. Siga `devolver()` até `atenderFila()`. A transação mantém o bloqueio pessimista na linha de `Livro` enquanto registra a devolução, separa a cópia e grava o aviso. Operações sobre a mesma obra esperam pelo mesmo bloqueio.
5. Leia `Aviso`, `AvisoVencimento`, `AvisoReservaDisponivel` e `NotificacaoService.registrarAviso()`. **Herança** aparece nas subclasses de `Aviso`. **Polimorfismo** aparece na chamada `aviso.gerarMensagem()` pelo tipo `Aviso`. Java executa a implementação da classe concreta. `Notificacao` persiste o texto gerado.
6. Termine em `AvisosAgendados`, `RelatorioController` e `BibliotecaApplicationTests`. Veja como o agendamento chama o serviço e como o teste percorre o fluxo por HTTP com cookies reais.

Perguntas para ensaiar

- Por que o empréstimo referencia um exemplar? É a cópia que tem patrimônio e muda de status. O título fica na obra.
- Por que bloquear a obra toda? A fila e a renovação dependem do conjunto das cópias. O bloqueio também protege a disputa presencial pela mesma cópia.
- Quando começa o prazo da solicitação online? Na confirmação da retirada pela equipe.
- Qual a diferença entre 401, 403 e 409? Sessão ausente ou inválida, falta de permissão ou conflito com o estado atual.
- Por que usar `BigDecimal`? O cálculo de R$ 2,00 por dia usa aritmética decimal com duas casas.
- Como o agendamento evita avisos repetidos? Cada evento tem uma chave única. Para prazo e atraso, a chave inclui o empréstimo, o tipo e a data prevista.
