package org.kimoteru.wallify.core.platform.managers.auth

import com.sun.net.httpserver.HttpExchange
import com.sun.net.httpserver.HttpServer
import java.awt.Desktop
import java.net.BindException
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.URI
import kotlinx.coroutines.withContext
import org.kimoteru.wallify.core.common.dispatcher.AppDispatchers
import org.koin.core.annotation.Singleton

/**
 * Opens the default browser and catches the redirect with a short-lived HTTP server that listens only on the
 * loopback interface. The server lives exactly as long as the sign-in waits, and no outside machine can reach it.
 * [desktop] is reached only here: without desktop support it throws, and the sign-in fails with that error.
 */
@Singleton
class JvmAuthBrowser(
    private val dispatchers: AppDispatchers,
    private val desktop: Lazy<Desktop>
) : AuthBrowser {

    override val redirectUri: String = "http://$LOOPBACK_HOST:$PORT$CALLBACK_PATH"

    override suspend fun open(
        authorizationUrl: String,
        isAnswer: (String) -> Boolean
    ): String? = withContext(dispatchers.io) {
        val browser = desktop.value
        check(browser.isSupported(Desktop.Action.BROWSE)) { "The system cannot open a browser" }

        awaitRedirect(isAnswer) { browser.browse(URI(authorizationUrl)) }
    }

    /** The answer the browser comes back with after [openBrowser], or `null` when the user does not finish. */
    internal suspend fun awaitRedirect(
        isAnswer: (String) -> Boolean,
        openBrowser: () -> Unit
    ): String? {
        val redirect = AwaitedRedirect(isAnswer)
        val server = createServer()
        server.createContext(CALLBACK_PATH) { exchange -> receive(exchange, redirect) }
        server.start()

        return try {
            openBrowser()
            redirect.await()
        } finally {
            server.stop(0)
        }
    }

    /** A server on the return address; fails with [ReturnAddressBusyException] when the port is taken. */
    private fun createServer(): HttpServer = try {
        HttpServer.create(InetSocketAddress(InetAddress.getByName(LOOPBACK_HOST), PORT), 0)
    } catch (error: BindException) {
        throw ReturnAddressBusyException(error)
    }

    /** Passes a request to the waiting sign-in; only the answer to it gets the page that says it is done. */
    private fun receive(
        exchange: HttpExchange,
        redirect: AwaitedRedirect
    ) {
        redirect.offer("http://$LOOPBACK_HOST:$PORT${exchange.requestURI}") { isAccepted ->
            if (isAccepted) showDonePage(exchange) else reject(exchange)
        }
    }

    /** Tells the user in the browser tab that they can go back to the app. */
    private fun showDonePage(exchange: HttpExchange) {
        val body = DONE_PAGE.toByteArray(Charsets.UTF_8)
        exchange.responseHeaders.add("Content-Type", "text/html; charset=utf-8")
        exchange.sendResponseHeaders(200, body.size.toLong())
        exchange.responseBody.use { it.write(body) }
    }

    /** Answers a foreign request with "not found": `-1` means a response without a body. */
    private fun reject(exchange: HttpExchange) {
        exchange.sendResponseHeaders(404, -1)
        exchange.close()
    }

    private companion object {
        /** The loopback address: no other machine can reach the server. */
        const val LOOPBACK_HOST = "127.0.0.1"

        /**
         * The port of the return address, the same as in the redirect URI list on the backend. It is below 49152:
         * from there on the system hands ports out itself, and Windows reserves whole blocks of them.
         */
        const val PORT = 38721

        /** The path of the return address. */
        const val CALLBACK_PATH = "/oauth/callback"

        /** A page of the browser, not of the app, so it cannot use the app resources. */
        const val DONE_PAGE = "<!DOCTYPE html><html><head><meta charset=\"utf-8\"><title>Wallify</title></head>" +
            "<body style=\"font-family:sans-serif;text-align:center;margin-top:20vh\">" +
            "<h2>You can close this tab and return to Wallify.</h2></body></html>"
    }
}