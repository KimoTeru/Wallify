package org.kimoteru.wallify.core.network

import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.get
import java.io.ByteArrayOutputStream
import java.io.PrintStream
import java.util.ServiceLoader
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlinx.coroutines.runBlocking
import org.kimoteru.wallify.core.network.client.HttpClientFactory
import org.kimoteru.wallify.core.network.config.StaticNetworkConfig
import org.kimoteru.wallify.core.network.headers.HeadersCollectorRepositoryImpl
import org.kimoteru.wallify.core.network.session.SessionExpiryCollectorImpl
import org.kimoteru.wallify.core.network.stats.RequestStatsCollectorImpl

/** What a developer sees in the console of the desktop app; Logcat gets the same lines through the same `log`. */
class HttpLogTest {

    @Test
    fun requestAndItsAnswerAreSeenInTheConsole() {
        val printed = printedBy(enableLogging = true)

        assertContains(printed, "https://api.example.com/photos/p1")
        assertContains(printed, "200")
    }

    @Test
    fun keyIsNeverPrinted() {
        assertFalse("abc-key" in printedBy(enableLogging = true))
    }

    @Test
    fun releaseBuildPrintsNothing() {
        assertEquals("", printedBy(enableLogging = false))
    }

    /** Without a provider SLF4J, the logger inside Ktor, prints a warning at the start of the app. */
    @Test
    fun loggerInsideKtorHasAProvider() {
        val providers = ServiceLoader.load(Class.forName("org.slf4j.spi.SLF4JServiceProvider"))

        assertEquals(1, providers.count())
    }

    private fun printedBy(enableLogging: Boolean): String {
        val console = System.out
        val captured = ByteArrayOutputStream()
        System.setOut(PrintStream(captured, true))
        try {
            runBlocking {
                val client = HttpClientFactory(
                    networkConfig = StaticNetworkConfig(
                        baseUrl = "https://api.example.com",
                        defaultHeaders = mapOf("Authorization" to "Client-ID abc-key"),
                        isEnabledLogging = enableLogging
                    ),
                    headersCollector = HeadersCollectorRepositoryImpl(),
                    requestStatsCollector = RequestStatsCollectorImpl(),
                    sessionExpiryCollector = SessionExpiryCollectorImpl()
                ).create(engine = MockEngine { respond(content = "{}") })

                client.get("photos/p1")
                client.close()
            }
        } finally {
            System.setOut(console)
        }
        return captured.toString()
    }
}