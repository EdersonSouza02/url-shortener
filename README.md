# Encurtador de URL

API simples em Kotlin + Ktor que gera links curtos e redireciona para a URL original. Os dados ficam em memória. A homepage nova fica atrás do feature flag `nova_interface` no Harness.

## Requisitos

- JDK 21
- Docker (opcional, para build isolado)

## Como executar

```bash
./gradlew run
```

A API sobe em `http://localhost:8080`.

## Endpoints

| Método | Caminho | Descrição |
| --- | --- | --- |
| `GET` | `/` | Homepage antiga, ou a nova se o flag `nova_interface` estiver ligado |
| `GET` | `/health` | Health check |
| `GET` | `/api/feature` | Estado atual do feature flag |
| `POST` | `/api/urls` | Cria um link curto |
| `GET` | `/api/urls/{code}` | Consulta o link original |
| `GET` | `/{code}` | Redireciona para a URL original |

Sem a variável `HARNESS_FME_SDK_KEY`, o flag fica desligado e a homepage antiga continua no ar.

Exemplo:

```bash
curl -s -X POST http://localhost:8080/api/urls \
  -H 'Content-Type: application/json' \
  -d '{"url":"https://kotlinlang.org"}'
```

## Testes

```bash
./gradlew test
```

## Build

```bash
./gradlew build
```

O JAR executável (fat JAR) fica em `build/libs/url-shortener-all.jar`.

```bash
java -jar build/libs/url-shortener-all.jar
```

## Harness CI

Os arquivos em `.harness/` descrevem duas pipelines simples:

- `build-pipeline.yaml`: clona o repositório e gera o JAR
- `test-pipeline.yaml`: clona o repositório e executa os testes

Cada push na `main` dispara as duas pipelines no Harness.
