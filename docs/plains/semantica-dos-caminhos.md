# Semântica dos caminhos

Este arquivo planeja a troca dos caminhos HTTP.
O objetivo é a leitura do fluxo na URL.
O método de cada operação permanece.
O corpo permanece.
O status permanece.
A autenticação permanece.

Cada linha da tabela troca um caminho.
Só o caminho novo responde.
O caminho antigo fica sem mapeamento.
Uma rota sem linha na tabela permanece.

## Modelo

A árvore mostra o caminho completo.
A rota sem troca leva a marca permanece.

```mermaid
flowchart TD
    profiles["/profiles"]
    profiles --> password["/profiles/password"]
    password --> pwChange["POST /profiles/password/change"]
    password --> pwRecovery["POST /profiles/password/recovery permanece"]
    pwRecovery --> pwConfirm["POST /profiles/password/recovery/confirm"]
    profiles --> email["/profiles/email/change"]
    email --> emailCurrent["POST /profiles/email/change/current"]
    email --> emailConfirm["POST /profiles/email/change/confirm"]
    email --> emailFinish["POST /profiles/email/change permanece"]
    tokens["/tokens/sessions"]
    tokens --> openSession["POST /tokens/sessions"]
    tokens --> listSession["GET /tokens/sessions"]
    tokens --> refreshSession["POST /tokens/sessions/refresh"]
    tokens --> signOutSession["POST /tokens/sessions/signout"]
    tokens --> verification["POST /tokens/sessions/email/verification"]
    tokens --> twoFactor["POST /tokens/sessions/two-factor"]
```

| Operação | Método | Caminho atual | Caminho novo |
| --- | --- | --- | --- |
| Trocar a própria senha | POST | `/profiles/password` | `/profiles/password/change` |
| Confirmar a recuperação da senha | POST | `/profiles/password/confirm` | `/profiles/password/recovery/confirm` |
| Pedir o código no e-mail vigente | POST | `/profiles/email/recovery` | `/profiles/email/change/current` |
| Confirmar o e-mail novo | POST | `/profiles/email/confirm` | `/profiles/email/change/confirm` |
| Abrir a sessão | POST | `/tokens/signin` | `/tokens/sessions` |
| Renovar o par | POST | `/tokens/refresh` | `/tokens/sessions/refresh` |
| Listar as sessões | GET | `/tokens` | `/tokens/sessions` |
| Encerrar as sessões | POST | `/tokens/signout` | `/tokens/sessions/signout` |
| Reenviar o código de verificação | POST | `/tokens/verification` | `/tokens/sessions/email/verification` |
| Pedir o código do segundo fator | POST | `/tokens/authentication` | `/tokens/sessions/two-factor` |

`POST /profiles/password/recovery` permanece.
`POST /profiles/email/change` permanece.
As demais rotas sem linha permanecem.

## Regras

Uma substituição usa o caminho inteiro da linha.
A linha mais longa entra antes da linha mais curta.
O prefixo `/profiles` permanece.
O prefixo `/tokens` permanece.

O use case fora da tabela do checker permanece.
O comando fora dessa tabela permanece.
A porta permanece.
O SQL fora de `util/enums.sql` permanece.
Os campos de cada record permanecem.
O método `toCommand` permanece.
O comando devolvido por `toCommand` permanece.
O arquivo do record leva o nome do tipo.
O arquivo da anotação leva o nome do tipo.

| Peça atual | Peça nova | Onde |
| --- | --- | --- |
| `postPassword` | `postPasswordChange` | `ProfileApi` e `ProfileController` |
| `ChangeOwnPasswordRequest` | `PasswordChangeRequest` | record |
| `ChangeOwnPasswordErrorResponses` | `PasswordChangeErrorResponses` | anotação |
| `postPasswordConfirm` | `postPasswordRecoveryConfirm` | `ProfileApi` e `ProfileController` |
| `ConfirmPasswordRecoveryRequest` | `PasswordRecoveryConfirmRequest` | record |
| `ConfirmPasswordRecoveryErrorResponses` | `PasswordRecoveryConfirmErrorResponses` | anotação |
| `postEmailRecovery` | `postEmailChangeCurrent` | `ProfileApi` e `ProfileController` |
| `RequestChangeEmailErrorResponses` | `EmailChangeCurrentErrorResponses` | anotação |
| `postEmailConfirm` | `postEmailChangeConfirm` | `ProfileApi` e `ProfileController` |
| `ConfirmChangeEmailRequest` | `EmailChangeConfirmRequest` | record |
| `ConfirmChangeEmailErrorResponses` | `EmailChangeConfirmErrorResponses` | anotação |
| `postSignIn` | `postSessions` | `TokenApi` e `TokenController` |
| `SignInRequest` | `SessionsRequest` | record |
| `SignInErrorResponses` | `SessionsErrorResponses` | anotação |
| `postRefresh` | `postSessionsRefresh` | `TokenApi` e `TokenController` |
| `RefreshRequest` | `SessionsRefreshRequest` | record |
| `RefreshErrorResponses` | `SessionsRefreshErrorResponses` | anotação |
| `getSessions` | `getSessions` | `TokenApi` e `TokenController` |
| `postSignOut` | `postSessionsSignOut` | `TokenApi` e `TokenController` |
| `SignOutRequest` | `SessionsSignOutRequest` | record |
| `SignOutErrorResponses` | `SessionsSignOutErrorResponses` | anotação |
| `postVerification` | `postSessionsEmailVerification` | `TokenApi` e `TokenController` |
| `VerificationRequest` | `SessionsEmailVerificationRequest` | record |
| `VerificationErrorResponses` | `SessionsEmailVerificationErrorResponses` | anotação |
| `postAuthentication` | `postSessionsTwoFactor` | `TokenApi` e `TokenController` |
| `AuthenticationRequest` | `SessionsTwoFactorRequest` | record |
| `AuthenticationErrorResponses` | `SessionsTwoFactorErrorResponses` | anotação |

`postEmailChangeCurrent` permanece sem record de pedido.
`getSessions` permanece sem record de pedido.
`RecoverPasswordRequest` permanece.
`RecoverPasswordErrorResponses` permanece.
`ChangeEmailRequest` permanece.
`ChangeEmailErrorResponses` permanece.

O matcher público usa o método POST.
`GET /tokens/sessions` permanece na cadeia autenticada.
`POST /profiles/password/change` permanece fora do matcher público.
`POST /tokens/sessions/signout` permanece fora do matcher público.

| Método | Caminho no matcher público | Situação |
| --- | --- | --- |
| POST | `/profiles/password/recovery` | permanece |
| POST | `/profiles/password/recovery/confirm` | substitui `/profiles/password/confirm` |
| POST | `/tokens/sessions` | substitui `/tokens/signin` |
| POST | `/tokens/sessions/refresh` | substitui `/tokens/refresh` |
| POST | `/tokens/sessions/email/verification` | substitui `/tokens/verification` |
| POST | `/tokens/sessions/two-factor` | substitui `/tokens/authentication` |

A cobertura JaCoCo permanece em 100%.
A prosa nova de `docs/api` segue a STE100.
A prosa nova de `docs/development/commands.md` segue a STE100.
O arquivo `.cursor/rules/sajitar-backend.mdc` conserva o próprio estilo.

A palavra `signin` vira `sessions` no texto OpenAPI.
A mesma troca vale para `docs/api`, para `docs/development/commands.md` e para a regra do editor.
A mesma troca vale para `docs/development/schema_sql.md`.
A mesma troca vale para `docs/policies/test_policy.md`.
A troca usa a palavra `signin` em minúsculas.
O tipo `SIGN_IN` vira `SESSIONS`.
`signout` permanece.

| Peça atual | Peça nova |
| --- | --- |
| `Checker.Type.SIGN_IN` | `SESSIONS` |
| rótulo em `util/enums.sql` | `SESSIONS` |
| `SignInMail` | `SessionsMail` |
| `mail.sign-in` | `mail.sessions` |
| `sign-in-max-age-minutes` | `sessions-max-age-minutes` |
| `signInMaxAgeMinutes` | `sessionsMaxAgeMinutes` |
| `SignInTokenUseCase` | `SessionsTokenUseCase` |
| `SignInTokenCommand` | `SessionsTokenCommand` |
| `RequestSignInCodeUseCase` | `RequestSessionsCodeUseCase` |
| `RequestSignInCodeCommand` | `RequestSessionsCodeCommand` |
| `PurgeExpiredSignInCheckersUseCase` | `PurgeExpiredSessionsCheckersUseCase` |
| parâmetro `signIn` em `CheckerJpaRepository` | `sessions` |

| Texto atual | Texto novo |
| --- | --- |
| Confirm this sign-in | Confirm this access |
| Your sign-in code is {0}. | Your access code is {0}. |
| finish signing in | finish the access |
| a Sajitar sign-in asked for a two-factor code | a Sajitar access asked for a two-factor code |
| no signin | no sessions |
| sign-in-max-age-minutes must be greater than 0 | sessions-max-age-minutes must be greater than 0 |
O atributo `name` de `@Schema` repete o nome do record.
Não grave `operationId`.
O valor publicado acompanha o método novo.

| Frase atual | Frase nova |
| --- | --- |
| Não chame o `signin` de login. | Não chame o `sessions` de login. |

| Local | Trecho atual | Trecho novo |
| --- | --- | --- |
| `ProfileApi`, criação | `signin` e `refresh` | `sessions` e `refresh` |
| `ProfileApi`, criação | no `signin` | no `sessions` |
| `ProfileApi`, criação | `POST /tokens/verification` | `POST /tokens/sessions/email/verification` |
| `ProfileApi`, criação | `POST /tokens/authentication` | `POST /tokens/sessions/two-factor` |
| `ProfileApi`, recuperação | o mesmo do `signin` | o mesmo do `sessions` |
| `TokenApi`, reenvio | o mesmo do `signin` | o mesmo do `sessions` |
| `TokenApi`, segundo fator | o mesmo do `signin` | o mesmo do `sessions` |
| `TokenApi`, encerramento | limite do `signin` | limite do `sessions` |
| `SessionsRequest`, campo `code` | no `signin` quando | no `sessions` quando |
| `SessionsRefreshRequest`, campo `refreshToken` | no `signin` ou | no `sessions` ou |
| `UpdateProfileRequest`, campo `twoFactor` | o `signin` por | o `sessions` por |
| `ProfileDetailsResponse`, campo `twoFactor` | o `signin` por | o `sessions` por |

| `name` atual | `name` novo |
| --- | --- |
| `SignInRequest` | `SessionsRequest` |
| `RefreshRequest` | `SessionsRefreshRequest` |
| `SignOutRequest` | `SessionsSignOutRequest` |
| `VerificationRequest` | `SessionsEmailVerificationRequest` |
| `AuthenticationRequest` | `SessionsTwoFactorRequest` |

## Casos de uso

O ator de cada caso é o perfil.
O diagrama de cada fluxo fica na seção Fluxos.
O use case fora da tabela do checker permanece.

### Trocar a própria senha

`POST /profiles/password/change` troca a senha do perfil autenticado.
O método `postPasswordChange` declara essa rota.
O record é `PasswordChangeRequest`.
A anotação é `PasswordChangeErrorResponses`.
`ChangeOwnPasswordUseCase` permanece.
`POST /profiles/password` fica sem mapeamento.

### Confirmar a recuperação da senha

`POST /profiles/password/recovery/confirm` confirma a senha nova.
A rota é pública.
O método `postPasswordRecoveryConfirm` declara essa rota.
O record é `PasswordRecoveryConfirmRequest`.
A anotação é `PasswordRecoveryConfirmErrorResponses`.
`ConfirmPasswordRecoveryUseCase` permanece.
`POST /profiles/password/confirm` fica sem mapeamento.

### Pedir o código no e-mail vigente

`POST /profiles/email/change/current` pede o código ao e-mail vigente.
A rota exige Bearer.
O método `postEmailChangeCurrent` declara essa rota.
Esta rota permanece sem record de pedido.
A anotação é `EmailChangeCurrentErrorResponses`.
`RequestChangeEmailUseCase` permanece.
`POST /profiles/email/recovery` fica sem mapeamento.

### Confirmar o e-mail novo

`POST /profiles/email/change/confirm` grava o e-mail novo no payload.
A rota exige Bearer.
O método `postEmailChangeConfirm` declara essa rota.
O record é `EmailChangeConfirmRequest`.
A anotação é `EmailChangeConfirmErrorResponses`.
`ConfirmChangeEmailUseCase` permanece.
`POST /profiles/email/confirm` fica sem mapeamento.

### Abrir a sessão

`POST /tokens/sessions` abre a sessão.
A rota é pública.
O método `postSessions` declara essa rota.
O record é `SessionsRequest`.
A anotação é `SessionsErrorResponses`.
`SessionsTokenUseCase` substitui `SignInTokenUseCase`.
`POST /tokens/signin` fica sem mapeamento.

### Renovar o par

`POST /tokens/sessions/refresh` renova o par na mesma sessão.
A rota é pública.
O método `postSessionsRefresh` declara essa rota.
O record é `SessionsRefreshRequest`.
A anotação é `SessionsRefreshErrorResponses`.
`RefreshTokenUseCase` permanece.
`POST /tokens/refresh` fica sem mapeamento.

### Listar as sessões

`GET /tokens/sessions` lista as sessões ativas do perfil.
A rota exige Bearer.
O método `getSessions` declara essa rota.
Esta rota permanece sem record de pedido.
`ListSessionsUseCase` permanece.
`GET /tokens` fica sem mapeamento.

### Encerrar as sessões

`POST /tokens/sessions/signout` encerra o lote de sessões.
A rota exige Bearer.
O método `postSessionsSignOut` declara essa rota.
O record é `SessionsSignOutRequest`.
A anotação é `SessionsSignOutErrorResponses`.
`SignOutTokenUseCase` permanece.
`POST /tokens/signout` fica sem mapeamento.

### Reenviar o código de verificação

`POST /tokens/sessions/email/verification` reenvia o código de `VERIFY_EMAIL`.
A rota é pública.
O método `postSessionsEmailVerification` declara essa rota.
O record é `SessionsEmailVerificationRequest`.
A anotação é `SessionsEmailVerificationErrorResponses`.
`ResendVerifyEmailUseCase` permanece.
`POST /tokens/verification` fica sem mapeamento.

### Pedir o código do segundo fator

`POST /tokens/sessions/two-factor` pede o código de `SESSIONS`.
A rota é pública.
O método `postSessionsTwoFactor` declara essa rota.
O record é `SessionsTwoFactorRequest`.
A anotação é `SessionsTwoFactorErrorResponses`.
`RequestSessionsCodeUseCase` substitui `RequestSignInCodeUseCase`.
`POST /tokens/authentication` fica sem mapeamento.

## Fluxos

Os diagramas mostram a ordem dos caminhos.
O corpo de cada use case permanece.
O diagrama não redesenha o use case.

### Senha

A troca autenticada ocupa um caminho.
A recuperação ocupa o outro caminho.
A confirmação segue o pedido.

```mermaid
flowchart TD
    perfil((Perfil))
    perfil --> troca["POST /profiles/password/change"]
    perfil --> pedido["POST /profiles/password/recovery"]
    pedido --> confirma["POST /profiles/password/recovery/confirm"]
```

### E-mail

O primeiro passo zera o payload.
O segundo passo grava o payload.
O terceiro passo grava o e-mail do perfil.
`POST /profiles/email/change` permanece como terceiro passo.

```mermaid
flowchart TD
    perfil((Perfil))
    perfil --> atual["POST /profiles/email/change/current"]
    atual --> confirma["POST /profiles/email/change/confirm"]
    confirma --> conclui["POST /profiles/email/change"]
```

### Sessão

O pedido de código é opcional antes da abertura.
A seta pontilhada liga esse pedido à abertura.
A lista, a renovação e o encerramento seguem a sessão aberta.

```mermaid
flowchart TD
    perfil((Perfil))
    perfil --> verificar["POST /tokens/sessions/email/verification"]
    perfil --> fator["POST /tokens/sessions/two-factor"]
    perfil --> abrir["POST /tokens/sessions"]
    verificar -.-> abrir
    fator -.-> abrir
    abrir --> listar["GET /tokens/sessions"]
    abrir --> renovar["POST /tokens/sessions/refresh"]
    abrir --> sair["POST /tokens/sessions/signout"]
```

## Plano

Siga este plano na ordem numerada. Conclua a etapa atual antes da etapa seguinte. Inclua os testes do código da etapa. A execução deste arquivo obedece a este plano.

A etapa 3 cobre os testes do código das etapas 1 e 2.

### Etapa 1. Checker

1. Aplique a tabela do checker.
2. Atualize cada referência a essas peças.
3. Atualize o YAML que declara a propriedade.
4. Atualize as três bundles `messages*.properties`.
5. Mantenha a porta.
6. Mantenha o outro use case e o outro comando.
7. Mantenha o outro SQL.
8. Dê ao arquivo o nome do tipo.
9. Aplique a tabela do texto do correio e do comentário de `Session`.

### Etapa 2. Contrato HTTP

1. Troque o mapeamento em `ProfileApi`.
2. Aplique a tabela de caminhos de `/profiles`.
3. Renomeie o método, o record e a anotação dessa tabela.
4. Atualize cada texto OpenAPI que cita um caminho da tabela.
5. Troque a palavra `signin` por `sessions` na tabela OpenAPI.
6. Troque o tipo `SIGN_IN` por `SESSIONS` no texto OpenAPI.
7. Faça o atributo `name` de `@Schema` repetir o record.
8. Não grave `operationId`.
9. Troque o mapeamento em `TokenApi`.
10. Aplique a tabela de caminhos de `/tokens`.
11. Renomeie o método, o record e a anotação dessa tabela.
12. Atualize o matcher público em `RequestFilterConfiguration`.
13. Mantenha `POST /profiles/password/recovery` nesse matcher.
14. Mantenha `GET /tokens/sessions` na cadeia autenticada.
15. Remova o mapeamento do caminho antigo.
16. Mantenha o use case fora da tabela do checker.
17. Mantenha a porta e o outro SQL.
18. Mantenha os campos de cada record.
19. Mantenha o método `toCommand` e o comando que ele devolve.
20. Dê ao arquivo de cada record o nome do tipo.
21. Dê ao arquivo de cada anotação o nome do tipo.

### Etapa 3. Testes

1. Atualize `ProfileControllerIntegrationTest` para o caminho novo.
2. Atualize `TokenControllerIntegrationTest` para o caminho novo.
3. Atualize `ProfileResponseTest` para o tipo novo.
4. Atualize `TokenContractTest` para o tipo novo.
5. Atualize o `@DisplayName` que cita o caminho antigo ou o tipo antigo.
6. Atualize o teste que cita uma peça da tabela do checker.
7. Atualize o teste que cita o texto antigo do correio.
8. Mantenha a cobertura JaCoCo em 100%.
9. Rode `SPRING_PROFILES_ACTIVE="LOCAL-TEST" ./mvnw verify`.

### Etapa 4. Documentação

1. Atualize `docs/api/profiles.md` com a tabela de caminhos.
2. Atualize `docs/api/tokens.md` com a tabela de caminhos.
3. Atualize `docs/api/notes.md` com a tabela de caminhos.
4. Atualize `docs/api/terms.md` com a tabela de caminhos.
5. Atualize `docs/development/commands.md` com a tabela de caminhos.
6. Siga a STE100 em `docs/api` e em `docs/development/commands.md`.
7. Atualize `.cursor/rules/sajitar-backend.mdc` com a tabela de caminhos.
8. Conserve o estilo desse arquivo de regra.
9. Troque a palavra `signin` por `sessions` em `docs/api`.
10. Aplique a mesma troca em `docs/development/commands.md`.
11. Aplique a mesma troca na regra do editor.
12. Aplique a mesma troca em `docs/development/schema_sql.md`.
13. Aplique a mesma troca em `docs/policies/test_policy.md`.
14. Troque o tipo `SIGN_IN` por `SESSIONS` nesses documentos.
15. Troque a linha Entrada do glossário em `docs/policies/escrita_ste100.md`.
16. Use o termo `sessions` nessa linha.
17. Use o caminho `POST /tokens/sessions` nessa linha.
18. Mantenha o termo `signout`.
19. Aponte `signout` para `POST /tokens/sessions/signout`.
20. Mantenha o termo `refresh`.
21. Aponte `refresh` para `POST /tokens/sessions/refresh`.
22. Apague a frase atual da tabela de frases.
23. Grave a frase nova dessa tabela.
