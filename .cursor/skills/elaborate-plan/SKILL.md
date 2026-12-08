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

O item já confirmado no pedido não volta para a rodada. Não pergunte qual seção entra no plano. Não pergunte qual diagrama entra no plano. A seção Decisão do documento fecha as duas escolhas.

Na revisão, não peça confirmação da seção nem do diagrama. Peça o fato que falta.

## Elaboração

Use só as respostas confirmadas. Grave o plano em `docs/plains/<name>.md` depois que o nome e as decisões em aberto estiverem confirmados.

Use `<name>` em inglês. Use kebab-case. Use só ASCII.

Não use português no nome do arquivo. Não use acento no nome do arquivo. Não use espaço no nome do arquivo. Confirme esse basename na rodada inicial.

A prosa do plano segue a ASD-STE100 em português. A norma está em [docs/policies/escrita_ste100.md](../../../docs/policies/escrita_ste100.md). Uma política futura explícita pode trocar essa língua. Rota, campo JSON, tipo e caminho no texto seguem o repositório. O nome técnico fica na forma do código. Se o nome técnico ainda não existe, pergunte antes de criá-lo.

Separe prosa e nome técnico. Não use o nome técnico como verbo.

O fluxo segue a ordem real do código quando o caso altera código existente. Se essa ordem ainda não foi confirmada, pergunte.

Quando o plano tiver a seção Plano, abra essa seção com estas frases. Omita a frase dos testes quando o usuário não confirmar testes.

1. Siga este plano na ordem numerada.
2. Conclua a etapa atual antes da etapa seguinte.
3. Inclua os testes do código da etapa.
4. A execução deste arquivo obedece a este plano.

A etapa descreve o que a execução futura faz. Esta skill não executa a etapa.

## Decisão do documento

O molde cabe nesta skill. O texto fica em [examples.md](examples.md). O catálogo UML fica em [uml.md](uml.md). O recurso do molde é fictício.

Não busque o molde fora desta skill. A ausência de outro plano ou de outra especificação não muda o molde. O exemplo inclui todas as seções porque cada critério vale naquele plano fictício. Não copie a seção só porque o exemplo a traz.

Na criação e na revisão, o plano segue este molde. A revisão muda a forma. A revisão preserva o fato confirmado.

A skill escolhe cada seção. A skill escolhe cada diagrama. A escolha da seção não é requisito. A escolha do diagrama não é requisito. O pedido explícito do usuário sobre uma seção ou um diagrama vence o critério desta seção.

### Escrita

O título e a tabela de atributos entram em todo plano. Escreva o título como `Plano de Implementação — <assunto>`. O assunto sai do objetivo confirmado.

A tabela de atributos vem logo após o título. A tabela tem cinco linhas. Não pergunte a versão nem o status.

| Atributo | Regra |
| --- | --- |
| Versão | 1.0 na primeira gravação |
| Status | Proposta enquanto houver revisão. Confirmado só quando o usuário confirma o plano |
| Categoria | Plano de implementação quando há etapas. Especificação quando não há etapas |
| Recurso | Nome confirmado e nome técnico |
| Finalidade | O resultado confirmado, em uma frase |

Coloque uma régua `---` depois da tabela de atributos. Coloque uma régua entre seções de primeiro nível. Deixe uma linha em branco antes e depois da régua. Não feche o arquivo com régua.

Escreva parágrafos de frases completas. Na descrição, use o presente. No passo, use o imperativo. Não escreva uma frase por linha quando as frases formam um parágrafo.

Use uma tabela para fatos paralelos. Use uma lista vertical para uma série de ações. Uma seção nova só reúne fato confirmado. Não crie requisito para preencher a seção.

Numere só as seções incluídas. A numeração é contínua. A tabela de seções fixa a ordem. O título da seção é o nome da linha. A subseção usa o número da seção pai.

Dentro de Modelo e de Regras, crie uma subseção por família de fato confirmado. Não crie subseção vazia. Cada caso confirmado ganha uma subseção em Casos de uso. O título do caso é o nome confirmado.

### Seções

Inclua a seção quando o critério da coluna Incluir vale. Omita a seção quando o critério da coluna Omitir vale. Se os dois critérios da mesma linha valem, omita a seção.

| Seção | Incluir quando | Omitir quando |
| --- | --- | --- |
| Visão geral | O plano muda comportamento ou estrutura | O plano só ordena passos e o título já nomeia a mudança |
| Conceito | Há conceito ou campo novo | Todo termo já existe no vocabulário do repositório |
| Objetivo principal | Há um resultado que resume os demais | A visão geral já traz esse resumo |
| Objetivos | Há dois ou mais resultados verificáveis | Há um resultado e a visão geral já o declara |
| Objetivos funcionais | Há comportamento visível para o ator ou na API | Não há comportamento visível |
| Objetivos técnicos | Há restrição de código, schema, ordem, cobertura ou contrato interno | Não há essa restrição |
| Itens incluídos | O plano toca mais de uma família de artefato | O plano toca uma família e a etapa nomeia essa família |
| Itens excluídos | Há exclusão confirmada, ou uma leitura vizinha entraria por engano | Nada foi excluído e nenhuma leitura vizinha se confunde |
| Modelo | O plano cria ou altera estrutura | O plano só muda comportamento e as regras nomeiam a estrutura atual |
| Regras | Há validação, status, ordem ou condição confirmados | Não há regra de comportamento |
| Resumo das respostas de erro | Há três ou mais respostas de erro distintas | Há menos de três e cada uma já está na regra |
| Casos de uso | Há um ator e ao menos um caminho de resposta | Não há comportamento de ator |
| Plano | Há trabalho futuro em passos ordenados | O usuário confirmou que o documento não leva etapas |
| Critérios de aceitação | Há verificação que cruza etapas ou que não é o último passo de uma etapa | A única aceitação é concluir as etapas |

Conceito e Objetivo principal ficam dentro de Visão geral. Objetivos funcionais e Objetivos técnicos ficam dentro de Objetivos. Itens incluídos e Itens excluídos ficam dentro de Escopo. Resumo das respostas de erro fica dentro de Regras. Omita o pai quando todo filho foi omitido.

A subseção de fluxo entra no caso só quando o caso tem decisão ou ordem que a prosa do caso não mostra.

### Diagramas

Um diagrama entra em qualquer seção só quando mostra uma relação que a prosa e as tabelas dessa seção não mostram. Omita o diagrama que repete a seção. Não repita a mesma relação em outra seção. A seção pode ficar sem diagrama.

O tipo sai de [uml.md](uml.md). Use o substituto Mermaid quando o catálogo o indicar. A tabela sugere o tipo habitual de cada seção. A regra geral decide se o diagrama entra. O tipo nenhum indica que a prosa dessa seção costuma bastar. Se ainda faltar uma relação, escolha no catálogo o tipo que a mostra.

| Seção | Tipo | Relação que falta na prosa |
| --- | --- | --- |
| Visão geral | interaction overview | Vários participantes e a ordem entre fragmentos |
| Objetivos | nenhum | A lista basta |
| Escopo | nenhum | A tabela basta |
| Modelo | class, object, package, component, composite structure, deployment ou profile | Tipos, instâncias, pacotes, fronteiras, partes, implantação ou estereótipo |
| Regras | state machine, timing ou activity | Estados, instantes ou uma decisão que a tabela não ramifica |
| Casos de uso | use case | include ou extend entre casos |
| Fluxo do caso | activity ou sequence | A decisão, ou a ordem das chamadas entre participantes |
| Plano | nenhum | Os passos são lista |
| Critérios de aceitação | nenhum | A lista basta |

No Modelo, escolha um tipo da linha. O tipo é o que desenha a relação que falta. Não empilhe tipos para a mesma relação.

No fluxo do caso, escolha activity quando o ponto é a decisão. Escolha sequence quando o ponto é a ordem das chamadas entre participantes. No caso de uso, use flowchart, como no molde. O bloco `usecase-beta` exige Mermaid 12.

### Etapas

Dentro de Plano, cada etapa usa o título `Etapa N — <nome>`.

Agrupe os passos por artefato quando a etapa nomeia mais de um artefato. O rótulo do grupo fica em negrito. A numeração dos passos segue contínua dentro da etapa. Sem segundo artefato, omita o rótulo e liste os passos.

Feche cada etapa com a linha `Resultado esperado:` e uma frase. A frase diz o que a etapa deixa pronto.

Inclua o bloco Condições gerais antes da primeira etapa quando uma restrição vale para todas as etapas. O bloco é uma lista. Sem essa restrição, omita o bloco.

```markdown
### Condições gerais

As condições abaixo valem em todas as etapas.

- <restrição>

### Etapa 1 — <nome>

**<artefato>**

1. <passo>

**<outro artefato>**

2. <passo>

**Resultado esperado:** <frase>
```

## Revisão

Depois da primeira gravação, pergunte o que ajustar. Ofereça, como opções múltiplas, os pontos ainda frágeis do próprio texto. Inclua omissão, fato incorreto e decisão não confirmada. Aceite **Outra**.

Atualize o plano com base nas respostas e nas solicitações do usuário. Repita a revisão depois de cada ajuste. Pare quando o usuário confirmar que o plano está completo.

## Conclusão

Entregue o caminho do plano e o que o usuário confirmou. Não liste trabalho de implementação como próximo passo desta skill. Não crie código, SQL, teste ou alteração de API para cumprir o plano.
