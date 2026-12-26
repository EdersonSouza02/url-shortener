package com.ederson.urlshortener

import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.server.testing.testApplication
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ApplicationTest {
    @Test
    fun `health retorna ok`() = testApplication {
        application { module(UrlShortener()) }

        val response = client.get("/health")

        assertEquals(HttpStatusCode.OK, response.status)
        assertTrue(response.bodyAsText().contains("ok"))
    }

    @Test
    fun `homepage antiga aparece com flag desligada`() = testApplication {
        application { module(UrlShortener(), StaticFeatureFlags(false)) }

        val response = client.get("/")
        val body = response.bodyAsText()

        assertEquals(HttpStatusCode.OK, response.status)
        assertTrue(body.contains("Encurtador de URL"))
        assertTrue(body.contains("POST /api/urls"))
    }

    @Test
    fun `homepage nova aparece com flag ligada`() = testApplication {
        application { module(UrlShortener(), StaticFeatureFlags(true)) }

        val response = client.get("/")
        val body = response.bodyAsText()

        assertEquals(HttpStatusCode.OK, response.status)
        assertTrue(body.contains("Nova interface ligada"))
        assertTrue(body.contains("nova_interface"))
    }

    @Test
    fun `endpoint de feature mostra o estado do flag`() = testApplication {
        application { module(UrlShortener(), StaticFeatureFlags(true)) }

        val response = client.get("/api/feature")
        val body = response.bodyAsText()

        assertEquals(HttpStatusCode.OK, response.status)
        assertTrue(body.contains("\"enabled\":true") || body.contains("\"enabled\": true"))
        assertTrue(body.contains("nova"))
    }

    @Test
    fun `cria link curto e redireciona`() = testApplication {
        application { module(UrlShortener()) }

        val created = client.post("/api/urls") {
            contentType(ContentType.Application.Json)
            setBody("""{"url":"https://example.com/kotlin"}""")
        }
        val body = created.bodyAsText()
        val code = Regex(""""code"\s*:\s*"([^"]+)"""").find(body)!!.groupValues[1]

        assertEquals(HttpStatusCode.Created, created.status)

        val redirectClient = createClient {
            followRedirects = false
        }
        val redirect = redirectClient.get("/$code")
        assertEquals(HttpStatusCode.Found, redirect.status)
        assertEquals("https://example.com/kotlin", redirect.headers[HttpHeaders.Location])
    }

    @Test
    fun `consulta codigo existente`() = testApplication {
        application { module(UrlShortener()) }

        val created = client.post("/api/urls") {
            contentType(ContentType.Application.Json)
            setBody("""{"url":"https://ktor.io"}""")
        }
        val code = Regex(""""code"\s*:\s*"([^"]+)"""").find(created.bodyAsText())!!.groupValues[1]

        val lookup = client.get("/api/urls/$code")

        assertEquals(HttpStatusCode.OK, lookup.status)
        assertTrue(lookup.bodyAsText().contains("https://ktor.io"))
    }

    @Test
    fun `retorna 400 para url invalida`() = testApplication {
        application { module(UrlShortener()) }

        val response = client.post("/api/urls") {
            contentType(ContentType.Application.Json)
            setBody("""{"url":"javascript:alert(1)"}""")
        }

        assertEquals(HttpStatusCode.BadRequest, response.status)
    }

    @Test
    fun `retorna 404 para codigo inexistente`() = testApplication {
        application { module(UrlShortener()) }

        val response = client.get("/naoexiste")

        assertEquals(HttpStatusCode.NotFound, response.status)
    }
}
