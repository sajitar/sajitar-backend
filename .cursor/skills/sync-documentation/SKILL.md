---
name: sync-documentation
description: >-
  Alinha a documentação ao comportamento que o código já implementa.
  Cobre docs/api, a collection Postman, as anotações OpenAPI, o índice do
  README, os fatos de schema e de ambiente em docs/development e os
  trechos de contrato em .cursor/rules/sajitar-backend.mdc.
  Use quando um recurso for criado, removido ou modificado, quando a
  documentação divergir do código, ou quando o usuário pedir para
  atualizar, sincronizar ou alinhar a documentação.
disable-model-invocation: true
---

# Alinhar a documentação

Alinhe a documentação ao código que já existe.
Corrija só o trecho que divergir do código.

Execute só quando o pedido nomear esta skill ou for equivalente.

O estado vigente é o `working tree`.
Inclua mudança commitada e mudança ainda não commitada.

A skill executa quando o pedido nomeia `sync-documentation`.
A skill também executa com um pedido equivalente.
Os pedidos equivalentes são os três abaixo.

1. Atualize a documentação.
2. Sincronize os docs com o código.
3. A documentação não reflete a implementação.

A skill não pausa para confirmar um fato que o código já mostra.

## Fluxo

O fluxo abaixo é o mapa da skill.

```mermaid
flowchart TD
    inicio([Pedido]) --> ler[Ler código, testes e superfícies]
    ler --> conflito{Teste e controller divergem?}
    conflito -->|Sim| pular[Registrar o fato sem edição]
    conflito -->|Não| recorte[Recortar o recurso]
    pular --> recorte
    recorte --> editar[Corrigir só o trecho divergente]
    editar --> java{"Alterou *Api.java?"}
    java -->|Sim| verify[Rodar verify]
    java -->|Não| relatar[Relatar arquivos e fatos]
    verify --> relatar
```

## Limites

A fonte do comportamento é o código.
Em divergência entre Markdown e código, vale o código.
Essa precedência está em `.cursor/rules/documentacao-ste100.mdc`.

As normas abaixo permanecem.

- `docs/policies/branch_policy.md`
- `docs/policies/test_policy.md`
- `docs/policies/escrita_ste100.md`
- As proibições de `.cursor/rules/sajitar-backend.mdc`

A skill não altera uma norma para acompanhar um atalho do código.
O código que viola uma proibição gera relato.
A proibição permanece.
A norma que cita um fato desmentido pelo código recebe correção só nessa citação.

A lista Continuidade de `docs/policies/escrita_ste100.md` permanece concluída.
A skill não retoma essa lista.

O teste de integração e o controller em desacordo ficam fora da edição.
O relato registra o teste, o controller e o fato.
A execução deixa esse fato sem edição.
A execução segue para os outros fatos.

O escopo exclui os itens abaixo.

- Fica de fora a criação de recurso, rota, use case, tabela e teste.
- Fica de fora o commit, o push e o PR sem pedido explícito.
- Fica de fora a reescrita de `docs/plains/**`.
- Fica de fora a mudança de norma para seguir um atalho do código.
- Fica de fora a retomada da lista Continuidade.
- Fica de fora a edição do fato em que o teste de integração e o controller divergem.
- Ficam de fora skills, planos, YAML, templates de e-mail, bundles `i18n` e testes como alvo.
- Fica de fora o documento de API do checker.

O empacotamento fica com a skill `ship-implementation`.

## Superfícies

A skill atualiza as superfícies abaixo.

| Superfície | Quando atualizar | Estilo |
| --- | --- | --- |
| `docs/api/<recurso>.md` | Contrato HTTP do recurso | ASD-STE100. Ordem: função, idioma, autenticação, operações, erros |
| `docs/api/sajitar.postman_collection.json` | O mesmo contrato. Collection v2.1.0 | Parágrafo denso da `description` e pedidos da pasta |
| `*Api.java` | Anotações OpenAPI do contrato já implementado | O estilo de `NoteApi`, `ProfileApi`, `TokenApi` e `TermApi` |
| `README.md` | Linha do índice em Documentação | ASD-STE100 |
| `docs/development/schema_sql.md` | Fato de schema, script ou perfil Spring | ASD-STE100 |
| `docs/development/commands.md`, `docs/development/production.md` e `docs/development/production-lab-agent-prompt.md` | Fato de comando, URL, perfil ou ambiente | ASD-STE100 |
| `.cursor/rules/sajitar-backend.mdc` | Status, contrato e pacote do agregado | Prosa densa do próprio arquivo |

O teste de integração confirma o contrato.
O teste fica fora da edição.

### Regra do Cursor

A skill edita só a parte da regra cujo fato mudou.

1. Atualize a lista de agregados e a tabela de pacotes se o agregado entrou ou saiu.
2. Atualize o bullet de status em Implementação.
3. Atualize a seção `Contrato /<rota>`.
4. Atualize a lista de classes de integração em Testes se a classe entrou ou saiu.

Mantenha as proibições de arquitetura.
Mantenha o molde de teste.
Mantenha a seção JaCoCo e DoD.

O checker não tem documento em `docs/api`.
O contrato HTTP de `/checkers` fica no bullet de status.
Sem Bearer, a resposta é 401 `{token}`.
Com access válido, a resposta é 404.

## 1. Ler

A skill lê os arquivos abaixo antes de editar.

1. `.cursor/rules/documentacao-ste100.mdc`.
2. Em `docs/policies/escrita_ste100.md`, as seções Nomes técnicos, Documentos de API, Glossário e Conferência.
3. `Routes` e o controller do recurso.
4. A interface `*Api`, os DTOs e o use case.
5. A exceção de domínio e o `WebExceptionHandler`.
6. O filtro de sessão, quando o fato é autenticação.
7. O teste de integração HTTP do recurso.
8. O SQL em `util/` e `settlement/`, quando o fato é persistência.
9. O `docs/api` do recurso, a pasta Postman e o trecho da regra.

A prosa segue o glossário de `docs/policies/escrita_ste100.md`.
Não chame o perfil de usuário nem de conta.
Não chame a nota de recado.
Não chame o `sessions` de login.

## 2. Recortar

A skill aplica o primeiro critério que couber.

| Ordem | Condição | Leitura |
| --- | --- | --- |
| 1 | O pedido cita um recurso | Só esse recurso |
| 2 | O pedido pede todas as documentações | Cada constante de `Routes`, depois o índice, o schema e o ambiente |
| 3 | O pedido não recorta e há diff | O agregado do diff, por inteiro |
| 4 | O pedido não recorta e não há diff | O critério 2 |

A frase «Todas as documentações» nomeia a tabela da seção Superfícies.
A leitura cobre o recurso inteiro.
A leitura vai além do hunk do diff.

## 3. Recurso criado

1. Confirme a rota no controller e em `Routes`.
2. Crie `docs/api/<recurso>.md` no molde de `docs/api/notes.md`.
3. Siga a ordem função, idioma, autenticação, operações e erros.
4. Informe caminho, pedido, resultado e erros em cada operação.
5. Inclua a linha no índice de `README.md`.
6. Inclua a pasta na collection.
7. Nomeie a pasta com o agregado no singular, como `note` e `term`.
8. Complete as anotações OpenAPI se a interface já existir.
9. Acrescente o bullet de status na regra.
10. Acrescente a seção `Contrato /<rota>` no formato vizinho.
11. Atualize `docs/development/schema_sql.md` se houver SQL novo.
12. Aponte o OpenAPI, a collection e a classe de integração no fim, como em `docs/api/notes.md`.
13. Inclua o link cruzado nos `docs/api` vizinhos.

## 4. Recurso removido

1. Confirme a ausência da rota no controller e em `Routes`.

O passo seguinte apaga o arquivo `docs/api/<recurso>.md`.

2. Apague o `docs/api/<recurso>.md` órfão.
3. Retire a linha do índice em `README.md`.
4. Retire a pasta da collection.
5. Retire as operações OpenAPI dessa rota.
6. Retire o bullet de status na regra.
7. Retire a seção de contrato na regra.
8. Retire o link cruzado nos `docs/api` vizinhos.
9. Mantenha `docs/plains/**` como está.

## 5. Recurso modificado

As quatro superfícies são o `docs/api`, a collection, o OpenAPI e a regra.

1. Atualize cada superfície que cita o fato alterado.
2. Trate como fato o método, o caminho, o status, o corpo, a query, a autenticação e o mapa de erro.
3. Mude o fato nas quatro superfícies quando as quatro o citam.
4. Mantenha status, campo, chave de erro e comando que o código confirma.
5. Mantenha a frase que já confere com o código.
6. Mantenha o ramo de status ao editar o ramo vizinho.
7. Preserve `_postman_id` e as variáveis ainda usadas.
8. Mantenha o parágrafo denso da `description`.
9. Mantenha a collection fora do molde dos Markdown.
10. Alinhe `@Operation`, `@ApiResponse` e o schema ao controller.
11. Mantenha a regra de negócio fora da interface `*Api`.
12. Siga o texto de `NoteApi`, `ProfileApi`, `TokenApi` e `TermApi`.
13. Deixe a ASD-STE100 fora do Java e de `.cursor/rules/sajitar-backend.mdc`.
14. Siga `docs/policies/escrita_ste100.md` no Markdown novo.

### Idioma

O idioma das mensagens é a query `lang` de `QueryLangLocaleResolver`.
O idioma das mensagens aceita `en`, `pt` e `es`.
A omissão usa inglês.
O valor vazio usa inglês.
O valor fora da lista usa inglês.

A skill omite `Accept-Language` na documentação.
A skill omite a sessão HTTP na documentação.

A escolha da linha é a query `lang` de `GET /terms/current`.
A escolha da linha aceita `en`, `pt` e `es`.
A omissão devolve todas as linhas do vigente.
A resposta sem `lang` traz `id` e `contents`.
Uma `lang` inválida responde 400 `{lang}`.
A escolha da linha não cai para inglês.

## 6. Verificar

Mudança só de Markdown, da collection ou da regra dispensa `./mvnw verify`.
Alteração de `*Api.java` exige `verify` antes do relato de pronto.
No host, use o perfil `LOCAL-TEST`.
No container `sajitar-springboot`, use o perfil `DOCKER-TEST`.
O comando está em `docs/development/commands.md`.

## 7. Relatar

A resposta lista quatro grupos.

1. Arquivos alterados.
2. Fatos corrigidos.
3. Superfícies que já conferiam com o código.
4. Contradições deixadas sem edição.

O relato de pronto exige acordo entre o teste e o controller.
