package com.ederson.urlshortener

import io.split.client.SplitClient
import io.split.client.SplitClientConfig
import io.split.client.SplitFactoryBuilder
import org.slf4j.LoggerFactory

fun interface FeatureFlags {
    fun isOn(flag: String, key: String): Boolean
}

class StaticFeatureFlags(
    private val enabled: Boolean,
) : FeatureFlags {
    override fun isOn(flag: String, key: String): Boolean = enabled
}

class HarnessFeatureFlags private constructor(
    private val client: SplitClient?,
) : FeatureFlags {
    override fun isOn(flag: String, key: String): Boolean {
        val treatment = client?.getTreatment(key, flag) ?: return false
        return treatment.equals("on", ignoreCase = true)
    }

    fun close() {
        client?.destroy()
    }

    companion object {
        const val NEW_INTERFACE_FLAG = "nova_interface"
        private val logger = LoggerFactory.getLogger(HarnessFeatureFlags::class.java)

        fun fromEnvironment(): HarnessFeatureFlags {
            val apiKey = System.getenv("HARNESS_FME_SDK_KEY")?.trim().orEmpty()
            if (apiKey.isEmpty()) {
                logger.warn("HARNESS_FME_SDK_KEY ausente. Feature flags ficam desligadas.")
                return HarnessFeatureFlags(null)
            }

            return try {
                val config = SplitClientConfig.builder()
                    .setBlockUntilReadyTimeout(10_000)
                    .build()
                val client = SplitFactoryBuilder.build(apiKey, config).client()
                client.blockUntilReady()
                logger.info("Harness Feature Flags conectado.")
                HarnessFeatureFlags(client)
            } catch (error: Exception) {
                logger.error("Falha ao iniciar Harness Feature Flags. Usando comportamento antigo.", error)
                HarnessFeatureFlags(null)
            }
        }
    }
}
