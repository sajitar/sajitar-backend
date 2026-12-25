# API `/notes`

A API grava e consulta notas de um perfil.
Um perfil pode ter várias notas.
Duas notas do mesmo perfil podem ter o mesmo `type`.
A resposta traz `id`, `profileId`, `type`, `content` e `edited`.
Quem inclui `MASTER` também recebe `hide`.
Quem não inclui `MASTER` omite `hide`.
O servidor gera o `id`.
`id` e `profileId` permanecem os da criação.
A rota opera só a linha com `noteId` nulo.
A subnota fica em [`/subnotes`](subnotes.md).

## Idioma

A query `lang` é opcional.
Os valores aceitos são `en`, `pt` e `es`.
A omissão usa inglês.
Um valor vazio usa inglês.
Um valor fora da lista usa inglês.
A API escolhe o idioma só pela query `lang`.

## Autenticação

Toda rota exige `Authorization: Bearer` com access token.
O access nasce em [`POST /tokens/sessions`](tokens.md).
Um Bearer ausente responde 401 `{token}`.
Um Bearer inválido responde 401 `{token}`.
A validação do Bearer responde 503 sem corpo quando o Redis está indisponível.

## Campo `hide`

`hide` é booleano.
O POST grava `hide` verdadeiro quando o `type` do perfil é `READER`.
A comparação usa igualdade com `READER`.
`MASTER` grava `hide` falso.
`WRITER` grava `hide` falso.
O corpo de POST, PUT e PATCH não declara `hide`.
Um `hide` extra no corpo é ignorado.
PUT e PATCH preservam o `hide` gravado.

O gatilho `note_hide_on_profile_type` corre após o UPDATE de `type` em `profile`.
Quando o perfil entra em `READER`, cada nota desse perfil fica com `hide` verdadeiro.
Quando o perfil sai de `READER`, a nota com `hide` verdadeiro fica com `hide` falso.
Uma troca entre `MASTER` e `WRITER` não altera `note.hide`.
O gatilho `relationship_hide_on_profile_type` permanece.

## Campo `edited`

`edited` é booleano.
O POST grava `edited` falso.
O PUT e o PATCH que gravam mudança real passam `edited` para verdadeiro.
A mudança real altera `type` ou `content`.
Sem mudança real o `edited` não muda.
O `edited` verdadeiro não volta a falso.
O corpo de escrita não declara `edited`.
Um `edited` extra no corpo é ignorado.
O viewer só lê o `edited`.

## Visibilidade

A primeira condição verdadeira decide a leitura.
O autor vê a própria nota.
Quem inclui `MASTER` vê a nota.
`hide` verdadeiro oculta a nota alheia.
Um `BLOCKED` entre o autor e o viewer oculta a nota alheia.
O bloqueio vale nos dois sentidos.
`PRIVATE` fica visível só ao autor e a quem inclui `MASTER`.
`PUBLIC` sem bloqueio e sem `hide` fica visível.
`PROTECTED` fica visível ao `originId` do par `ACCEPTED`.
O autor da nota é o `targetId` desse par.
O `hide` do vínculo é falso.
Sem esse par, `PROTECTED` fica oculta.
Um `ACCEPTED` no sentido oposto não reabre a nota.
A subnota não entra nesta listagem.
O GET de um `id` de subnota responde 404 sem corpo.

## Tipo e conteúdo

Os valores de `type` são `PUBLIC`, `PROTECTED` e `PRIVATE`.
A API aceita só o nome do enum.
Um valor desconhecido responde 400 `{type}`.
Um número no JSON também responde 400 `{type}`.
O corpo de escrita aceita só `type` e `content`.
Um campo extra no corpo é ignorado.

`content` é obrigatório na criação.
Um `content` em branco responde 400 `{content}`.
`content` tem no máximo 1000 caracteres.
PUT e PATCH mantêm o registro quando o valor novo é igual ao atual.

## Operações

| Método | Caminho | Sucesso |
| --- | --- | --- |
| POST | `/notes` | 200 e a nota |
| GET | `/notes/{id}` | 200 e a nota |
| GET | `/notes` | 200 e a página |
| PUT | `/notes/{id}` | 200 e a nota |
| PATCH | `/notes/{id}` | 200 e a nota |
| DELETE | `/notes/{id}` | 204 sem corpo |

### POST `/notes`

O corpo traz `type` e `content`.
O servidor grava o `profileId` da sessão.
A query `profileId` fica sem efeito.
Um UUID de outro perfil fica sem efeito.
Um valor que não é UUID fica sem efeito.
O perfil da sessão ausente responde 404 `{profileId}`.
O perfil `READER` grava `hide` verdadeiro.
`MASTER` e `WRITER` gravam `hide` falso.

### GET `/notes/{id}`

A rota devolve a nota visível do `id`.
Uma nota ausente responde 404 sem corpo.
Uma nota invisível responde 404 sem corpo.
Um `id` de subnota responde 404 sem corpo.
A resposta não distingue nota ausente de nota invisível.
Quem inclui `MASTER` recebe `hide`.
Quem não inclui `MASTER` omite `hide`.
Um `id` que não é UUID responde 400 `{id}`.

### GET `/notes`

A listagem pagina por cursor sobre o `id`.
A query aceita `profileId`, `type`, `lastSeenId`, `limit` e `reverse`.
A página traz só o conjunto visível de notas raiz.
A subnota fica de fora dessa listagem.
O filtro `type` restringe esse conjunto.
`precedingElements` conta esse conjunto.
`followingElements` conta esse conjunto.
Sem `profileId`, a página inclui o conjunto visível de todos os perfis.
`limit` vale 100 quando a query o omite.
`limit` vai de 1 até `sajitar.domain.validation.limit.max`.
`reverse` vale `false` quando a query o omite.
`reverse` com `true` ordena do maior `id` para o menor.
A página JSON traz só `content`, `precedingElements`, `followingElements` e `reverse`.
Uma página vazia responde 404 sem corpo.

### PUT `/notes/{id}`

O `id` fica só na URL.
O corpo exige `type` e `content`.
A validação do corpo corre antes da leitura.
Uma nota ausente responde 404 sem corpo.
Uma nota invisível responde 404 sem corpo.
Um `id` de subnota responde 404 sem corpo.
Uma nota visível de outro autor responde 403 `{id}`.
Quem inclui `MASTER` recebe esse 403 na nota alheia.
O autor grava a própria nota com `hide` verdadeiro.
O PUT preserva `hide`.
A mudança real marca `edited` verdadeiro.
Sem mudança real o servidor não grava.

### PATCH `/notes/{id}`

O `id` fica só na URL.
A omissão de `content` mantém o texto.
A omissão de `type` mantém o tipo.
`type` nulo mantém o tipo.
`"content": null` responde 400 `{content}`.
`content` em branco responde 400 `{content}`.
A validação do corpo corre antes da leitura.
Uma nota ausente responde 404 sem corpo.
Uma nota invisível responde 404 sem corpo.
Um `id` de subnota responde 404 sem corpo.
Uma nota visível de outro autor responde 403 `{id}`.
Quem inclui `MASTER` recebe esse 403 na nota alheia.
O PATCH preserva `hide`.
A mudança real marca `edited` verdadeiro.
Sem mudança real o servidor não grava.

### DELETE `/notes/{id}`

A rota remove a nota raiz visível.
O autor exclui a própria nota raiz.
Quem inclui `MASTER` exclui qualquer nota raiz.
Uma nota ausente responde 404 sem corpo.
Uma nota invisível responde 404 sem corpo.
Um `id` de subnota responde 404 sem corpo.
Uma nota visível de outro autor responde 403 `{id}`.
Esse 403 vale quando o perfil da sessão não inclui `MASTER`.
A exclusão ausente não devolve 204.
A exclusão da nota raiz apaga as subnotas dela.

## Erros

| Status | Quando |
| --- | --- |
| 400 | Validação, tipo desconhecido ou UUID inválido. O corpo é um mapa de campo para mensagens. |
| 401 | Bearer ausente ou inválido. O corpo é `{token}`. |
| 403 | PUT e PATCH de nota visível e alheia, inclusive quem inclui `MASTER`. DELETE de nota visível e alheia sem `MASTER`. O corpo é `{id}`. |
| 404 | Nota ausente, nota invisível, `id` de subnota ou página vazia. O POST ausente traz `{profileId}`. Os outros 404 não trazem corpo. |
| 503 | Redis indisponível na validação do Bearer. Sem corpo. |

Os exemplos HTTP estão em `NoteControllerIntegrationTest`.

Ver também [subnotes](subnotes.md), [profiles](profiles.md), [relationships](relationships.md), [tokens](tokens.md), [terms](terms.md) e [comandos](../development/commands.md).
