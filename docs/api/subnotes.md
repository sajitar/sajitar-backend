# API `/subnotes`

A API grava e consulta subnotas de uma nota raiz.
A subnota é uma linha da tabela `note` com `noteId` preenchido.
A nota raiz tem `noteId` nulo.
A subnota tem `profileId` próprio.
Esse `profileId` é o autor da subnota.

A resposta traz `id`, `profileId`, `noteId`, `type`, `content` e `edited`.
Quem inclui `MASTER` também recebe `hide`.
Quem não inclui `MASTER` omite `hide`.
O servidor gera o `id`.
`id`, `profileId` e `noteId` permanecem os da criação.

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
O POST grava `hide` verdadeiro quando o `type` do perfil da sessão é `READER`.
A comparação usa igualdade com `READER`.
`MASTER` grava `hide` falso.
`WRITER` grava `hide` falso.
O corpo de POST, PUT e PATCH não declara `hide`.
Um `hide` extra no corpo é ignorado.
PUT e PATCH preservam o `hide` gravado.

O gatilho `note_hide_on_profile_type` corre após o UPDATE de `type` em `profile`.
O gatilho cobre a nota e a subnota do perfil.
Quando o perfil entra em `READER`, cada linha desse perfil fica com `hide` verdadeiro.
Quando o perfil sai de `READER`, a linha com `hide` verdadeiro fica com `hide` falso.
Uma troca entre `MASTER` e `WRITER` não altera `note.hide`.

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

## Campo `noteId`

O POST recebe a nota pai na query `noteId`.
O `noteId` aponta para o `id` de uma nota raiz.
O corpo de escrita não declara `noteId`.
Um `noteId` extra no corpo é ignorado.
PUT e PATCH preservam o `noteId` gravado.
A subnota não passa a pertencer a outra nota.
O `noteId` não aponta para o próprio `id`.
O `noteId` não aponta para uma subnota.

## Visibilidade

A subnota fica visível ao viewer por vias diretas e pela interseção.
Uma via basta.

O autor da subnota vê a própria subnota sempre.
Essa via vale ainda que a nota pai fique invisível a ele.
O autor da nota pai vê toda subnota da sua nota sempre.
Quem inclui `MASTER` vê toda subnota.
As vias diretas ignoram a interseção.

A interseção abre a subnota ao terceiro.
O primeiro lado é a subnota com o autor da subnota.
O segundo lado é a nota pai com o autor dela.
A interseção abre a subnota só quando os dois lados ficam visíveis ao terceiro.
Cada lado aplica a regra da nota isolada.
O `hide`, o `BLOCKED`, o `PRIVATE`, o `PUBLIC` e o `PROTECTED` valem em cada lado.

A subnota ausente responde 404 sem corpo.
A subnota invisível responde 404 sem corpo.
A resposta não distingue ausente de invisível.
A nota raiz não aparece em `/subnotes`.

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
| POST | `/subnotes` | 200 e a subnota |
| GET | `/subnotes/{id}` | 200 e a subnota |
| GET | `/subnotes` | 200 e a página |
| PUT | `/subnotes/{id}` | 200 e a subnota |
| PATCH | `/subnotes/{id}` | 200 e a subnota |
| DELETE | `/subnotes/{id}` | 204 sem corpo |

### POST `/subnotes`

O corpo traz `type` e `content`.
A query traz `noteId`.
O servidor grava o `profileId` da sessão.
O `noteId` ausente ou malformado responde 400 `{noteId}`.
A nota pai precisa existir, ter `noteId` nulo e ficar visível ao autor.
A nota pai inexistente responde 404 sem corpo.
O `noteId` que aponta para uma subnota responde 404 sem corpo.
A nota pai invisível ao autor responde 404 sem corpo.
O perfil da sessão ausente responde 404 `{profileId}`.
O POST grava `edited` falso.
O perfil `READER` grava `hide` verdadeiro.
`MASTER` e `WRITER` gravam `hide` falso.

### GET `/subnotes/{id}`

A rota devolve a subnota visível do `id`.
O autor da subnota vê a própria subnota.
O autor da nota pai vê toda subnota da sua nota.
Quem inclui `MASTER` vê a subnota.
O terceiro vê só pela interseção.
Uma subnota ausente responde 404 sem corpo.
Uma subnota invisível responde 404 sem corpo.
Uma nota raiz responde 404 sem corpo.
Quem inclui `MASTER` recebe `hide`.
Quem não inclui `MASTER` omite `hide`.
Um `id` que não é UUID responde 400 `{id}`.

### GET `/subnotes`

A listagem pagina por cursor sobre o `id`.
A query aceita `noteId`, `profileId`, `type`, `lastSeenId`, `limit` e `reverse`.
O `noteId` restringe a página às subnotas daquela nota.
A página traz o conjunto visível ao viewer.
O autor da subnota vê as próprias subnotas.
O autor da nota pai vê as subnotas das suas notas.
O terceiro vê só o conjunto da interseção.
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

### PUT `/subnotes/{id}`

O `id` fica só na URL.
O corpo exige `type` e `content`.
A validação do corpo corre antes da leitura.
Uma subnota ausente responde 404 sem corpo.
Uma subnota invisível responde 404 sem corpo.
Uma nota raiz responde 404 sem corpo.
A edição fica só com o autor da subnota.
O autor da subnota edita só quando a nota pai fica visível a ele.
O autor da subnota com a nota pai invisível responde 403 `{id}`.
A subnota de outro autor responde 403 `{id}`.
O autor da nota pai recebe esse 403 na subnota alheia.
Quem inclui `MASTER` recebe esse 403 na subnota alheia.
O PUT preserva `noteId` e `hide`.
A mudança real marca `edited` verdadeiro.
Sem mudança real o servidor não grava.

### PATCH `/subnotes/{id}`

O `id` fica só na URL.
A omissão de `content` mantém o texto.
A omissão de `type` mantém o tipo.
`type` nulo mantém o tipo.
`"content": null` responde 400 `{content}`.
`content` em branco responde 400 `{content}`.
A validação do corpo corre antes da leitura.
Uma subnota ausente responde 404 sem corpo.
Uma subnota invisível responde 404 sem corpo.
Uma nota raiz responde 404 sem corpo.
A edição fica só com o autor da subnota.
O autor da subnota edita só quando a nota pai fica visível a ele.
O autor da subnota com a nota pai invisível responde 403 `{id}`.
A subnota de outro autor responde 403 `{id}`.
O autor da nota pai recebe esse 403 na subnota alheia.
Quem inclui `MASTER` recebe esse 403 na subnota alheia.
O PATCH preserva `noteId` e `hide`.
A mudança real marca `edited` verdadeiro.
Sem mudança real o servidor não grava.

### DELETE `/subnotes/{id}`

A rota remove a subnota visível.
O autor da subnota exclui a própria subnota sempre.
Essa via vale ainda que a nota pai fique invisível a ele.
O autor da nota pai exclui toda subnota da sua nota.
Quem inclui `MASTER` exclui a subnota.
Uma subnota ausente responde 404 sem corpo.
Uma subnota invisível responde 404 sem corpo.
Uma nota raiz responde 404 sem corpo.
A subnota visível que não cabe a nenhum deles responde 403 `{id}`.
A exclusão ausente não devolve 204.
A exclusão da nota pai em `/notes` apaga as subnotas dela.

## Erros

| Status | Quando |
| --- | --- |
| 400 | Validação, tipo desconhecido, UUID inválido ou `noteId` ausente. O corpo é um mapa de campo para mensagens. |
| 401 | Bearer ausente ou inválido. O corpo é `{token}`. |
| 403 | PUT ou PATCH fora do autor, ou DELETE sem autorização. O corpo é `{id}`. |
| 404 | Subnota ausente, subnota invisível, nota raiz, nota pai recusada ou página vazia. O POST do perfil ausente traz `{profileId}`. Os outros 404 não trazem corpo. |
| 503 | Redis indisponível na validação do Bearer. Sem corpo. |

Os exemplos HTTP estão em `SubnoteControllerIntegrationTest`.

Ver também [notes](notes.md), [profiles](profiles.md), [relationships](relationships.md), [tokens](tokens.md), [terms](terms.md) e [comandos](../development/commands.md).
