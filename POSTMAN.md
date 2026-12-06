# Roteiro de apresentação no Postman

Importe [Biblioteca](biblioteca-postman.postman_collection.json) em **Import → Files**. A coleção já usa `http://localhost:8080` e inclui os exemplos de JSON. Mantenha o gerenciamento de cookies do Postman ativo. Preencha `emailLogin` e `senhaLogin` para entrar. Nas etapas abaixo, use os IDs salvos no cenário para preencher os campos e as variáveis da coleção. Por exemplo, na retirada presencial, coloque o valor de `leitorAId` em `usuarioId`. Para renovar ou devolver, coloque o valor de `emprestimoAId` em `emprestimoId`. Para confirmar a retirada, coloque `reservaBId` em `solicitacaoId`. Linhas com “Vazio” dispensam corpo.

## Contas e troca de sessão

Cadastre quatro contas de teste. Pode repetir a estrutura com nomes e e-mails próprios.

| Método e URL | Papel | JSON | Resultado |
| --- | --- | --- | --- |
| `POST {{baseUrl}}/usuarios` | Público | `{"nome":"Operador Demo","email":"operador.demo@example.com","senha":"Demo1234!"}` | `201`. Copie `id` para `operadorId`. |
| `POST {{baseUrl}}/usuarios` | Público | `{"nome":"Leitor A","email":"leitor.a@example.com","senha":"Demo1234!"}` | `201`. Copie `id` para `leitorAId`. |
| `POST {{baseUrl}}/usuarios` | Público | `{"nome":"Leitor B","email":"leitor.b@example.com","senha":"Demo1234!"}` | `201`. Copie `id` para `leitorBId`. |
| `POST {{baseUrl}}/usuarios` | Público | `{"nome":"Leitor C","email":"leitor.c@example.com","senha":"Demo1234!"}` | `201`. Copie `id` para `leitorCId`. |

Se os e-mails já estiverem cadastrados, use outros ou consulte os IDs existentes como ADMIN em `GET {{baseUrl}}/usuarios`.

Sempre que a tabela pedir outro papel, faça `POST {{baseUrl}}/usuarios/logout` com corpo vazio (`204`), seguido por `POST {{baseUrl}}/usuarios/login` com `{"email":"operador.demo@example.com","senha":"Demo1234!"}`, trocando o e-mail e a senha pelos da conta desejada. O login retorna `200` e o Postman guarda o `JSESSIONID`. Confirme a conta e o papel com `GET {{baseUrl}}/usuarios/me`, que retorna `200`.

## Cenário principal

| Passo | Método e URL | Sessão | JSON | Resultado esperado |
| --- | --- | --- | --- | --- |
| 1 | `PUT {{baseUrl}}/usuarios/{{operadorId}}/operador` | ADMIN | Vazio | `200`, papel `OPERADOR`. |
| 2 | `POST {{baseUrl}}/livros` | ADMIN | `{"titulo":"O Cortiço - Demo IFSP","autor":"Aluísio Azevedo","editora":"Exemplo","anoPublicacao":1890,"isbn":"9780000000002","sinopse":"Romance brasileiro","capaUrl":"https://example.com/cortico.jpg","categoria":"Literatura"}` | `201`. Copie `id` para `livroId`. |
| 3 | `POST {{baseUrl}}/livros/{{livroId}}/exemplares` | ADMIN | Vazio | `201`, `DISPONIVEL`. Copie `id` para `exemplarId`. |
| 4 | `GET {{baseUrl}}/livros?titulo=Corti` | Público | Vazio | `200`. Na obra criada, confira os totais de cadastrados e disponíveis iguais a 1. |
| 5 | `POST {{baseUrl}}/emprestimos` | OPERADOR | `{"usuarioId":{{leitorAId}},"exemplarId":{{exemplarId}}}` | `201`, `ATIVO`. Copie `id` para `emprestimoAId`. |
| 6 | `POST {{baseUrl}}/solicitacoes` | Leitor B | `{"livroId":{{livroId}}}` | `201`, `EM_FILA`. Copie `id` para `reservaBId`. |
| 7 | `POST {{baseUrl}}/solicitacoes` | Leitor B | `{"livroId":{{livroId}}}` | `409`, solicitação duplicada. |
| 8 | `POST {{baseUrl}}/solicitacoes` | Leitor C | `{"livroId":{{livroId}}}` | `201`, `EM_FILA`. Copie `id` para `reservaCId`. |
| 9 | `POST {{baseUrl}}/emprestimos/{{emprestimoAId}}/renovacao` | Leitor A | Vazio | `409`, a obra tem solicitação pendente. |
| 10 | `POST {{baseUrl}}/emprestimos/{{emprestimoAId}}/devolucao` | OPERADOR | Vazio | `200`, `DEVOLVIDO` com data da devolução e multa zero se devolvido em dia. |
| 11 | `GET {{baseUrl}}/solicitacoes/pendentes` | OPERADOR | Vazio | `200`. Localize `reservaBId` em `AGUARDANDO_RETIRADA` e `reservaCId` em `EM_FILA`. |
| 12 | `GET {{baseUrl}}/livros/{{livroId}}/exemplares` | Público | Vazio | `200`, cópia `RESERVADO`. |
| 13 | `POST {{baseUrl}}/emprestimos` | OPERADOR | `{"usuarioId":{{leitorCId}},"exemplarId":{{exemplarId}}}` | `409`, a cópia está separada para B. |
| 14 | `GET {{baseUrl}}/usuarios/me/notificacoes` | Leitor B | Vazio | `200`, aviso `RESERVA_DISPONIVEL`. |
| 15 | `POST {{baseUrl}}/solicitacoes/{{reservaBId}}/retirada` | OPERADOR | Vazio | `201`, novo empréstimo para B. Copie o `id` para `emprestimoBId`. A data prevista é a data da retirada mais sete dias. |
| 16 | `GET {{baseUrl}}/usuarios/me/emprestimos` | Leitor B | Vazio | `200`, confira `emprestimoBId`, título, exemplar, datas, situação `ATIVO` e multa. |
| 17 | `GET {{baseUrl}}/usuarios/me/notificacoes` | Leitor B | Vazio | `200`, confira também `CONFIRMACAO_EMPRESTIMO`. |

## Verificações complementares

| Método e URL | Sessão | JSON | Resultado esperado |
| --- | --- | --- | --- |
| `GET {{baseUrl}}/usuarios/me/emprestimos` | Após logout | Vazio | `401`. |
| `POST {{baseUrl}}/emprestimos/{{emprestimoBId}}/renovacao` | Leitor A | Vazio | `403`, empréstimo de B. |
| `POST {{baseUrl}}/emprestimos/{{emprestimoAId}}/devolucao` | OPERADOR | Vazio | `409`, já devolvido. |
| `POST {{baseUrl}}/solicitacoes/{{reservaBId}}/retirada` | OPERADOR | Vazio | `409`, retirada já confirmada. |
| `PUT {{baseUrl}}/usuarios/me` | Leitor A | `{"nome":"Leitor A Demo","email":"leitor.a@example.com"}` | `200`, perfil atualizado. Use o e-mail efetivo da conta. |
| `GET {{baseUrl}}/relatorios/livros-mais-alugados` | ADMIN | Vazio | `200`, a obra da demonstração tem duas retiradas. |
| `GET {{baseUrl}}/relatorios/usuarios-ativos` | ADMIN | Vazio | `200`, A e B aparecem na lista. |
| `GET {{baseUrl}}/relatorios/inadimplencia` | ADMIN | Vazio | `200`, a obra da demonstração não tem empréstimo atrasado no dia da retirada. |
| `GET {{baseUrl}}/relatorios/movimentacao-acervo` | ADMIN | Vazio | `200`, duas retiradas e uma devolução da cópia. |
| `GET {{baseUrl}}/relatorios/livros-mais-alugados` | Leitor B | Vazio | `403`. |

Para demonstrar a separação imediata sem fila, cadastre uma segunda obra com uma cópia e salve o novo `livroId`. Faça `POST {{baseUrl}}/solicitacoes` como B com `{"livroId":{{livroId}}}`. O retorno é `201`, `AGUARDANDO_RETIRADA` e um `exemplarId` preenchido. Copie o `id` da solicitação e confirme por `POST {{baseUrl}}/solicitacoes/{id}/retirada` como OPERADOR. Use o `id` do empréstimo retornado em `POST {{baseUrl}}/emprestimos/{id}/renovacao` como B, com corpo vazio. O retorno é `200` com mais sete dias na data prevista enquanto a obra estiver sem solicitações pendentes.

A verificação de multa e dos avisos de prazo pode ser demonstrada com `mvn -Dtest=BibliotecaApplicationTests#calculaMultaEGeraAvisosUmaVezPorPrazo test`. O teste prepara em memória um empréstimo próximo do vencimento e um empréstimo atrasado há três dias, consulta os avisos e confere a multa de R$ 6,00 antes e depois da devolução.
