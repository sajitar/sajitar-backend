# Exemplos

Entrada informal e saída esperada (trecho). A skill **sempre** lê regras, skills e código pertinentes neste repositório antes de redigir, mesmo quando o texto do usuário não cita o projeto.

## API — resposta de escrita de perfil

**Entrada (usuário):**  
“atualizar um usuário via PUT ou PATCH a requisição deve retorná-lo em detalhes no corpo de resposta, tal qual é ao obter um GET do perfil em detalhes.” (+ depois: incluir POST)

**Saída (normativo, trecho):**  
Status perfil: `POST`/`PUT`/`PATCH` de perfil → **200** + **`ProfileDetailsResponse`** (`id`, `type`, `name`, `description`, `birthday`, `email`, `twoFactor`, `termId` omitido se nulo), equivalente ao **`GET /profiles/{id}/details`**.

**Correções típicas:** usuário → perfil; resumo atual → `ProfileDetailsResponse` em vez de `ProfileSummaryResponse`.

---

## Skill — nome de arquivo vs idioma do corpo

**Entrada (usuário):**  
Primeiro: planos em inglês. Depois: “me expressei mal, só os nomes dos markdown em inglês.”

**Saída (normativo, trecho):**  
**Nome do arquivo** — Grave em `docs/plains/<name>.md` com `<name>` em inglês (kebab-case, ASCII).  
**Prosa do documento** — ASD-STE100 em português, como em `elaborate-plan/examples.md`.

**Nota:** não exigir corpo em inglês após a retificação.

---

## Skill — diagramas UML e perguntas

**Entrada (usuário):**  
Skill de planos pode usar diagramas UML; exemplos de todos os tipos; opções recomendadas nas perguntas.

**Saída (trecho):**  
Diagramas UML em `mermaid`, escolha pela skill sem perguntar ao usuário; catálogo em `uml.md` com os treze tipos UML 2.x; em `AskQuestion`, sufixo **`(Recommended)`** na opção sugerida (preferencialmente a primeira).

---

## Pedido fora de escopo na mesma mensagem

**Entrada:**  
“Reescreva este requisito e já implementa no controller.”

**Comportamento:**  
Entrega só a redação refinada; recusa implementação nesta skill e indica Agent ou fluxo normal de desenvolvimento.