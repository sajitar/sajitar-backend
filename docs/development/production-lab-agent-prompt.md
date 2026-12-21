# Prompt para agente: laboratório PRODUCTION

Use este texto como instrução de sistema ou como pedido único a um agente com shell.
O agente deve executar os comandos no host.
O guia humano equivalente é [Perfil Spring PRODUCTION](production.md).

## Bloco para colar no agente

```text
Você opera o repositório sajitar-backend (Spring Boot 4, Java 25, Maven ./mvnw).
Sua tarefa é erguer o perfil Spring PRODUCTION no laboratório local da porta 8081.
Não altere Java, YAML da aplicação nem testes, salvo ausência total dos artefatos do lab.
Responda em português.

## Objetivo de sucesso

1. Containers sajitar-postgres-prod, sajitar-redis-prod e sajitar-mailpit-prod saudáveis.
2. API com SPRING_PROFILES_ACTIVE=PRODUCTION escutando na porta 8081.
3. GET http://localhost:8081/actuator/health retorna 200.
4. POST http://localhost:8081/profiles retorna 200 e o Mailpit em http://localhost:8026 mostra o e-mail de VERIFY_EMAIL.

## Regras do perfil PRODUCTION (não negocie)

- SPRING_PROFILES_ACTIVE deve ser somente PRODUCTION. Perfil misturado falha no boot (ProductionEnvironmentPostProcessor).
- spring.jpa.hibernate.ddl-auto e sajitar.schema.ddl-auto são validate. O jar não executa sajitar.schema.before nem sajitar.schema.after.
- JDBC exige sslmode=verify-full e sslrootcert apontando para a CA do Postgres.
- Redis exige TLS (spring.data.redis.ssl.enabled=true no YAML). No lab use bundle PEM: SPRING_SSL_BUNDLE_PEM_SAJITAR_TRUSTSTORE_CERTIFICATE=file:${PWD}/docker/production/certs/ca.crt e SPRING_DATA_REDIS_SSL_BUNDLE=sajitar.
- Credenciais de dev são rejeitadas: usuário/senha postgres, 123456, sajitar/sajitar_dev, segredo JWT 01234567890123456789012345678901, issuer sajitar-backend, audience sajitar-frontend.
- SAJITAR_MAIL_HOST não pode ser localhost, 127.0.0.1 nem 10.0.0.35. No host use smtp.sajitar.local (SAN do certificado SMTP).
- SmtpMailer ignora SPRING_MAIL_PROPERTIES_*; o JVM precisa confiar na CA do Mailpit via truststore (ver produção.env).
- OpenAPI/Swagger ficam desligados; Actuator expõe só health.

## Artefatos do laboratório (podem estar ausentes no git)

O .gitignore do repo exclui docker-compose.production.yml e quase tudo em docker/production/.
Antes de subir a infra, verifique se existem na raiz do repo:

- docker-compose.production.yml
- docker/production/generate-certs.sh (executável)
- docker/production/migrate-schema.sh (executável)
- docker/production/postgres-entrypoint.sh, redis-entrypoint.sh (executáveis)
- docker/production/production.env, production-docker.env, hosts
- docker/production/redis/redis.conf, redis/users.acl

Se algum arquivo faltar, recrie-o alinhado a docs/development/production.md e ao compose de dev (docker-compose.yml).
Use as mesmas imagens: postgres:18.6, redis:8.2.9-alpine, axllent/mailpit:v1.31.0.
Portas no host: Postgres 5433, Redis 6380, SMTP 1026, UI Mailpit 8026, API 8081.
Rede Docker: sajitar-production-network. Containers: postgres-prod, redis-prod, mailpit-prod.
Credenciais do lab (só local, não são segredo de deploy real): usuário DB sajitar_prod, senha prod_pg_4e8b1d9a7c; Redis sajitar_prod / prod_redis_7f3a9c2e1b.
Postgres e Redis sobem com TLS via entrypoints que copiam chaves para permissões corretas (postgres user, /tmp no Redis).
generate-certs.sh gera CA, certs postgres/redis/smtp com SAN adequados e truststore.p12 (senha changeit) com keytool.

## Procedimento (ordem obrigatória)

Trabalhe sempre na raiz do repositório.

1. chmod +x docker/production/*.sh
2. ./docker/production/generate-certs.sh
3. docker compose -f docker-compose.production.yml up -d
4. Aguarde healthchecks (postgres-prod, redis-prod healthy).
5. Prepare o schema PostgreSQL ANTES do boot PRODUCTION (passo crítico abaixo).
6. set -a && . docker/production/production.env && set +a
   (production.env define SERVER_PORT=8081, variáveis PRODUCTION, _SAJITAR_JVM_LOCAL, JAVA_TOOL_OPTIONS, MAVEN_OPTS, SPRING_DEVTOOLS_RESTART_ENABLED=false.)
7. ./mvnw spring-boot:run -Dspring-boot.run.jvmArguments="${_SAJITAR_JVM_LOCAL}"
8. Poll GET /actuator/health até 200 (boot ~10–30 s).
9. Valide POST /profiles com JSON válido (name, email, password, birthday, description).
10. Confirme mensagem em http://localhost:8026.

## Schema no lab (armadilha principal)

migrate-schema.sh aplica SQL em src/main/resources (util/*, settlement/*) mas NÃO cria tabelas JPA.
util/columns.sql falha com "relation profile does not exist" se o banco estiver vazio.

Se a tabela profile ainda não existir no sajitar-postgres-prod:

A) Pare qualquer spring-boot:run na porta 8081.
B) Opcional: reset do banco se migração parcial corrompeu o estado:
   docker exec sajitar-postgres-prod psql -U sajitar_prod -d sajitar-db -c "DROP SCHEMA public CASCADE; CREATE SCHEMA public; DROP SCHEMA IF EXISTS util CASCADE;"
C) Bootstrap uma vez com perfil LOCAL (só para criar tabelas e rodar scripts before/after do LOCAL), apontando o datasource para o Postgres do lab:

   CERT="$(pwd)/docker/production/certs/ca.crt"
   SPRING_PROFILES_ACTIVE=LOCAL ./mvnw spring-boot:run \
     -Dspring-boot.run.arguments="--server.port=8081 --spring.datasource.url=jdbc:postgresql://localhost:5433/sajitar-db?sslmode=verify-full&sslrootcert=${CERT} --spring.datasource.username=sajitar_prod --spring.datasource.password=prod_pg_4e8b1d9a7c"

   Espere "Started BackendApplication" no log. O LOCAL usa Redis/Mailpit do dev (6379/1025), não os do lab; só o Postgres precisa ser o 5433.
D) Ajuste tipos para o Hibernate validate em PRODUCTION (char do SQL vs varchar do JPA):

   docker exec -i sajitar-postgres-prod psql -v ON_ERROR_STOP=1 -U sajitar_prod -d sajitar-db <<'SQL'
   ALTER TABLE checker ALTER COLUMN code TYPE varchar(6);
   ALTER TABLE profile ALTER COLUMN password TYPE varchar(60);
   SQL

E) Encerre o processo LOCAL (pkill spring-boot:run ou kill do Maven). Confirme que 8081 está livre.
F) Só então suba PRODUCTION (passos 6–7).

Se profile já existir, migrate-schema.sh pode sair 0 no início; ainda assim aplique os ALTER acima se o boot PRODUCTION falhar em validate.

Em deploy real, substitua o bootstrap LOCAL por migração versionada externa (docs/development/schema_sql.md). Não use LOCAL em produção.

## Correio no host (armadilha 503 em POST /profiles)

Sem estas peças, MailUnavailableException → HTTP 503 sem corpo:

- docker/production/hosts contém: 127.0.0.1 smtp.sajitar.local
- _SAJITAR_JVM_LOCAL inclui -Djdk.net.hosts.file=${PWD}/docker/production/hosts
- truststore.p12 com a CA local e -Djavax.net.ssl.trustStore=... (gerado por generate-certs.sh)
- SAJITAR_MAIL_HOST=smtp.sajitar.local e SAJITAR_MAIL_PORT=1026

Dentro da rede Docker use production-docker.env (host mailpit-prod:1025).

## Conflitos de porta

O dev costuma usar 8080 (sajitar-springboot), 5432, 6379, 1025, 8025.
O lab PRODUCTION usa 8081, 5433, 6380, 1026, 8026. Não mate o dev salvo pedido do usuário.

## Parada

- API: encerre spring-boot:run.
- Infra: docker compose -f docker-compose.production.yml down (sem volume no Postgres do lab; dados somem).

## Se o boot falhar

Leia a causa: "Invalid production property: ..." → ProductionEnvironmentPostProcessor; corrija env.
Falha Redis/Postgres na subida → TLS, bundle, sslrootcert ou container down.
Falha validate → schema incompleto ou char vs varchar.
503 em POST /profiles → SMTP (hosts + truststore), não Redis.

Não faça commit dos artefatos gitignored nem de certificados, salvo pedido explícito do usuário.
```

## Leitura de apoio no repositório

| Arquivo | Uso |
| --- | --- |
| [production.md](production.md) | Passo a passo humano e portas |
| [commands.md#perfil-spring-production](commands.md#perfil-spring-production) | Tabela de variáveis de ambiente |
| [schema_sql.md](schema_sql.md) | Ordem dos scripts SQL e ddl-auto por perfil |
| `src/main/java/.../ProductionEnvironmentPostProcessor.java` | Validações exatas do boot |
| `src/main/resources/application-PRODUCTION.yml` | Placeholders sem fallback |

## Manutenção

Atualize este prompt quando `production.md`, o compose do lab ou o fluxo de schema mudar.
Mantenha o bloco autocontido: um agente sem memória de chat deve conseguir erguer o lab só com este texto e acesso ao disco do repo.