package com.ederson.urlshortener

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
    embeddedServer(Netty, port = port, module = Application::module).start(wait = true)
}

fun Application.module(shortener: UrlShortener = UrlShortener()) {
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
            call.respondText(
                """
                Encurtador de URL
                POST /api/urls     { "url": "https://exemplo.com" }
                GET  /api/urls/{code}
                GET  /{code}       redireciona para a URL original
                GET  /health
                """.trimIndent(),
            )
        }

        get("/health") {
            call.respond(HealthResponse("ok"))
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
