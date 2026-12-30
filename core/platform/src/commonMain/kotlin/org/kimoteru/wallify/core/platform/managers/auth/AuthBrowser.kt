package org.kimoteru.wallify.core.platform.managers.auth

/**
 * The redirect address differs per platform and must be listed in the redirect URIs of the application on the backend
 * (`docs/setup/config-and-secrets.md`).
 */
interface AuthBrowser {

    val redirectUri: String

    /**
     * Opens [authorizationUrl] in the browser and suspends until a redirect that [isAnswer] accepts arrives; any
     * other one is dropped and the waiting goes on, because any page or app can open the redirect address.
     * Returns the full redirect address, or `null` when the user did not come back in time.
     * Cancelling the caller stops the waiting. Throws when the browser cannot be opened.
     */
    suspend fun open(
        authorizationUrl: String,
        isAnswer: (String) -> Boolean
    ): String?
}