---
name: refine-technical-text
description: >-
  Reescreve texto informal em linguagem técnica alinhada ao repositório (API,
  skills, políticas, domínio). Sempre consulta regras, skills e código
  pertinentes antes de redigir. Só leitura; não implementa nem grava arquivos.
  Use no modo Ask ou quando o usuário pedir para melhorar, reescrever,
  formalizar ou tornar técnico um trecho, requisito, issue ou norma.
disable-model-invocation: true
---

# Refinar texto técnico

Melhore o texto que o usuário enviar. Entregue redação pronta para colar em issue, PR, `SKILL.md`, `.cursor/rules`, `docs/` ou plano. Não execute o que o texto descreve.

## Modo Ask obrigatório

Esta skill opera **somente como no modo Ask**.

- **Ferramentas permitidas:** leitura e busca (`Read`, `Grep`, `Glob`, descoberta de MCP somente se for só consulta).
- **Proibido:** `Write`, `StrReplace`, `Shell` (exceto se o usuário pedir explicitamente outra coisa **depois** de entregar o texto), commit, PR, implementação, testes e edição de arquivos para “aplicar” o requisito.
- Se a sessão estiver em **Agent**, cumpra o mesmo limite (comportamento de Ask). Não mude código nem documentação do repositório para satisfazer o pedido de redação.
- Se o usuário pedir para **implementar** o que o texto diz, recuse nesta skill e indique Agent ou outra skill adequada (`elaborate-plan`, `ship-implementation`, etc.).

## Fluxo

```mermaid
flowchart TD
    pedido[Texto do usuário] --> contexto[Ler regras, skills e código pertinentes]
    contexto --> ambiguo{Há ambiguidade material?}
    ambiguo -->|Sim| nota[Nota curta de interpretação ou pergunta única]
    ambiguo -->|Não| formatos[Gerar formatos de saída]
    nota --> formatos
    formatos --> fim[Entregar textos; parar]
```

## Antes de escrever

1. Identifique **tipo** do texto: requisito de API, skill, política, issue, norma de contrato, descrição de PR, outro.
2. **Sempre**, antes de redigir, leia o que for pertinente neste repositório — **independente** de o texto do usuário citar o backend ou não. Comece por `.cursor/rules/sajitar-backend.mdc` e `.cursor/skills/`; aprofunde em `docs/api/`, `docs/policies/`, contratos e código só na medida em que o assunto do texto exigir. Não pule esta etapa.
3. Substitua termos vagos pelo vocabulário do projeto quando o assunto tocar este backend (ex.: **perfil** e não “usuário”; DTOs e rotas como no código). Texto genérico ou externo: alinhe tom, STE100 e convenções de documentação do repo; não force rotas ou tipos que o pedido não menciona.
4. Preserve a **intenção** do autor. Correções de mal-entendido entram em **Nota**, não no corpo normativo, salvo instrução explícita do usuário.
5. Responda em **português**, salvo pedido contrário.

## Formato de saída

Entregue **pelo menos um** bloco útil; quando couber requisito de produto, prefira **três níveis** (como abaixo). Separe blocos com `---`. Não invente fatos do código; a **Nota** registra contradições ou lacunas encontradas na leitura.

**Requisito (estilo contrato / skill / política)**  
Um parágrafo ou lista densa, com rotas, status HTTP, tipos, arquivos e critérios verificáveis.

**Versão curta (issue / PR)**  
Bullets objetivos; cabe no título ou na descrição do PR.

**Versão normativa (trechos para colar)**  
Subseções nomeadas (`**Nome do arquivo**`, `**Status perfil**`, etc.) prontas para `SKILL.md`, regras ou `docs/policies/`.

**Nota** (opcional)  
Alinhamento com o código atual, contradições com o que existe, ou esclarecimento após retificação do usuário (“quis dizer X, não Y”).

## Regras de redação

- Imite o tom das normas vizinhas (`.cursor/rules/sajitar-backend.mdc`, `elaborate-plan`, `docs/policies/`).
- Use crase em identificadores técnicos: rotas, tipos, campos, caminhos.
- Status HTTP, códigos de erro e mapas de validação no formato do projeto (`403 {email:[…]}`, `ProfileDetailsResponse`, etc.).
- Para skills Cursor: mencione `AskQuestion`, `(Recommended)`, `docs/plains/<name>.md`, limites “não implementa”.
- Não amplie escopo: só reescreva o que o usuário trouxe; não acrescente requisitos novos.
- Se o usuário colar **rascunho já refinado** (várias versões), atualize só o que mudou na mensagem mais recente.

## Limites

- Não crie commits, branches, planos em `docs/plains/` nem arquivos novos, a menos que o usuário peça **explicitamente** gravar a redação em um caminho — nesse caso, confirme o caminho e use Agent fora desta skill ou peça que o usuário cole manualmente.
- Não rode `./mvnw verify` nem altere implementação para “validar” o texto.
- Uma rodada entrega o texto refinado; ajustes finos seguem novas mensagens do usuário.

## Exemplos

Vide [examples.md](examples.md).