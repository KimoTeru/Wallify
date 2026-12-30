package org.kimoteru.wallify.core.network.config

/**
 * Host, timeouts and static headers for the shared HTTP client.
 * The application supplies every value. This module embeds no secrets.
 */
interface NetworkConfig {
    /** Address of the backend that the paths of the requests are added to. */
    val baseUrl: String

    /** Requests and answers are written to the log. */
    val isEnabledLogging: Boolean

    /** The longest wait for a connection. */
    val connectTimeoutMillis: Long

    /** The longest a whole request may take, the answer included. */
    val requestTimeoutMillis: Long

    /** The longest silence between two parts of an answer. */
    val socketTimeoutMillis: Long

    /** Headers added to every request, e.g. `Authorization` and `Accept-Version`. */
    val defaultHeaders: Map<String, String>

    /** Header names whose values are masked in logs. */
    val sensitiveHeaders: Set<String>

    companion object {
        /** Each of the three timeouts unless the application asks for another. */
        const val DEFAULT_TIMEOUT_MILLIS: Long = 30_000L
    }
}

/** A [NetworkConfig] with values fixed when it is created. */
data class StaticNetworkConfig(
    override val baseUrl: String,
    override val isEnabledLogging: Boolean = false,
    override val connectTimeoutMillis: Long = NetworkConfig.DEFAULT_TIMEOUT_MILLIS,
    override val requestTimeoutMillis: Long = NetworkConfig.DEFAULT_TIMEOUT_MILLIS,
    override val socketTimeoutMillis: Long = NetworkConfig.DEFAULT_TIMEOUT_MILLIS,
    override val defaultHeaders: Map<String, String> = emptyMap(),
    override val sensitiveHeaders: Set<String> = setOf("Authorization")
) : NetworkConfig