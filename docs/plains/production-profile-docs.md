# Documentação do perfil PRODUCTION

Este plano descreve a documentação do perfil Spring `PRODUCTION`.
A execução futura grava só Markdown.
A execução futura não altera Java.
A execução futura não altera o YAML da aplicação.
A execução futura não altera o Compose.
A execução futura não altera arquivos em `docker/production/`.

## Regras

O guia novo fica em `docs/development/production.md`.
`docs/development/commands.md` ganha um parágrafo depois da tabela de variáveis do perfil `PRODUCTION`.
Esse parágrafo aponta para `docs/development/production.md`.

A prosa do guia segue `docs/policies/escrita_ste100.md`.
A prosa usa português do Brasil.
A prosa segue o tom de `docs/development/commands.md`.
A execução reescreve a redação de origem.
A execução não cola essa redação literal.

O guia cobre o deploy real.
O guia cobre o laboratório local.
O guia não copia senha.
O guia não copia segredo de `docker/production/production.env`.
O guia trata esse arquivo como exemplo local.
O guia repete o aviso de `docs/development/commands.md`.
Esse aviso proíbe valor real no documento.

O perfil ativo no processo é só `PRODUCTION`.
`application-PRODUCTION.yml` não traz valor de fallback.
`ProductionEnvironmentPostProcessor` recusa perfil misturado.
O mesmo processor recusa propriedade produtiva inválida.

A URL JDBC de produção inclui `sslmode=verify-full`.
O cliente Redis usa TLS.
O YAML mantém `spring.data.redis.ssl.enabled` em `true`.
O correio de produção usa `SmtpMailer`.
O STARTTLS permanece ligado.
O host de correio não usa `localhost`.
O host de correio não usa `127.0.0.1`.
O host de correio não usa `10.0.0.35`.

O schema entra por migração externa.
O jar não executa `sajitar.schema.before`.
O jar não executa `sajitar.schema.after`.
O Hibernate só valida o schema.
O guia aponta `docs/development/schema_sql.md`.
O guia não pede troca de `char` por `varchar`.
`profile.password` permanece `char(60)` no código.
`checker.code` permanece `char(6)` no código.
O guia não cita `docker/production/migrate-schema.sh` como caminho de migração.

O laboratório local descreve arquivos que já existem.
Esses arquivos são `docker-compose.production.yml` e o diretório `docker/production/`.
As imagens são `postgres:18.6`, `redis:8.2.9-alpine` e `axllent/mailpit:v1.31.0`.
A API no host usa a porta `8081`.
O Postgres no host usa a porta `5433`.
O Redis no host usa a porta `6380`.
O SMTP no host usa a porta `1026`.
A interface do Mailpit no host usa a porta `8026`.
`docker/production/production.env` resolve `smtp.sajitar.local` e a confiança TLS da JVM.
`docker/production/production-docker.env` vale na rede `sajitar-production-network`.
Os hosts desse segundo arquivo são `postgres-prod`, `redis-prod` e `mailpit-prod`.

OpenAPI fica desligado.
O Swagger fica desligado.
O Actuator expõe só `GET /actuator/health`.
Falha de Redis em rota protegida responde 503.
Falha de correio responde 503 sem corpo.
A exceção de correio é `MailUnavailableException`.
`POST /profiles` envia o código do checker `VERIFY_EMAIL`.

## Plano

Siga este plano na ordem numerada.
Conclua a etapa atual antes da etapa seguinte.
A execução deste arquivo obedece a este plano.

### Etapa 1. Guia

1. Crie `docs/development/production.md`.
2. Reescreva o conteúdo confirmado no estilo de `docs/policies/escrita_ste100.md`.
3. Não copie valor de `docker/production/production.env`.
4. Não altere Java, YAML da aplicação, Compose nem `docker/production/`.

### Etapa 2. Deploy real

1. Descreva `SPRING_PROFILES_ACTIVE` com o valor exclusivo `PRODUCTION`.
2. Aponte a tabela de variáveis em `docs/development/commands.md`.
3. Descreva Postgres, Redis, correio, JWT e limite de tentativa.
4. Descreva a migração externa e o valor `validate`.
5. Aponte `docs/development/schema_sql.md`.
6. Não documente troca de `char` por `varchar`.
7. Não cite `docker/production/migrate-schema.sh`.

### Etapa 3. Laboratório local

1. Descreva `./docker/production/generate-certs.sh`.
2. Descreva `docker compose -f docker-compose.production.yml up -d`.
3. Descreva a carga de `docker/production/production.env` na raiz do repositório.
4. Descreva `./mvnw spring-boot:run` com os argumentos JVM desse arquivo.
5. Descreva `docker/production/production-docker.env` para a JVM no container.
6. Descreva `GET /actuator/health` na porta `8081`.
7. Descreva `POST /profiles` e a leitura do código em `http://localhost:8026`.
8. Descreva a parada da JVM.
9. Descreva `docker compose -f docker-compose.production.yml down`.

### Etapa 4. Ligação

1. Abra `docs/development/commands.md`.
2. Insira um parágrafo depois da tabela de variáveis de `PRODUCTION`.
3. Aponte esse parágrafo para `docs/development/production.md`.
