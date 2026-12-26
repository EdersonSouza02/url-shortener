package com.ederson.urlshortener

import java.net.URI
import java.util.concurrent.ConcurrentHashMap
import kotlin.random.Random

class UrlShortener(
    private val codeLength: Int = 6,
    private val random: Random = Random.Default,
) {
    private val links = ConcurrentHashMap<String, String>()
    private val alphabet = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789"

    fun shorten(rawUrl: String): ShortenResponse {
        val originalUrl = normalize(rawUrl)
            ?: throw InvalidUrlException("Informe uma URL http ou https válida.")

        val existing = links.entries.firstOrNull { it.value == originalUrl }
        if (existing != null) {
            return ShortenResponse(existing.key, originalUrl, "/${existing.key}")
        }

        val code = generateUniqueCode()
        links[code] = originalUrl
        return ShortenResponse(code, originalUrl, "/$code")
    }

    fun resolve(code: String): String? = links[code]

    fun normalize(rawUrl: String): String? {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) return null

        val uri = try {
            URI(trimmed)
        } catch (_: Exception) {
            return null
        }

        val scheme = uri.scheme?.lowercase() ?: return null
        if (scheme != "http" && scheme != "https") return null
        if (uri.host.isNullOrBlank()) return null
        return uri.toString()
    }

    private fun generateUniqueCode(): String {
        repeat(20) {
            val code = buildString(codeLength) {
                repeat(codeLength) {
                    append(alphabet[random.nextInt(alphabet.length)])
                }
            }
            if (!links.containsKey(code)) return code
        }
        error("Não foi possível gerar um código único.")
    }
}

class InvalidUrlException(message: String) : IllegalArgumentException(message)
