# Digital Bank API

API REST simplificada para simular operacoes de um banco digital: cadastro e consulta de contas, depositos, saques, transferencias e extrato.

## Stack

- Java 21
- Spring Boot 3.5.16
- Maven
- Spring Web
- Spring Data JPA / Hibernate
- PostgreSQL (ambiente local)
- H2 (testes automatizados)
- Springdoc OpenAPI / Swagger
- JUnit 5 e Mockito

## Pre-requisitos

- JDK 21
- Maven 3.6.3 ou superior
- Docker e Docker Compose (para executar com PostgreSQL)

## Executar com PostgreSQL

Na raiz do projeto:

```bash
docker compose -f docker/docker-compose.yml up -d
mvn spring-boot:run
```

ou

```abra a pasta do docker no terminal
 docker compose down -v
 docker compose up
 em seguida build o projeto
```

Configuracoes padrao do banco local:
- Database: `digital_bank`
- Usuario: `postgres`
- Senha: `postgres`
- Porta: `5432`

Para alterar as credenciais, configure `DB_URL`, `DB_USERNAME` e `DB_PASSWORD`.

## Executar testes

Os testes usam H2 por meio do perfil `test`, sem precisar iniciar o PostgreSQL:

```bash
mvn test
```

## Swagger

Com a aplicacao em execucao:
- Swagger UI: http://localhost:8080/swagger-ui.html
- OpenAPI JSON: http://localhost:8080/v3/api-docs
- 4Devs: https://www.4devs.com.br/gerador_de_cpf

## Endpoints principais

| Metodo | Endpoint | Descricao |
|---|---|---|
| POST | `/wallets` | Criar conta |
| GET | `/wallets/{walletId}` | Consultar conta e saldo |
| DELETE | `/wallets/{walletId}` | Excluir conta sem saldo e sem historico |
| POST | `/wallets/{walletId}/deposits` | Depositar valor |
| POST | `/wallets/{walletId}/withdrawals` | Sacar valor |
| GET | `/wallets/{walletId}/statements` | Consultar extrato paginado |
| POST | `/transfers` | Transferir entre contas |

### Criar conta

OBSERVAÇÃO:. O campo CPF possui validação, para inserir um CPF valido use um gerador de CPF. 
Recomendo o https://www.4devs.com.br/gerador_de_cpf

```json
{
  "cpf": "159.616.490-59",
  "email": "cliente@example.com",
  "name": "Cliente Exemplo",
  "initialBalance": 1000.00
}
```

`initialBalance` e opcional; quando omitido, o saldo inicial sera zero.

### Sacar

`POST /wallets/{walletId}/withdrawals`

```json
{
  "amount": 200.00
}
```

O saque exige valor positivo e saldo suficiente. O saldo e o registro do saque sao atualizados na mesma transacao, com bloqueio pessimista da conta. A resposta informa o identificador, a conta, o valor, o tipo, o status e a data da operacao. Saques tambem aparecem no extrato como operacoes de debito.

### Transferir

```json
{
  "sender": "UUID_DA_CONTA_ORIGEM",
  "value": 100.00,
  "receiver": "UUID_DA_CONTA_DESTINO"
}
```

## Decisoes de design e arquitetura

- Organizacao em camadas: controllers, services, repositories e entities.
- `BigDecimal` para valores monetarios.
- `@Transactional` para manter debito, credito e registro das operacoes financeiras na mesma transacao.
- Bloqueio pessimista da conta (`PESSIMISTIC_WRITE`) durante o saque para impedir que saques concorrentes consumam o mesmo saldo.
- Bloqueio pessimista das duas contas durante a transferencia (`PESSIMISTIC_WRITE`), buscando os registros em ordem de ID para reduzir risco de deadlock entre transferencias em sentidos opostos.
- `@Version` permanece na entidade `Wallet` como protecao adicional de concorrencia otimista.
- Notificacao simulada por log, disparada de forma assincrona somente apos o commit (`@TransactionalEventListener(AFTER_COMMIT)` + `@Async`). A falha da notificacao nao desfaz a transferencia. Na implementação atual, utilizei o LoggingNotificationService. Portanto, as notificações aparecem no console (logs) da aplicação.
- Extrato paginado com consulta SQL nativa.
- H2 isolado no perfil de testes; PostgreSQL e utilizado na execucao local.

## Escopo e melhorias futuras

A notificacao atual e simulada, nao integra um provedor real de e-mail/SMS/push. A falha e registrada em log, mas nao ha retentativa persistente. Para uma solucao de producao, recomenda-se implementar Outbox Pattern, retentativas com backoff, idempotencia da requisicao de transferencia, metricas e testes de integracao de concorrencia com PostgreSQL/Testcontainers.

Ainda poderia ser adicionando melhorias na Padronização das operações e no retorno das respostas HTTP.  

Testes de integração: Existem testes unitários para transferência, saque deposito, mas ainda faltam testes que validem o comportamento real do banco de dados.

O schema e atualizado por `spring.jpa.hibernate.ddl-auto=update` para simplificar o teste, em casos de produção poderia ser usadas migrations versionadas (Flyway ou Liquibase).
