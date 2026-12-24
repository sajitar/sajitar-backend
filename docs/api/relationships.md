# API `/relationships`

A API grava e consulta vínculos entre dois perfis.
A chave é o par `originId` e `targetId`.
O POST grava o perfil da sessão como origem.
O extremo é a origem ou o alvo do par.

A resposta traz `originId` e `targetId`.
`MASTER` também recebe `type` e `hide`.
O extremo visível recebe `type`.
`hide` fica de fora para quem não é `MASTER`.
Um terceiro que vê `ACCEPTED` recebe só os dois ids.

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
Redis indisponível responde 503 sem corpo.

## Tipo

Os valores de `type` são `PENDING`, `ACCEPTED` e `BLOCKED`.
O corpo de escrita aceita só `type`.
Um campo extra no corpo é ignorado.

O POST grava `BLOCKED` quando o corpo traz `BLOCKED`.
Outro texto grava `PENDING`.
`PENDING` no POST também grava `PENDING`.
`ACCEPTED` no POST também grava `PENDING`.
`type` omitido grava `PENDING`.

O corpo do POST pode ser omitido.
`type` nulo responde 400 `{type}`.
`hide` nasce falso.
O pedido não envia `hide`.
O gatilho `relationship_hide_on_profile_type` grava `hide` verdadeiro nos vínculos desse perfil quando o perfil entra em `READER`.
O mesmo gatilho grava `hide` falso nos vínculos desse perfil quando o perfil sai de `READER`.

## Visibilidade

`MASTER` vê todo par.
A resposta de `MASTER` inclui `type` e `hide`.
`hide` verdadeiro esconde o par de quem não é `MASTER`.

`PENDING` aparece para a origem, para o alvo e para `MASTER`.
`BLOCKED` fica oculto para o alvo.
A origem de `BLOCKED` vê o `type`.
Um terceiro não vê `BLOCKED`.
`ACCEPTED` com `hide` falso aparece para um terceiro.
Esse terceiro recebe só `originId` e `targetId`.

`VERIFY_EMAIL` na origem ou no alvo esconde o par de quem não é `MASTER`.
O par responde 404 sem corpo.
A lista omite esse par.
Uma página vazia responde 404 sem corpo.

`MASTER` no par com os dois ids responde 400.
O 400 traz `{originId}` quando a origem tem o checker.
O 400 traz `{targetId}` quando o alvo tem o checker.
A lista de `MASTER` mantém o par com `VERIFY_EMAIL`.

O perfil que bloqueou o caller some de [`/profiles`](profiles.md).
Esse efeito vale para quem não é `MASTER`.
`MASTER` continua vendo esse perfil.
A origem do bloqueio continua vendo o alvo.

## Operações

| Método | Caminho | Sucesso |
| --- | --- | --- |
| POST | `/relationships?targetId=` | 200 e o vínculo |
| GET | `/relationships` | 200 e o par ou a página |
| PATCH | `/relationships` | 200 e o vínculo |
| DELETE | `/relationships` | 204 sem corpo |

### POST `/relationships`

O `targetId` vai na query.
A origem é o perfil da sessão.
`targetId` ausente responde 400 `{targetId}`.
`targetId` igual à sessão responde 400 `{targetId}`.
Alvo ausente responde 404 sem corpo.

O par já gravado na mesma direção responde 409 sem corpo.
O sentido inverso é outro par.

Sessão `READER` responde 403 `{originId}`.
Alvo `READER` responde 404 para quem não é `MASTER`.
Alvo `READER` responde 400 `{targetId}` para `MASTER`.
`BLOCKED` contra perfil `MASTER` responde 403 `{targetId}`.
`PENDING` contra perfil `MASTER` grava o par.

`VERIFY_EMAIL` na origem ou no alvo responde 404 para quem não é `MASTER`.
O mesmo caso responde 400 para `MASTER`.
O 400 cita o extremo que tem o checker.

### GET `/relationships`

`originId` e `targetId` vão na query.
Os dois ids juntos devolvem o par.
Essa resposta não é uma página.
Os cursores não entram no par.
No par, `type` diferente do vigente responde 404 sem corpo.

Só `originId` lista pares em que o perfil é a origem.
A ordem é `target_id`.
O cursor dessa lista é `lastSeenTargetId`.
`lastSeenOriginId` é ignorado nessa lista.

Só `targetId` lista pares em que o perfil é o alvo.
A ordem é `origin_id`.
O cursor dessa lista é `lastSeenOriginId`.
`lastSeenTargetId` é ignorado nessa lista.

Sem os dois ids a resposta é 400 `{originId}` e `{targetId}`.
`type` omitido não filtra a lista.
`type` desconhecido responde 400 `{type}`.
`limit` vale 100 quando a query o omite.
`limit` vai de 1 até `sajitar.domain.validation.limit.max`.
`reverse` vale `false` quando a query o omite.

`reverse` com `true` inverte a ordem do cursor.
A página JSON traz só `content`, `precedingElements`, `followingElements` e `reverse`.
Uma página vazia responde 404 sem corpo.
Um UUID inválido responde 400.
Par ausente ou oculto responde 404 sem corpo.

### PATCH `/relationships`

`originId` e `targetId` vão na query.
O corpo traz `type`.
A origem grava `BLOCKED`.
O alvo grava `ACCEPTED`.
`PENDING` responde 400 `{type}`.
`type` omitido responde 400 `{type}`.

`type` nulo responde 400 `{type}`.
`type` desconhecido responde 400 `{type}`.
Outra transição responde 400 `{type}`.
O mesmo `type` não grava de novo.
`BLOCKED` pedido de novo pela origem mantém o par.
Em `BLOCKED`, outro pedido responde 400 `{type}`.

Id ausente responde 400.
Ids iguais respondem 400 `{originId}` e `{targetId}`.
Par ausente responde 404 sem corpo.
Quem não vê o par recebe 404 antes do corpo.

Quem vê o par e não é extremo recebe 403 antes do corpo.
Esse 403 traz `{originId}` e `{targetId}`.
A parte bloqueada recebe 404.

`VERIFY_EMAIL` segue a regra do GET para `MASTER` e para os demais.
Esse 400 ou 404 sai antes do corpo.

### DELETE `/relationships`

`originId` e `targetId` vão na query.
O DELETE não traz corpo.
Em `PENDING` ou `ACCEPTED`, a origem e o alvo excluem o par visível.
Um terceiro que vê o par responde 403.
Esse 403 traz `{originId}` e `{targetId}`.
Em `BLOCKED`, só a origem exclui.

A parte bloqueada responde 404 sem corpo.
Par ausente responde 404 sem corpo.
Id ausente responde 400.
Ids iguais respondem 400 `{originId}` e `{targetId}`.

`VERIFY_EMAIL` segue a regra do GET para `MASTER` e para os demais.

## Erros

| Status | Quando |
| --- | --- |
| 400 | Validação, UUID inválido, `type` nulo, `type` desconhecido ou transição ilegal. O corpo é um mapa de campo para mensagens. `MASTER` com `VERIFY_EMAIL` na origem ou no alvo também entra aqui. |
| 401 | Bearer ausente ou inválido. O corpo é `{token}`. |
| 403 `{originId}` | A sessão é `READER` no POST. |
| 403 `{targetId}` | O POST pede `BLOCKED` contra um perfil `MASTER`. |
| 403 | O caller vê o par e não é extremo no PATCH ou no DELETE. O corpo traz `{originId}` e `{targetId}`. |
| 404 | Par ausente, par oculto, página vazia, alvo ausente no POST, ou alvo `READER` para quem não é `MASTER`. Sem corpo. |
| 409 | O par já existe na mesma direção. Sem corpo. |
| 503 | Redis indisponível. Sem corpo. |

O OpenAPI e a collection Postman repetem estes contratos.
Os exemplos HTTP estão em `RelationshipControllerIntegrationTest`.

Ver também [profiles](profiles.md), [tokens](tokens.md), [notes](notes.md), [subnotes](subnotes.md), [terms](terms.md) e [comandos](../development/commands.md).
