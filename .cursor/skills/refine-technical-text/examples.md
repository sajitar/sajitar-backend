# Exemplos

A skill lê regras, skills e código pertinentes antes de redigir. O rascunho sai em tópicos frasais e fica em `docs/plains/drafts/<name>.md`.

## Modelo de estilo

O trecho abaixo é só forma. Não é requisito vigente.

```markdown
## Modificações futuras em `note`

- O agregado usa `PUBLIC`, `PROTECTED` e `PRIVATE` na **leitura**.
  - **PUBLIC** fica visível a qualquer cliente com access válido.
  - **PROTECTED** cujo autor é o `targetId` de um vínculo **ACCEPTED** fica visível a cada `originId` desse vínculo e ao próprio autor.
  - **PRIVATE** fica só para o dono na leitura.
  - Quem não tiver direito recebe **404 sem corpo**, no espírito de recurso ausente ou oculto.
    - O tipo da nota não responde **403**.
- Perfil oculto, bloqueio e `hide` valem para o leitor alheio que não é **MASTER**, em qualquer `type`.
  - No bloqueio, a nota alheia some para os dois extremos: o bloqueador não vê a nota do bloqueado, e o bloqueado não vê a nota do bloqueador.
  - O autor continua lendo e escrevendo a própria nota.
- A **escrita** permanece do dono.
  - POST só com o `profileId` da sessão.
  - PUT, PATCH e DELETE só o autor, inclusive com `hide` verdadeiro.
  - Um **MASTER** não edita nota alheia.
```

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
