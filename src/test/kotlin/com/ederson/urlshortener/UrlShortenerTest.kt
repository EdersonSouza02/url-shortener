package com.ederson.urlshortener

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class UrlShortenerTest {
    @Test
    fun `encurta uma url valida`() {
        val shortener = UrlShortener(random = Random(1))

        val created = shortener.shorten("https://example.com/docs")

        assertEquals(6, created.code.length)
        assertEquals("https://example.com/docs", created.originalUrl)
        assertEquals("/${created.code}", created.shortPath)
        assertEquals("https://example.com/docs", shortener.resolve(created.code))
    }

    @Test
    fun `reusa o mesmo codigo para a mesma url`() {
        val shortener = UrlShortener(random = Random(2))

        val first = shortener.shorten("https://kotlinlang.org")
        val second = shortener.shorten("https://kotlinlang.org")

        assertEquals(first.code, second.code)
    }

    @Test
    fun `rejeita url invalida`() {
        val shortener = UrlShortener()

        assertFailsWith<InvalidUrlException> { shortener.shorten("ftp://example.com") }
        assertFailsWith<InvalidUrlException> { shortener.shorten("nao-e-url") }
        assertFailsWith<InvalidUrlException> { shortener.shorten("   ") }
    }

    @Test
    fun `retorna nulo para codigo inexistente`() {
        val shortener = UrlShortener()

        assertNull(shortener.resolve("missing"))
    }

    @Test
    fun `aceita http e https`() {
        val shortener = UrlShortener()

        assertNotNull(shortener.normalize("http://localhost:8080/path"))
        assertNotNull(shortener.normalize("https://harness.io"))
        assertTrue(shortener.normalize("https://harness.io")!!.startsWith("https://"))
    }
}
