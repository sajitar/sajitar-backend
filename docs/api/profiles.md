# API `/profiles`

A API cria, altera, consulta e exclui perfis.
O resumo traz `id`, `type`, `name`, `nick` e `description`.
Os detalhes acrescentam `birthday`, `email` e `twoFactor`.
Nenhuma resposta traz a senha.
`POST /profiles` responde com o JSON do detalhe.
`PUT /profiles/{id}` responde com o mesmo JSON.
`PATCH /profiles/{id}` responde com o mesmo JSON.
`termId` nulo fica de fora desse JSON.

## Idioma

A query `lang` segue a regra de [`/notes`](notes.md).

## Autenticação

O access nasce em [`/tokens`](tokens.md).
O header é `Authorization: Bearer`.
O refresh não vale nesse header.

Estas rotas são públicas.

- `POST /profiles`
- `POST /profiles/password/recovery`
- `POST /profiles/password/recovery/confirm`

As outras rotas exigem access vigente no Redis.
Um Bearer ausente ou inválido responde 401 `{token}`.

`POST /profiles` trata Bearer inválido como chamada anônima.
Esse Bearer inválido não responde 401.
Bearer presente e Redis fora do ar respondem 503 sem corpo.
Só um access de caller `MASTER` grava o `type` enviado na criação.

## Tipo

O perfil tem um tipo.
`MASTER` inclui `WRITER` e `READER`.
`WRITER` inclui `READER`.
O nível não é persistido.
A omissão de `type` na criação grava `WRITER`.
Só um caller `MASTER` grava outro `type`.

## Visibilidade

`GET /profiles/{id}` esconde três casos de quem não é `MASTER`.
O perfil com checker `VERIFY_EMAIL` responde 404 sem corpo.
O `READER` de outro perfil responde 404 sem corpo.
O perfil que bloqueou o caller responde 404 sem corpo.
O próprio `READER` vê o próprio resumo.
O 404 não distingue perfil ausente de perfil oculto.

O bloqueio é um vínculo `BLOCKED`.
O perfil oculto é a origem desse vínculo.
O caller é o alvo desse vínculo.
`MASTER` continua vendo a origem.
A origem do bloqueio continua vendo o alvo.

`GET /profiles/{id}/details` mostra o perfil ao dono.
Um caller `MASTER` também vê os detalhes.
Outro caller responde 403 `{id}`.
O perfil que bloqueou o caller responde 404 sem corpo.
Esse 404 sai antes do 403.

O detalhe inclui `termId` quando o perfil aceitou um termo.
`termId` nulo fica de fora do JSON.
O resumo e a lista não incluem `termId`.
`PUT` e `PATCH` não alteram `termId`.

A lista de `GET /profiles` omite o perfil da sessão em `content` e nas contagens.
Quem não é `MASTER` não vê perfil com `VERIFY_EMAIL`.
Quem não é `MASTER` não vê `READER` alheio.
Quem não é `MASTER` não vê o perfil que o bloqueou.
O bloqueio também sai de `content`, das contagens e de `exact`.

PUT e PATCH carregam o perfil pelo `id`.
PUT e PATCH não aplicam essas omissões.

## Operações

| Método | Caminho | Sucesso |
| --- | --- | --- |
| POST | `/profiles` | 200 e os detalhes |
| POST | `/profiles/password/change` | 204 sem corpo |
| POST | `/profiles/password/recovery` | 204 sem corpo |
| POST | `/profiles/password/recovery/confirm` | 204 sem corpo |
| POST | `/profiles/email/change/current` | 204 sem corpo |
| POST | `/profiles/email/change/confirm` | 204 sem corpo |
| POST | `/profiles/email/change` | 204 sem corpo |
| POST | `/profiles/deletion` | 204 sem corpo |
| GET | `/profiles/{id}` | 200 e o resumo |
| GET | `/profiles/{id}/details` | 200 e os detalhes |
| PUT | `/profiles/{id}` | 200 e os detalhes |
| PATCH | `/profiles/{id}` | 200 e os detalhes |
| DELETE | `/profiles/{id}` | 204 sem corpo |
| GET | `/profiles` | 200 e a página |
| GET | `/profiles/{id}/relationships/origin` | 200 e a página, ou o resumo |
| GET | `/profiles/{id}/relationships/target` | 200 e a página, ou o resumo |

### POST `/profiles`

O servidor gera o `id`.
O corpo não envia o `id`.
`type` omitido ou nulo grava `WRITER`.
Caller anônimo, Bearer inválido ou caller que não é `MASTER` ignora o `type` do corpo.
Caller `MASTER` grava o `type` enviado.
A API ignora `twoFactor` extra.
`WRITER` e `READER` nascem com `twoFactor` falso e sem `SESSIONS`.
`MASTER` nasce com `twoFactor` verdadeiro.
O corpo traz `nick`.
`nick` tem no máximo 30 caracteres.
`nick` aceita só letras minúsculas, dígitos, ponto e sublinhado.
`nick` nulo responde 400 `{nick}`.
`nick` vazio ou fora desse formato responde 400 `{nick}`.
`nick` acima de 30 caracteres responde 400 `{nick}`.
A API cria o checker `VERIFY_EMAIL`.
A API envia o código de seis dígitos ao e-mail.
Falha de correio responde 503 sem corpo.
E-mail já registrado responde 409 `{email}`.
A API consulta o e-mail antes do `nick`.
`nick` já registrado responde 409 `{nick}`.

Enquanto `VERIFY_EMAIL` existir, o `sessions` e o `refresh` seguem o contrato de [`/tokens`](tokens.md).
O reenvio do código é `POST /tokens/sessions/email/verification`.

### POST `/profiles/password/change`

A rota troca a senha do perfil do Bearer.
O corpo traz `currentPassword` e `newPassword`.
`signoutAllSessions` é opcional.
`true` encerra todas as sessões antes da escrita.
Omissão ou `false` mantém as sessões.
Senhas iguais respondem 400 `{newPassword}`.
Senha atual errada responde 401 `{credentials}`.
O limite responde 429 `{credentials}` com `Retry-After`.
PUT e PATCH não trocam a senha.

### POST `/profiles/password/recovery`

A rota é pública.
O corpo traz `email`.
A API cria ou gira `CHANGE_PASSWORD`.
O giro mantém o id UUIDv7.
O prazo não reabre.
A API envia o código de seis dígitos.
O código fica só no corpo do e-mail.
A rota responde 204 também sem e-mail nestes casos.

- O e-mail não existe.
- O perfil tem `VERIFY_EMAIL`.
- O checker passou de `sajitar.profile.change-password-max-age-minutes`.

O limite responde 429 `{credentials}` com `Retry-After`.
Falha de correio responde 503 sem corpo.
A rota trata `Authorization` como ausente.

### POST `/profiles/password/recovery/confirm`

A rota é pública.
O corpo traz `email`, `code` e `newPassword`.
Código conferido encerra as sessões e grava a senha.
O `wipe` ocorre antes da escrita.
Redis fora do ar responde 503 e o perfil permanece intacto.

| `code` | Resposta |
| --- | --- |
| Ausente ou mal formado | 400 `{code}` |
| Divergente, ausente, vencido, ou e-mail inexistente | 401 `{code}` |

O 401 mantém o código vigente.
O limite responde 429 `{credentials}` com `Retry-After`.

O job interno corre a cada 5 minutos.
O job apaga `CHANGE_PASSWORD` cujo UUIDv7 passou do prazo.
O job não apaga o perfil.
O job não encerra as sessões.

### POST `/profiles/email/change/current`

A rota exige Bearer.
O corpo é vazio.
A API cria ou gira `CHANGE_EMAIL` do perfil da sessão.
O giro zera o payload.
O giro mantém o id UUIDv7.
A API envia o código ao e-mail vigente.
Perfil com `VERIFY_EMAIL` responde 403 `{email}`.
Checker vencido responde 401 `{code}` e não gira.
O prazo é `sajitar.profile.change-email-max-age-minutes`.
O limite responde 429 `{credentials}` com `Retry-After`.
Falha de correio responde 503 sem corpo.

### POST `/profiles/email/change/confirm`

A rota exige Bearer.
O corpo traz `code` e `newEmail`.
A etapa exige payload nulo e código igual ao vigente.
A API grava `newEmail` no payload.
A API gira o código e envia o novo só para esse endereço.
O e-mail do perfil ainda não muda.

| Caso | Resposta |
| --- | --- |
| `code` mal formado | 400 `{code}` |
| `newEmail` mal formado ou igual ao vigente | 400 `{newEmail}` |
| Código divergente, ausente, vencido ou payload já preenchido | 401 `{code}` |
| `newEmail` de outro perfil | 409 `{email}` |

O 401 não gira o código.
O 409 não consome o código.
O limite responde 429 `{credentials}` com `Retry-After`.
Falha de correio responde 503 sem corpo.

### POST `/profiles/email/change`

A rota exige Bearer.
O corpo traz `code`.
Só o código enviado ao e-mail novo conclui a troca.
Payload presente e código conferido trocam o e-mail.
A API encerra as sessões antes da escrita.
A API apaga o checker depois da gravação.
Payload nulo ou código divergente responde 401 `{code}`.
E-mail de outro perfil responde 409 `{email}` e preserva o checker.
O limite responde 429 `{credentials}` com `Retry-After`.
Redis fora do ar responde 503 e o e-mail permanece o vigente.

O mesmo job de 5 minutos apaga `CHANGE_EMAIL` vencido.
O job não apaga o perfil.
O job não encerra as sessões.

### POST `/profiles/deletion`

A rota exige Bearer.
O corpo é vazio.
A API cria ou gira `DELETE_PROFILE`.
O giro mantém o id UUIDv7 e não reabre o prazo.
A API envia o código ao e-mail vigente.
Perfil com `VERIFY_EMAIL` responde 403 `{email}`.
Checker vencido responde 401 `{code}` e não gira.
O prazo é `sajitar.profile.delete-profile-max-age-minutes`.
O limite responde 429 `{credentials}` com `Retry-After`.
Falha de correio responde 503 sem corpo.

### DELETE `/profiles/{id}`

A rota exige Bearer e o corpo `{code}`.
O `id` da URL tem de ser o `profileId` da sessão.
A regra vale também para caller `MASTER`.
Outro `id` responde 403 `{id}` sem consultar o repositório.
O próprio `id` ausente responde 404 sem corpo.
A exclusão não é idempotente.

| `code` | Resposta |
| --- | --- |
| Ausente ou mal formado | 400 `{code}` |
| Divergente, ausente ou vencido | 401 `{code}` |
| Perfil ainda com `VERIFY_EMAIL` | 403 `{email}` |
| Conferido | 204, depois do `wipe` e do DELETE |

Os checkers desse `profile_id` saem no `ON DELETE CASCADE`.
O limite responde 429 `{credentials}` com `Retry-After`.

O mesmo job de 5 minutos apaga `DELETE_PROFILE` vencido.
O job não apaga o perfil.
O job não encerra as sessões.

### PUT `/profiles/{id}`

O `id` fica só na URL.
`type` e `twoFactor` são obrigatórios.
`email` extra é ignorado.
O e-mail muda só por `POST /profiles/email/change/current`.

`name`, `nick`, `description` e `birthday` só o próprio perfil grava.
Caller alheio, inclusive `MASTER`, responde 403 `{id}`.
`nick` é obrigatório e segue o formato do POST.
O mesmo `nick` não é uma troca.
`nick` já registrado responde 409 `{nick}`.
A API faz essa consulta depois da regra de dono, do `type` e da senha.
`nick` inválido responde 400 antes do 403.

`twoFactor` o próprio perfil grava.
Caller `MASTER` grava `twoFactor` de alvo `WRITER` ou `READER`.
`twoFactor` de outro `MASTER` responde 403 `{id}`.
Estado `MASTER` com `twoFactor` falso responde 400 `{twoFactor}`.
Gravar `twoFactor` falso apaga o `SESSIONS`, se existir.

Só caller `MASTER` troca o `type` para outro valor.
Outro caller responde 403 `{type}`.
O mesmo `type` responde 200.

Cruzar `MASTER` exige `password` do caller.
Cruzar `MASTER` é promover alguém a `MASTER` ou rebaixar um `MASTER`.
Senha ausente ou mal formada responde 400 `{password}`.
Senha errada responde 401 `{credentials}`.
O limite responde 429 `{credentials}` com `Retry-After`.
Fora dessa fronteira, a senha extra é ignorada.
`WRITER` para `READER` e o inverso ficam fora da fronteira.

### PATCH `/profiles/{id}`

Campo omitido permanece.
`nick` omitido mantém o vigente.
`nick` nulo responde 400 `{nick}`.
`nick` presente segue a regra do PUT.
`type` omitido ou nulo mantém o vigente.
`twoFactor` omitido mantém o valor.
`twoFactor` nulo responde 400 `{twoFactor}`.
`"description": null` limpa a descrição.
`name` ou `birthday` nulos respondem 400.
As regras de dono, `twoFactor`, `type` e senha de `MASTER` são as do PUT.
Estado resultante `MASTER` com `twoFactor` falso responde 400 `{twoFactor}`.
`email` extra é ignorado.

### GET `/profiles`

A lista pagina por cursor.
A query aceita `name`, `nick`, `exact`, `type`, `verified`, `lastSeenName`, `lastSeenNick`, `lastSeenId`, `limit` e `reverse`.
Sem `name` e sem `nick`, a ordem é o nome purificado e o `id`.
`name` com texto filtra por trecho do nome.
`nick` com texto filtra por trecho do `nick`.
O trecho de `nick` usa `purify` e ordena por `nick` e `id`.
`exact` verdadeiro exige `nick` com texto.
`exact` verdadeiro devolve o resumo do perfil.
O JSON traz `id`, `type`, `name`, `nick` e `description`.
Essa resposta não é uma página.
Sem perfil visível, a busca exata responde 404 sem corpo.
`exact` verdadeiro ignora `limit`, `reverse` e os cursores.
A igualdade também usa `purify`.
`name` com texto e `nick` com texto respondem 400 `{nick}`.
`name` com texto e `exact` verdadeiro respondem 400 `{exact}`.
`exact` verdadeiro sem `nick` utilizável responde 400 `{nick}`.
`nick` em branco não filtra.
`name` em branco não filtra.
`exact` falso ou omitido não conflita com `name`.
O cursor do nome é `lastSeenName` mais `lastSeenId`.
O cursor do trecho de `nick` é `lastSeenNick` mais `lastSeenId`.
`exact` verdadeiro não monta cursor.
`lastSeenNick` inválido no cursor completo responde 400 `{lastSeenNick}`.
Cursor incompleto não valida `lastSeenNick`.
`exact` que não é booleano responde 400 `{exact}`.
`limit` vale 100 quando a query o omite.
`limit` vai de 1 até `sajitar.domain.validation.limit.max`.
`reverse` vale `false` quando a query o omite.
A página traz `content`, `precedingElements`, `followingElements` e `reverse`.
Página vazia responde 404 sem corpo.

Caller `MASTER` filtra `type` com `MASTER`, `WRITER` ou `READER`.
`type` omitido lista todos os tipos visíveis.
Quem não é `MASTER` e envia `type` responde 403 `{type}`.
Valor desconhecido responde 400 `{type}`.

Caller `MASTER` filtra `verified`.
`true` lista perfil sem `VERIFY_EMAIL`.
`false` lista só perfil com esse checker.
`verified` omitido lista os dois conjuntos.
Quem não é `MASTER` e envia `verified` responde 403 `{verified}`.
Valor que não é booleano responde 400 `{verified}`.

### GET `/profiles/{id}/relationships/origin`

A rota lista os perfis-alvo de um perfil.
O `{id}` é a origem do vínculo.
A lista traz o perfil do alvo.
O contexto não entra na própria lista.
A consulta repete `name`, `nick`, `exact`, `limit`, `reverse` e os cursores de `GET /profiles`.
A consulta acrescenta `profileType` e `relationshipType`.
`verified` não entra nesta consulta.

`profileType` aceita `MASTER`, `WRITER` ou `READER`.
`profileType` filtra o tipo do perfil ligado.
Só o caller `MASTER` envia `profileType`.
Quem não é `MASTER` e envia `profileType` responde 403 `{profileType}`.
Esse 403 sai antes do 404 de contexto oculto.
Valor desconhecido responde 400 `{profileType}`.
`profileType` em branco não filtra.

`relationshipType` aceita `PENDING`, `ACCEPTED` ou `BLOCKED`.
`relationshipType` filtra o tipo do vínculo.
`relationshipType` omitido não filtra.
`relationshipType` em branco não filtra.
Valor desconhecido responde 400 `{relationshipType}`.
O filtro obedece à visibilidade do vínculo.
Um terceiro que não é `MASTER` e pede `BLOCKED` não recebe o par.

A ordenação sem `nick` usa o nome purificado e o `id`.
A busca por trecho de `nick` ordena por `nick` e `id`.
`exact` verdadeiro devolve o resumo de um perfil ligado.
`exact` verdadeiro ignora `limit`, `reverse` e os cursores.
Sem resultado, a busca exata responde 404 sem corpo.
Página vazia responde 404 sem corpo.
`name` com texto e `nick` com texto respondem 400 `{nick}`.
`name` com texto e `exact` verdadeiro respondem 400 `{exact}`.
`exact` verdadeiro sem `nick` utilizável responde 400 `{nick}`.

O `{id}` ausente responde 404 sem corpo.
UUID inválido no `{id}` responde 400 `{id}`.
O `{id}` oculto responde 404 sem corpo.
Esse 404 segue o resumo de `GET /profiles/{id}`.
Quem não é `MASTER` não vê contexto com `VERIFY_EMAIL`.
Quem não é `MASTER` não vê contexto `READER` alheio.
Quem não é `MASTER` não vê contexto que o bloqueou.
O próprio perfil vale como contexto.
O caller `MASTER` vê esses contextos.
A rota não lê a página quando o contexto está oculto.

Quem não é `MASTER` não vê perfil ligado com `VERIFY_EMAIL`.
Quem não é `MASTER` não vê `READER` alheio ligado.
Quem não é `MASTER` não vê a origem de um `BLOCKED` contra si.
O caller `MASTER` vê esses perfis.
A origem de um `BLOCKED` vê o alvo.
A lista inclui o caller quando ele é o perfil ligado.

O vínculo segue `GET /relationships`.
`hide` verdadeiro esconde o vínculo de quem não é `MASTER`.
`PENDING` aparece para a origem, para o alvo e para o `MASTER`.
`BLOCKED` fica oculto para o alvo e para um terceiro que não é `MASTER`.
`ACCEPTED` com `hide` falso aparece para um terceiro.
Um extremo com `VERIFY_EMAIL` esconde o vínculo de quem não é `MASTER`.

Bearer ausente ou inválido responde 401 `{token}`.
Redis fora do ar responde 503 sem corpo.

### GET `/profiles/{id}/relationships/target`

A rota lista os perfis-origem de um perfil.
O `{id}` é o alvo do vínculo.
A lista traz o perfil da origem.
Filtros, página, visibilidade e erros repetem a rota `/origin`.

## Erros

| Status | Quando |
| --- | --- |
| 400 | Validação. O corpo é um mapa de campo para mensagens. |
| 400 `{nick}` | `nick` nulo, vazio, longo, fora do formato, exigido por `exact`, ou enviado com `name` |
| 400 `{exact}` | `exact` inválido, ou `exact` verdadeiro junto de `name` |
| 400 `{lastSeenNick}` | Cursor completo de `nick` com `lastSeenNick` inválido |
| 400 `{profileType}` | `profileType` desconhecido na leitura de perfis ligados |
| 400 `{relationshipType}` | `relationshipType` desconhecido na leitura de perfis ligados |
| 400 `{id}` | UUID inválido no `{id}` |
| 401 `{token}` | Bearer ausente ou inválido nas rotas protegidas |
| 401 `{credentials}` | Senha atual errada, ou senha do caller errada ao cruzar `MASTER` |
| 401 `{code}` | Código divergente, checker ausente ou checker vencido |
| 403 `{email}` | `VERIFY_EMAIL` na troca de e-mail ou na exclusão |
| 403 `{type}` | `type` diferente do vigente por quem não é `MASTER`, ou `type` na lista |
| 403 `{profileType}` | `profileType` na leitura de perfis ligados por quem não é `MASTER` |
| 403 `{verified}` | `verified` na lista por quem não é `MASTER` |
| 403 `{id}` | Detalhes de outro perfil, `name`, `nick`, `description` ou `birthday` de outro perfil, ou DELETE de outro id |
| 404 | Perfil ausente, página vazia, contexto oculto na leitura de perfis ligados, ou perfil oculto no GET. O oculto inclui `VERIFY_EMAIL`, `READER` alheio e a origem de um `BLOCKED` contra o caller. Sem corpo. |
| 409 `{email}` | E-mail já registrado na criação ou na troca |
| 409 `{nick}` | `nick` já registrado |
| 429 `{credentials}` | Limite do escopo `CREDENTIALS`, com `Retry-After` |
| 503 | Redis indisponível no `wipe` ou na rota protegida, ou correio indisponível no envio |

O OpenAPI e a collection Postman repetem estes contratos.
Os exemplos HTTP estão em `ProfileControllerIntegrationTest`.

Ver também [relationships](relationships.md), [tokens](tokens.md), [notes](notes.md), [subnotes](subnotes.md), [terms](terms.md) e [comandos](../development/commands.md).
