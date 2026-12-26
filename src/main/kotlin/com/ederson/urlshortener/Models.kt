package com.ederson.urlshortener

import kotlinx.serialization.Serializable

@Serializable
data class ShortenRequest(val url: String)

@Serializable
data class ShortenResponse(
    val code: String,
    val originalUrl: String,
    val shortPath: String,
)

@Serializable
data class ErrorResponse(val message: String)

@Serializable
data class HealthResponse(val status: String)

@Serializable
data class FeatureResponse(
    val flag: String,
    val enabled: Boolean,
    val variant: String,
)
