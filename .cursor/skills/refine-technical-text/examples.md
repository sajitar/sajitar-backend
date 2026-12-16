# Exemplos

A skill lê regras, skills e código pertinentes antes de redigir. O rascunho sai em tópicos frasais e fica em `docs/plains/drafts/<name>.md`.

## API — resposta de escrita de perfil

**Entrada:** atualizar um usuário via PUT ou PATCH deve devolver o perfil em detalhes, como o GET de detalhes. Depois: incluir o POST.

**Arquivo:** `docs/plains/drafts/profile-write-details.md`

```markdown
## Resposta da escrita de perfil

- **POST**, **PUT** e **PATCH** de perfil respondem **200** com **`ProfileDetailsResponse`**.
  - O corpo equivale a **`GET /profiles/{id}/details`**.
  - O JSON traz `id`, `type`, `name`, `description`, `birthday`, `email` e `twoFactor`.
  - `termId` nulo fica de fora.
```

**Na conversa:** o termo usuário vira perfil. A resposta de escrita é `ProfileDetailsResponse`.

## Retificação

**Entrada:** o nome do markdown em inglês. O corpo permanece em português.

**Arquivo:** o mesmo rascunho, com o basename ajustado.

- O basename fica em inglês, em kebab-case, só com ASCII.
- A prosa do arquivo permanece em português, em tópicos frasais.

## Pedido de implementação na mesma mensagem

**Entrada:** reescreva este requisito e implemente no controller.

**Comportamento:** grava só o rascunho em `docs/plains/drafts/`. Recusa a implementação nesta skill e indica `elaborate-plan` ou `ship-implementation`.
