package org.kimoteru.wallify.core.network.config

interface NetworkConfig {
    val baseUrl: String

    val isEnabledLogging: Boolean

    val connectTimeoutMillis: Long

    val requestTimeoutMillis: Long

    val socketTimeoutMillis: Long

    val defaultHeaders: Map<String, String>

    val sensitiveHeaders: Set<String>

    companion object {
        const val DEFAULT_TIMEOUT_MILLIS: Long = 30_000L
    }
}

data class StaticNetworkConfig(
    override val baseUrl: String,
    override val isEnabledLogging: Boolean = false,
    override val connectTimeoutMillis: Long = NetworkConfig.DEFAULT_TIMEOUT_MILLIS,
    override val requestTimeoutMillis: Long = NetworkConfig.DEFAULT_TIMEOUT_MILLIS,
    override val socketTimeoutMillis: Long = NetworkConfig.DEFAULT_TIMEOUT_MILLIS,
    override val defaultHeaders: Map<String, String> = emptyMap(),
    override val sensitiveHeaders: Set<String> = setOf("Authorization")
) : NetworkConfig