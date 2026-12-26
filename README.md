# Encurtador de URL

API simples em Kotlin + Ktor que gera links curtos e redireciona para a URL original. Os dados ficam em memória, sem banco e sem integrações externas.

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
| `GET` | `/` | Instruções de uso |
| `GET` | `/health` | Health check |
| `POST` | `/api/urls` | Cria um link curto |
| `GET` | `/api/urls/{code}` | Consulta o link original |
| `GET` | `/{code}` | Redireciona para a URL original |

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
