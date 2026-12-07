# Perfil Spring `PRODUCTION`

O perfil Spring `PRODUCTION` sobe a API com dados reais.
O arquivo é `src/main/resources/application-PRODUCTION.yml`.
Cada placeholder exige variável no ambiente do processo.
O YAML não traz valor de fallback.
Não grave valor real neste documento.
`docker/production/production.env` vale só como exemplo local.

## Perfil ativo

Defina `SPRING_PROFILES_ACTIVE` com o valor `PRODUCTION`.
Não combine outro perfil Spring no mesmo processo.
`ProductionEnvironmentPostProcessor` recusa perfil misturado.
O mesmo processor recusa propriedade produtiva inválida.
O boot recusa a credencial dos seis perfis não produtivos.

## Variáveis

A tabela de variáveis fica em [Comandos](commands.md#perfil-spring-production).
Essa tabela cobre Postgres, Redis, JWT, tentativa e correio.
Defina cada variável no ambiente do processo.

## PostgreSQL

A URL JDBC inclui `sslmode=verify-full`.
Aponte `sslrootcert` para a CA do servidor.
O nome e a senha do banco ficam fora do desenvolvimento local.

## Redis

Defina host, porta, nome e senha.
`spring.data.redis.ssl.enabled` permanece `true`.
Confie na CA do Redis no cliente.
Use o bundle PEM em `spring.data.redis.ssl.bundle`.
A outra via é o truststore da JVM.

## Correio

O adapter é `SmtpMailer`.
O STARTTLS permanece ligado.
Defina as variáveis `SAJITAR_MAIL_*`.
O host não usa `localhost`.
O host não usa `127.0.0.1`.
O host não usa `10.0.0.35`.

## JWT e tentativa

Preencha as variáveis `SAJITAR_SECURITY_JWT_*`.
Preencha as variáveis `SAJITAR_SECURITY_ATTEMPT_*`.
O segredo JWT tem no mínimo 32 bytes.
O segredo não repete o exemplo do perfil `LOCAL`.

`issuer` não repete o valor de desenvolvimento.
`audience` não repete o valor de desenvolvimento.
`refresh-expiration-seconds` supera `expiration-seconds`.
`session-max-seconds` supera `refresh-expiration-seconds`.

## Schema

O jar não executa `sajitar.schema.before`.
O jar não executa `sajitar.schema.after`.
O Hibernate só valida o schema existente.
Aplique a migração externa antes do primeiro arranque.
O detalhe fica em [Schema SQL](schema_sql.md).

## HTTP

OpenAPI fica desligado.
O Swagger fica desligado.
O Actuator expõe só `GET /actuator/health`.

Falha de Redis em rota protegida responde 503.
Falha de correio responde 503 sem corpo.
A exceção de correio é `MailUnavailableException`.
`POST /profiles` envia o código do checker `VERIFY_EMAIL`.

## Laboratório local

Para um agente com shell, use o prompt em [production-lab-agent-prompt.md](production-lab-agent-prompt.md).

O laboratório descreve arquivos que já existem.
O Compose é `docker-compose.production.yml`.
O diretório é `docker/production/`.
Execute os comandos na raiz do repositório.

| Serviço | Imagem | Porta no host |
| --- | --- | --- |
| Postgres | `postgres:18.6` | `5433` |
| Redis | `redis:8.2.9-alpine` | `6380` |
| Mailpit | `axllent/mailpit:v1.31.0` | `1026` e `8026` |
| API | JVM no host | `8081` |

### Certificados

Gere a CA, os certificados e o truststore.

```bash
./docker/production/generate-certs.sh
```

O truststore fica em `docker/production/truststore.p12`.

### Infraestrutura

Suba Postgres, Redis e Mailpit.

```bash
docker compose -f docker-compose.production.yml up -d
```

### API no host

Carregue o exemplo local.

```bash
set -a && . docker/production/production.env && set +a
```

O exemplo aponta `smtp.sajitar.local` para o host local.
O exemplo define a confiança TLS da JVM.
Aplique a migração externa antes da subida.
Suba a API com os argumentos JVM do exemplo.

```bash
./mvnw spring-boot:run -Dspring-boot.run.jvmArguments="${_SAJITAR_JVM_LOCAL}"
```

`_SAJITAR_JVM_LOCAL` sai de `docker/production/production.env`.

### API no container

`docker/production/production-docker.env` vale na rede `sajitar-production-network`.
Os hosts são `postgres-prod`, `redis-prod` e `mailpit-prod`.
Carregue esse arquivo no processo que já está nessa rede.

### Verificação

Consulte `GET /actuator/health` na porta `8081`.
A resposta de sucesso é 200.
Crie o perfil com `POST /profiles`.
Leia o código em [http://localhost:8026](http://localhost:8026).

### Parada

Encerre a JVM da API.

Aviso: o comando abaixo remove os containers deste laboratório.
Este Compose não declara volume do Postgres.
Os dados desse Postgres somem.

```bash
docker compose -f docker-compose.production.yml down
```
