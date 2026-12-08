# Exemplo

Este arquivo é o molde do plano. O recurso `Sample` é fictício. A prosa segue a ASD-STE100 em português.

A skill escolhe a seção pelo critério de [SKILL.md](SKILL.md). A skill escolhe o diagrama pelo mesmo arquivo. Este exemplo inclui cada seção porque o critério vale para este plano fictício.

Objetivos, Escopo, Plano e Critérios de aceitação ficam sem diagrama. A lista e a tabela já mostram a relação nessas seções. O caso 6.4 fica sem fluxo porque a prosa já dá o único caminho.

Troque o recurso pelos fatos confirmados. Grave o plano em `docs/plains/<name>.md`. O `<name>` fica em inglês. O `<name>` usa kebab-case. O `<name>` usa só ASCII. O catálogo UML fica em [uml.md](uml.md).

# Plano de Implementação — Atribuição da amostra vigente

| Atributo | Valor |
| --- | --- |
| Versão | 1.0 |
| Status | Proposta |
| Categoria | Plano de implementação |
| Recurso | Amostra (`Sample`) |
| Finalidade | Atribuir a amostra vigente ao perfil |

---

## 1. Visão geral

Há várias amostras ao mesmo tempo. O `id` de cada amostra é um UUIDv7. O maior `id` marca a amostra mais recente. Essa amostra é a vigente.

O perfil guarda esse `id` em `sampleId`. Vários perfis apontam para a mesma amostra.

### 1.1. Conceito

O campo `ready` leva a atribuição do perfil. O valor `true` atribui a amostra vigente. A omissão e o valor `false` não atribuem.

### 1.2. Objetivo principal

A resposta 200 deixa no perfil o `id` da amostra vigente.

---

## 2. Objetivos

### 2.1. Objetivos funcionais

1. O perfil com a amostra vigente recebe 200 sem gravação nova.
2. O perfil sem a amostra vigente grava `sampleId` quando `ready` é `true`.
3. Sem `true`, a atribuição falha antes da gravação.
4. Uma falha anterior deixa `sampleId` sem gravação.

### 2.2. Objetivos técnicos

1. `Sample` não carrega `profileId`.
2. O perfil aceita `sampleId` nulo.
3. A gravação de `sampleId` fica na mesma transação.
4. O campo extra de `AssignRequest` fica sem efeito.

---

## 3. Escopo

### 3.1. Itens incluídos

| Item | Descrição |
| --- | --- |
| Domínio | Record `Sample` e campo `sampleId` em `Profile` |
| Porta | `SampleRepository` e a leitura da amostra vigente |
| SQL | Tabela de `Sample`, coluna `sample_id` e a massa |
| Persistência | Adapter de `Sample` e gravação de `sampleId` |
| Pedido | Campo `ready` em `AssignRequest` |
| Atribuição | Regra de `ready` e de `sampleId` |
| Testes | Domínio, porta, SQL e o IT HTTP |
| Documentação | Documento de API e o glossário |

### 3.2. Itens excluídos

Este plano não inclui os itens abaixo.

- A `Sample` como ator.
- A gravação de `profileId` em `Sample`.

---

## 4. Modelo

### 4.1. Amostra e perfil

A `Sample` não carrega `profileId`. O `id` de `Sample` é a chave primária. A `Sample` guarda o texto em `content`. O perfil guarda a chave estrangeira em `sampleId`. A chave estrangeira fica ausente sem associação.

O diagrama liga uma `Sample` a muitos perfis.

| Tipo | Campo | Papel |
| --- | --- | --- |
| `Sample` | `id` | Chave primária, UUIDv7 |
| `Sample` | `content` | Texto da amostra |
| `Profile` | `sampleId` | Chave estrangeira, ausente sem associação |

```mermaid
classDiagram
    class Sample {
        UUID id
        String content
    }
    class Profile {
        UUID id
        UUID sampleId
    }
    Sample "0..1" <-- "0..*" Profile : sampleId
```

### 4.2. Pedido

`AssignRequest` declara `ready`. Um campo extra nesse record é ignorado.

---

## 5. Regras

### 5.1. Valor de `ready`

| Valor de `ready` | Efeito |
| --- | --- |
| `true` | Atribui a amostra vigente |
| `false` | Não atribui |
| Omissão | Não atribui |

### 5.2. Perfil com a amostra vigente

A atribuição lê `sampleId` antes da gravação. O perfil com `sampleId` vigente dispensa atribuição nova. O campo `ready` fica sem efeito nesse perfil. Essa atribuição segue sem gravação nova. A resposta é 200.

### 5.3. Perfil sem a amostra vigente

O perfil sem a amostra vigente envia `ready` com `true`. A atribuição grava `sampleId` só nesse perfil. A gravação troca o `id` em `sampleId`. Sem `true`, a atribuição falha antes da gravação.

### 5.4. Falha

Uma falha anterior deixa `sampleId` sem gravação. O corpo inválido entra nesta falha. O perfil ausente entra nesta falha. A resposta 200 exige o `id` da amostra vigente no perfil.

### 5.5. Resumo das respostas de erro

| Situação | Resultado |
| --- | --- |
| Sem `true` e sem a amostra vigente | Falha antes da gravação, e `sampleId` fica sem gravação |
| Corpo inválido | `sampleId` fica sem gravação |
| Perfil ausente | `sampleId` fica sem gravação |

---

## 6. Casos de uso

O ator de cada caso é o perfil. A `Sample` não é ator. A rota da atribuição é `POST /samples/assign`. O diagrama liga os casos por include e por extend.

```mermaid
flowchart LR
    perfil((Perfil))
    subgraph api [API]
        atribuir([Atribuir])
        confirmar([Confirmar a amostra vigente])
        gravar([Gravar sampleId])
        recusar([Recusar a atribuição])
        falhar([Manter sampleId sem gravação])
    end
    perfil --- atribuir
    atribuir -.->|include| confirmar
    atribuir -.->|include| gravar
    recusar -.->|extend| atribuir
    falhar -.->|extend| atribuir
```

| Caso | Condição | Resultado |
| --- | --- | --- |
| 6.1. Atribuir a amostra vigente | O perfil já guarda a vigente | 200 sem gravação |
| 6.2. Atribuir a amostra nova | Sem a vigente e `ready` é `true` | 200 com gravação |
| 6.3. Recusar a atribuição | Sem a vigente e `ready` não é `true` | Falha antes da gravação |
| 6.4. Falhar a atribuição | Corpo inválido ou perfil ausente | `sampleId` sem gravação |

### 6.1. Atribuir a amostra vigente

O perfil já guarda o `sampleId` vigente. A atribuição responde 200. Este caso não grava `sampleId`.

#### Fluxo

```mermaid
flowchart TD
    inicio[Receber a atribuição] --> chave[Ler sampleId]
    chave --> vigente{sampleId é o vigente?}
    vigente -->|Sim| efeito[Ignorar ready]
    efeito --> resposta[Responder 200]
    resposta --> fim[Manter sampleId]
```

### 6.2. Atribuir a amostra nova

O perfil não tem a amostra vigente. O corpo traz `ready` com `true`. A resposta 200 grava `sampleId`.

#### Fluxo

```mermaid
flowchart TD
    inicio[Receber a atribuição] --> chave[Ler sampleId]
    chave --> vigente{sampleId é o vigente?}
    vigente -->|Não| aceite{ready é true?}
    aceite -->|Sim| gravar[Gravar sampleId]
    gravar --> resposta[Responder 200]
```

### 6.3. Recusar a atribuição

O perfil não tem a amostra vigente. `ready` não é `true`. A atribuição falha antes da gravação. Este caso não grava `sampleId`.

#### Fluxo

```mermaid
flowchart TD
    inicio[Receber a atribuição] --> chave[Ler sampleId]
    chave --> vigente{sampleId é o vigente?}
    vigente -->|Não| aceite{ready é true?}
    aceite -->|Não| falha[Falhar antes da gravação]
    falha --> fim[Não gravar sampleId]
```

### 6.4. Falhar a atribuição

Uma falha da atribuição ocorre antes da resposta. Este caso não grava `sampleId`. O corpo inválido entra neste caso. O perfil ausente entra neste caso.

---

## 7. Plano

Siga este plano na ordem numerada. Conclua a etapa atual antes da etapa seguinte. Inclua os testes do código da etapa. A execução deste arquivo obedece a este plano.

### Etapa 1 — Domínio

1. Crie o record `Sample` no molde de `Note`.
2. Gere o `id` com UUIDv7.
3. Grave `content` em `Sample`.
4. Deixe `Sample` sem `profileId`.
5. Grave `sampleId` em `Profile`.
6. Aceite `sampleId` nulo.

**Resultado esperado:** o domínio declara `Sample` e `sampleId`.

### Etapa 2 — Porta

1. Crie `SampleRepository` no molde de `NoteRepository`.
2. Consulte a amostra de maior `id`.
3. Trate essa amostra como a vigente.

**Resultado esperado:** a porta lê a amostra de maior `id`.

### Etapa 3 — SQL

**Tabela**

1. Crie a tabela de `Sample` no molde de `note`.
2. Grave a FK de `sample_id` em `columns.sql`.
3. Crie a coluna `sample_id` em `profile`.
4. Aponte `sample_id` para o `id` de `Sample`.

**Massa**

5. Siga `settlement/note.sql` na massa de `Sample`.
6. Deixe `sample_id` nulo na massa antiga.

**Resultado esperado:** a tabela de `Sample` e a coluna `sample_id` ficam prontas.

### Etapa 4 — Persistência

1. Crie o adapter de `Sample` no molde de `Note`.
2. Leia a amostra vigente pela porta.
3. Grave `sampleId` pelo adapter de `Profile`.

**Resultado esperado:** o adapter lê a vigente e grava `sampleId`.

### Etapa 5 — Pedido

1. Declare `ready` em `AssignRequest`.
2. Leve `ready` ao command.
3. Trate omissão e `false` como ausência de atribuição.
4. Ignore campo extra nesse record.

**Resultado esperado:** o pedido declara `ready` e ignora campo extra.

### Etapa 6 — Atribuição

1. Leia `sampleId` depois do perfil encontrado.
2. Pule a gravação quando `sampleId` é a vigente.
3. Exija `ready` com `true` sem a amostra vigente.
4. Falhe antes da gravação sem `true`.
5. Grave `sampleId` na mesma transação.

**Resultado esperado:** a atribuição grava `sampleId` só com `ready` `true` e sem a vigente.

### Etapa 7 — Testes

1. Cubra cada caso de uso deste arquivo.
2. Cubra o domínio, a porta e o SQL.
3. Cubra a atribuição no IT HTTP.
4. Não exclua classe nova do JaCoCo.

**Resultado esperado:** os testes cobrem os casos deste arquivo.

### Etapa 8 — Documentação

1. Atualize o documento de API da amostra.
2. Descreva a gravação de `sampleId`.
3. Mantenha o nome `Sample` no glossário.

**Resultado esperado:** a documentação descreve `sampleId` e mantém o nome `Sample`.

---

## 8. Critérios de aceitação

A implementação está completa quando todos os critérios abaixo valem.

1. Cada etapa da seção 7 está concluída na ordem numerada.
2. A resposta 200 traz no perfil o `id` da amostra vigente.
3. A falha deixa `sampleId` sem gravação.
4. Os testes cobrem cada caso de uso deste arquivo.
5. O documento de API descreve a gravação de `sampleId`.
6. O glossário mantém o nome `Sample`.
