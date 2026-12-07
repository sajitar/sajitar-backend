---
name: elaborate-plan
description: >-
  Elabora, revisa e atualiza planos em docs/plains, com perguntas de múltipla
  escolha antes, durante e depois do texto. Não executa nem implementa o plano.
  Use quando o usuário pedir para elaborar um plano, revisar um plano, ajustar
  um plano, criar um documento de plano, ou nomear esta skill.
disable-model-invocation: false
---

# Elaborar plano

Elabore, revise e atualize o plano. Pare na entrega do plano. Não execute o plano. Não implemente as ações do plano.

O pedido de implementar, codar, testar ou aplicar o plano fica fora desta skill. Recuse essa parte e mantenha o plano como está.

## Fluxo

```mermaid
flowchart TD
    pedido[Pedido] --> tipo{"O pedido implementa o plano?"}
    tipo -->|Sim| recusa[Recusar a implementação]
    tipo -->|Não| coleta[Perguntar objetivos, requisitos e restrições]
    coleta --> aberto{"Falta decisão confirmada?"}
    aberto -->|Sim| coleta
    aberto -->|Não| texto[Gravar o plano em docs/plains]
    texto --> revisao[Perguntar ajustes, omissões e erros]
    revisao --> ajuste{"O usuário pede ajuste?"}
    ajuste -->|Sim| texto
    ajuste -->|Plano confirmado| fim[Entregar o plano e parar]
```

## Limites

- A skill elabora, revisa e atualiza planos.
- A skill não executa planos.
- A skill não implementa as ações descritas no plano.
- A entrega final é o plano e os documentos de apoio, quando o usuário os pedir.
- Não assuma requisitos ou decisões que o usuário ainda não confirmou.
- Leia o repositório para citar um fato. Um fato do código não vira requisito.
- Se o código e o pedido admitem mais de uma leitura, pergunte. Não escolha.

## Perguntas

Faça perguntas ao usuário antes de elaborar o plano. Identifique os objetivos, os requisitos e as restrições.

Durante a elaboração, faça perguntas para esclarecer dúvidas e confirmar decisões.

Após elaborar o plano, faça perguntas para identificar possíveis ajustes, omissões ou informações incorretas.

Faça novas perguntas sempre que existirem dúvidas ou requisitos não definidos.

Use perguntas de múltipla escolha sempre que possível. Permita selecionar uma ou várias opções, conforme a pergunta. Inclua sempre a opção **Outra**. Permita que o usuário informe uma resposta que não esteja na lista.

Use `AskQuestion` para cada rodada.

- Cada pergunta tem pelo menos duas opções próprias.
- Use `allow_multiple: true` quando a pergunta aceitar várias respostas.
- Não coloque **Outra** dentro de `options`. A ferramenta já oferece **Other**. Trate **Other** como **Outra**.
- Se `AskQuestion` não estiver disponível, liste as opções no texto e feche com **Outra**.
- Agrupe na mesma rodada só as perguntas independentes.
- Se a resposta mudar a pergunta seguinte, faça outra rodada.
- As opções nascem do pedido e dos fatos já confirmados. Não invente a opção que decide no lugar do usuário.
- A opção preferida leva `(recomendo)` no fim do rótulo.
- Confirme ou sugira um basename em inglês na pergunta do arquivo. O rótulo sugerido termina com `(recomendo)`.

A primeira rodada cobre, no mínimo, o que ainda estiver em aberto:

1. Objetivo do plano.
2. Requisitos que entram no plano.
3. Restrições que o plano obedece.
4. Nome do arquivo em `docs/plains`. O basename fica em inglês. O basename usa kebab-case. O basename usa só ASCII.
5. Partes do documento: modelo, regras, casos de uso, fluxos e etapas.

## Elaboração

Use só as respostas confirmadas. Grave o plano em `docs/plains/<name>.md` depois que o nome e as decisões em aberto estiverem confirmados.

Use `<name>` em inglês. Use kebab-case. Use só ASCII.

Não use português no nome do arquivo. Não use acento no nome do arquivo. Não use espaço no nome do arquivo. Confirme esse basename na rodada inicial.

A prosa do plano segue a ASD-STE100 em português. A norma está em [docs/policies/escrita_ste100.md](../../../docs/policies/escrita_ste100.md). Uma política futura explícita pode trocar essa língua. Rota, campo JSON, tipo e caminho no texto seguem o repositório. O nome técnico fica na forma do código. Se o nome técnico ainda não existe, pergunte antes de criá-lo.

Separe prosa e nome técnico. Não use o nome técnico como verbo.

O texto confirmado segue o molde de [examples.md](examples.md). O molde mostra abertura, modelo, regras, casos de uso, fluxos e etapas. O recurso desse molde é fictício.

Cada caso confirmado ganha uma seção. A skill escolhe os diagramas de cada plano. O critério é o propósito daquele plano. Ela inclui um diagrama quando ele mostra uma relação que o texto ainda não mostra. Ela troca ou omite o diagrama que só repete o texto. Não pergunte qual diagrama desenhar.

O catálogo em [uml.md](uml.md) traz um exemplo Mermaid de cada tipo UML 2.x. Os tipos são `class`, `component`, `composite structure`, `deployment`, `object`, `package`, `profile`, `activity`, `use case`, `interaction overview`, `sequence`, `state machine` e `timing`. Copie o tipo cujo desenho mostra a relação que falta. O catálogo marca o exemplo que o Mermaid não desenha com a palavra-chave da UML. Nesse caso, use o substituto indicado.

O fluxo segue a ordem real do código quando o caso altera código existente. Se essa ordem ainda não foi confirmada, pergunte.

Quando o plano tiver etapas, escreva no início da seção `Plano`:

1. Siga este plano na ordem numerada.
2. Conclua a etapa atual antes da etapa seguinte.
3. Inclua os testes do código da etapa, se o usuário confirmar testes.
4. A execução deste arquivo obedece a este plano.

A etapa descreve o que a execução futura faz. Esta skill não executa a etapa.

## Revisão

Depois da primeira gravação, pergunte o que ajustar. Ofereça, como opções múltiplas, os pontos ainda frágeis do próprio texto. Inclua omissão, fato incorreto e decisão não confirmada. Aceite **Outra**.

Atualize o plano com base nas respostas e nas solicitações do usuário. Repita a revisão depois de cada ajuste. Pare quando o usuário confirmar que o plano está completo.

## Conclusão

Entregue o caminho do plano e o que o usuário confirmou. Não liste trabalho de implementação como próximo passo desta skill. Não crie código, SQL, teste ou alteração de API para cumprir o plano.
