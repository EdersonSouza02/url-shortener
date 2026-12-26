package com.ederson.urlshortener

import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.application.Application
import io.ktor.server.application.install
import io.ktor.server.engine.embeddedServer
import io.ktor.server.netty.Netty
import io.ktor.server.plugins.contentnegotiation.ContentNegotiation
import io.ktor.server.plugins.statuspages.StatusPages
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.response.respondRedirect
import io.ktor.server.response.respondText
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.routing

fun main() {
    val port = System.getenv("PORT")?.toIntOrNull() ?: 8080
    val flags = HarnessFeatureFlags.fromEnvironment()
    Runtime.getRuntime().addShutdownHook(Thread { flags.close() })
    embeddedServer(Netty, port = port) {
        module(flags = flags)
    }.start(wait = true)
}

fun Application.module(
    shortener: UrlShortener = UrlShortener(),
    flags: FeatureFlags = StaticFeatureFlags(false),
) {
    install(ContentNegotiation) {
        json()
    }
    install(StatusPages) {
        exception<InvalidUrlException> { call, cause ->
            call.respond(HttpStatusCode.BadRequest, ErrorResponse(cause.message ?: "URL inválida."))
        }
        exception<Throwable> { call, cause ->
            call.respond(
                HttpStatusCode.InternalServerError,
                ErrorResponse(cause.message ?: "Erro interno."),
            )
        }
    }

    routing {
        get("/") {
            if (flags.isOn(HarnessFeatureFlags.NEW_INTERFACE_FLAG, "public")) {
                call.respondText(newInterfacePage(), ContentType.Text.Html)
            } else {
                call.respondText(legacyHomePage())
            }
        }

        get("/health") {
            call.respond(HealthResponse("ok"))
        }

        get("/api/feature") {
            val enabled = flags.isOn(HarnessFeatureFlags.NEW_INTERFACE_FLAG, "public")
            call.respond(
                FeatureResponse(
                    flag = HarnessFeatureFlags.NEW_INTERFACE_FLAG,
                    enabled = enabled,
                    variant = if (enabled) "nova" else "antiga",
                ),
            )
        }

        post("/api/urls") {
            val request = call.receive<ShortenRequest>()
            val created = shortener.shorten(request.url)
            call.respond(HttpStatusCode.Created, created)
        }

        get("/api/urls/{code}") {
            val code = call.parameters["code"].orEmpty()
            val originalUrl = shortener.resolve(code)
            if (originalUrl == null) {
                call.respond(HttpStatusCode.NotFound, ErrorResponse("Código não encontrado."))
            } else {
                call.respond(ShortenResponse(code, originalUrl, "/$code"))
            }
        }

        get("/{code}") {
            val code = call.parameters["code"].orEmpty()
            val originalUrl = shortener.resolve(code)
            if (originalUrl == null) {
                call.respond(HttpStatusCode.NotFound, ErrorResponse("Código não encontrado."))
            } else {
                call.respondRedirect(originalUrl, permanent = false)
            }
        }
    }
}

private fun legacyHomePage(): String =
    """
    Encurtador de URL
    POST /api/urls     { "url": "https://exemplo.com" }
    GET  /api/urls/{code}
    GET  /{code}       redireciona para a URL original
    GET  /health
    GET  /api/feature
    """.trimIndent()

private fun newInterfacePage(): String =
    """
    <!doctype html>
    <html lang="pt-BR">
    <head>
      <meta charset="utf-8">
      <meta name="color-scheme" content="light">
      <title>Encurtador de URL</title>
      <style>
        html, body { background: #fff; color: #111; }
        body { font-family: sans-serif; max-width: 640px; margin: 48px auto; padding: 0 16px; }
        .badge { display: inline-block; background: #0b6bcb; color: white; padding: 4px 10px; border-radius: 999px; }
        form { display: flex; gap: 8px; margin: 24px 0; }
        input { flex: 1; padding: 8px; }
        button { padding: 8px 12px; }
        #result { white-space: pre-wrap; background: #f4f6f8; padding: 12px; }
      </style>
    </head>
    <body>
      <span class="badge">Nova interface ligada</span>
      <h1>Encurtador de URL</h1>
      <p>Esta tela so aparece quando o feature flag <code>nova_interface</code> esta ligado no Harness.</p>
      <form id="shorten-form">
        <input id="url" type="url" placeholder="https://exemplo.com" required>
        <button type="submit">Encurtar</button>
      </form>
      <pre id="result">Cole uma URL e clique em Encurtar.</pre>
      <script>
        const form = document.getElementById('shorten-form');
        const result = document.getElementById('result');
        form.addEventListener('submit', async (event) => {
          event.preventDefault();
          const url = document.getElementById('url').value;
          const response = await fetch('/api/urls', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ url })
          });
          result.textContent = await response.text();
        });
      </script>
    </body>
    </html>
    """.trimIndent()
