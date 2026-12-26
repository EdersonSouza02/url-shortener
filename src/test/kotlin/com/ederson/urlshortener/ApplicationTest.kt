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
