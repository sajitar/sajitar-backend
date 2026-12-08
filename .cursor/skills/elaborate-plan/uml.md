# Catálogo UML

Este arquivo é o catálogo da skill. O recurso `Sample` é fictício. A prosa segue a ASD-STE100 em português.

Cada seção deste arquivo mostra um tipo UML 2.x. A skill escolhe a seção do plano. A skill copia o tipo que mostra uma relação nova. A seção do plano pode ficar sem diagrama. O critério fica em [SKILL.md](SKILL.md).

## Class

O Mermaid desenha este tipo com `classDiagram`.
O diagrama liga uma `Sample` a muitos perfis.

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

## Component

O Mermaid não tem a palavra-chave deste tipo UML.
Este bloco é o substituto.
O Mermaid desenha o substituto com `C4Component`.
A fronteira da API contém `AssignSample` e `SampleRepository`.

```mermaid
C4Component
title Component diagram for Sample

Container_Boundary(api, "API") {
    Component(assign, "AssignSample", "Use case", "Grava sampleId")
    Component(repo, "SampleRepository", "Porta", "Lê a vigente")
}

Rel(assign, repo, "Lê")
```

## Composite structure

O Mermaid não tem a palavra-chave deste tipo UML.
Este bloco é o substituto.
O Mermaid desenha o substituto com `block-beta`.
O bloco `Sample` contém as partes `id` e `content`.

```mermaid
block-beta
columns 1
  block:Sample
    id["id"]
    content["content"]
  end
```

## Deployment

O Mermaid não tem a palavra-chave deste tipo UML.
Este bloco é o substituto.
O Mermaid desenha o substituto com `C4Deployment`.
O nó `Host` contém o container da API.

```mermaid
C4Deployment
title Deployment diagram for Sample

Deployment_Node(host, "Host", "Linux") {
    Container(app, "API", "Spring Boot", "Serve Sample")
}
```

## Object

O Mermaid não tem a palavra-chave deste tipo UML.
Este bloco é o substituto.
O Mermaid desenha o substituto com `classDiagram`.
A instância `vigente` é uma `Sample`.

```mermaid
classDiagram
    class `vigente: Sample` {
        UUID id
        String content
    }
    class `perfilA: Profile` {
        UUID sampleId
    }
    `vigente: Sample` <-- `perfilA: Profile` : sampleId
```

## Package

O Mermaid não tem a palavra-chave deste tipo UML.
Este bloco é o substituto.
O Mermaid desenha o substituto com `namespace` em `classDiagram`.
O pacote `domain` guarda `Sample`.
O pacote `application` guarda `AssignSample`.

```mermaid
classDiagram
    namespace domain {
        class Sample {
            UUID id
            String content
        }
    }
    namespace application {
        class AssignSample
    }
    AssignSample --> Sample : lê
```

## Profile

O Mermaid não tem a palavra-chave deste tipo UML.
Este bloco é o substituto.
O Mermaid desenha o substituto com `classDiagram`.
O estereótipo `entity` estende `Metaclass`.

```mermaid
classDiagram
    class entity {
        <<stereotype>>
    }
    class Metaclass {
        <<metaclass>>
    }
    entity ..> Metaclass : extends
```

## Activity

O Mermaid não tem a palavra-chave deste tipo UML.
Este bloco é o substituto.
O Mermaid desenha o substituto com `flowchart`.
O fluxo tem início, ação, decisão e fim.

```mermaid
flowchart TD
    inicio([Início]) --> ler[Ler sampleId]
    ler --> vigente{sampleId é o vigente?}
    vigente -->|Sim| fim([Fim])
    vigente -->|Não| gravar[Gravar sampleId]
    gravar --> fim
```

## Use case

O Mermaid desenha este tipo com `usecase-beta`.
Este bloco exige Mermaid 12 ou superior.
O molde em [examples.md](examples.md) usa `flowchart` no mesmo caso.
O ator `Perfil` liga o caso `Atribuir`.

```mermaid
usecase-beta
direction LR
actor Perfil
systemBoundary "API"
  Atribuir("Atribuir a amostra")
  Confirmar("Confirmar a amostra vigente")
  Gravar("Gravar sampleId")
  Recusar("Recusar a atribuição")
end
Perfil --> Atribuir
Atribuir ..> : include Confirmar
Atribuir ..> : include Gravar
Recusar ..> : extend Atribuir
```

## Interaction overview

O Mermaid não tem a palavra-chave deste tipo UML.
Este bloco é o substituto.
O Mermaid desenha o substituto com `flowchart`.
O Mermaid não aninha `sequenceDiagram` dentro de `flowchart`.
Cada nó `sd` nomeia um fragmento de sequência.

```mermaid
flowchart TD
    inicio([Início]) --> sdLer["sd Ler sampleId"]
    sdLer --> vigente{sampleId é o vigente?}
    vigente -->|Sim| fim([Fim])
    vigente -->|Não| sdGravar["sd Gravar sampleId"]
    sdGravar --> fim
```

## Sequence

O Mermaid desenha este tipo com `sequenceDiagram`.
O perfil chama `POST /samples/assign`.

```mermaid
sequenceDiagram
    actor Perfil
    participant API
    participant Repo as SampleRepository
    Perfil->>API: POST /samples/assign
    API->>Repo: Ler sampleId
    Repo-->>API: sampleId
    API-->>Perfil: 200
```

## State machine

O Mermaid desenha este tipo com `stateDiagram-v2`.
O estado `SemAmostra` vai para `Vigente`.

```mermaid
stateDiagram-v2
    [*] --> SemAmostra
    SemAmostra --> Vigente: ready é true
    Vigente --> [*]
```

## Timing

O Mermaid não tem a palavra-chave deste tipo UML.
Este bloco é o substituto.
O Mermaid desenha o substituto com `sequenceDiagram`.
As notas marcam `t0`, `t1` e `t2`.

```mermaid
sequenceDiagram
    actor Perfil
    participant API
    Note over Perfil,API: t0 pedido
    Perfil->>API: ready é true
    Note over API: t1 leitura de sampleId
    API-->>Perfil: 200
    Note over Perfil: t2 sampleId gravado
```
