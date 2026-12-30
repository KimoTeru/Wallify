package org.kimoteru.wallify.core.network

import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.pluginOrNull
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import org.kimoteru.wallify.core.network.client.HttpClientFactory
import org.kimoteru.wallify.core.network.config.AppBuild
import org.kimoteru.wallify.core.network.config.JvmAppBuild
import org.kimoteru.wallify.core.network.config.NetworkConfig
import org.kimoteru.wallify.core.network.config.StaticNetworkConfig
import org.kimoteru.wallify.core.network.headers.HeadersCollectorRepositoryImpl
import org.kimoteru.wallify.core.network.session.SessionExpiryCollectorImpl
import org.kimoteru.wallify.core.network.stats.RequestStatsCollectorImpl

class NetworkModuleTest {

    private val module = NetworkModule()

    /** The keys are never compared here by value: a failed test would print them. */
    @Test
    fun configIsBuiltFromTheKeysOfTheBuild() {
        val credentials = module.apiCredentials()
        val release = module.networkConfig(credentials, build(isDebug = false))
        val debug = module.networkConfig(credentials, build(isDebug = true))

        assertTrue(credentials.accessKey.isNotBlank() && credentials.secretKey.isNotBlank())
        assertFalse(release.isEnabledLogging)
        assertTrue(debug.isEnabledLogging)
    }

    @Test
    fun clientsAreMadeWithTheEngineOfThePlatform() {
        val factory = factory(StaticNetworkConfig(baseUrl = "https://api.example.com"))
        val client = module.httpClient(factory)
        val downloads = module.downloadHttpClient(factory).client

        assertNotNull(client.pluginOrNull(HttpTimeout))
        assertNotNull(downloads.pluginOrNull(HttpTimeout))
        client.close()
        downloads.close()
    }

    @Test
    fun clientWithoutAnAddressIsAMistake() {
        assertFailsWith<IllegalArgumentException> { factory(StaticNetworkConfig(baseUrl = " ")) }
    }

    @Test
    fun debugBuildIsToldByItsProperty() {
        assertFalse(JvmAppBuild().isDebug)

        System.setProperty(DEBUG, "true")
        val isDebug = JvmAppBuild().isDebug
        System.clearProperty(DEBUG)

        assertEquals(true, isDebug)
    }

    private fun build(isDebug: Boolean) = object : AppBuild {
        override val isDebug = isDebug
    }

    private fun factory(config: NetworkConfig) = HttpClientFactory(
        networkConfig = config,
        headersCollector = HeadersCollectorRepositoryImpl(),
        requestStatsCollector = RequestStatsCollectorImpl(),
        sessionExpiryCollector = SessionExpiryCollectorImpl()
    )

    private companion object {
        const val DEBUG = "wallify.debug"
    }
}