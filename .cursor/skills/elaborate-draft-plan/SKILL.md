---
name: elaborate-draft-plan
description: >-
  Reescreve texto informal em tópicos frasais e grava o rascunho em
  docs/plains/drafts para a skill elaborate-plan. Consulta regras, skills e
  código pertinentes antes de redigir. Não implementa o que o texto descreve.
  Use quando o usuário pedir para melhorar, reescrever, formalizar ou tornar
  técnico um trecho, requisito, issue ou norma, ou nomear esta skill.
disable-model-invocation: true
---

# Refinar texto técnico

Reescreva o texto que o usuário enviar. Grave o rascunho em `docs/plains/drafts`. Não execute o que o texto descreve.

O rascunho alimenta a skill `elaborate-plan`. A skill `elaborate-plan` elabora, revisa e grava o plano confirmado em `docs/plains/`. Este arquivo não substitui esse plano.

O rascunho é uma ideia em elaboração. Não é documentação do projeto. Não aplique [docs/policies/escrita_ste100.md](../../../docs/policies/escrita_ste100.md) nem `.cursor/rules/documentacao-ste100.mdc` a esse arquivo.

## Fluxo

```mermaid
flowchart TD
    pedido[Texto do usuário] --> contexto[Ler regras, skills e código pertinentes]
    contexto --> ambiguo{Há ambiguidade material?}
    ambiguo -->|Sim| nota[Nota curta na conversa]
    ambiguo -->|Não| redação[Redigir tópicos frasais]
    nota --> redação
    redação --> arquivo[Gravar em docs/plains/drafts]
    arquivo --> fim[Apontar o caminho e parar]
```

## Antes de escrever

1. Identifique o assunto do texto.
2. Leia o que for pertinente neste repositório. Comece por `.cursor/rules/sajitar-backend.mdc` e `.cursor/skills/`. Aprofunde em `docs/api/`, `docs/policies/`, contratos e código só na medida em que o assunto exigir.
3. Substitua o termo vago pelo vocabulário do projeto quando o assunto tocar este backend. Texto genérico não ganha rota, tipo ou status que o pedido não menciona.
4. Preserve a intenção do autor. Correção de mal-entendido fica na conversa, fora do rascunho, salvo instrução explícita do usuário.
5. Escreva em português, salvo pedido contrário.
6. Não amplie o escopo. Não acrescente requisito novo.
7. Siga o estilo desta skill e de [examples.md](examples.md).

## Estilo

O corpo segue as regras abaixo. O modelo está em [examples.md](examples.md).

- O arquivo abre com um título `##` que nomeia o assunto.
- O corpo é uma lista de tópicos frasais.
- Cada tópico é uma frase curta e completa.
- Um tópico trata de um fato.
- O tópico filho aprofunda o pai. A indentação é a hierarquia.
- O negrito marca o termo que carrega a regra.
- A crase marca o identificador técnico: rota, tipo, campo, status, classe, caminho.
- A frase usa o presente e a voz ativa.
- O detalhe e a exceção ficam no tópico filho.
- Não há parágrafo corrido, tabela, diagrama nem três versões do mesmo texto.

## Gravação

Grave um único arquivo em `docs/plains/drafts/<name>.md`.

- `<name>` fica em inglês, em kebab-case, só com ASCII.
- Crie `docs/plains/drafts` quando o diretório não existir.
- O nome que o usuário indicar vale, depois dessa normalização.
- A conversa que já tem um rascunho do mesmo assunto atualiza esse arquivo.
- Não grave em `docs/plains/` fora de `drafts/`.
- Não grave o plano confirmado. O plano fica na skill `elaborate-plan`.
- Não grave em `docs/api/`, `.cursor/rules/`, skills, código nem plano confirmado.

A mensagem ao usuário aponta o caminho do arquivo. O texto completo fica no arquivo.

## Limites

- A escrita permitida é o rascunho em `docs/plains/drafts/`.
- Não implemente o que o texto descreve. Não altere código, teste, OpenAPI, contrato nem regra.
- Não crie commit, branch nem PR.
- Não rode `./mvnw verify`.
- O próximo passo natural do rascunho é a skill `elaborate-plan`. Não elabore o plano aqui.
- Se o usuário pedir para implementar o texto, recuse nesta skill e indique `elaborate-plan` ou `ship-implementation`.

## Exemplos

Vide [examples.md](examples.md).
