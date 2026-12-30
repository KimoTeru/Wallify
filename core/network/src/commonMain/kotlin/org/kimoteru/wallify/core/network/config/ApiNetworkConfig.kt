package org.kimoteru.wallify.core.network.config

/**
 * Builds the [NetworkConfig] for the Unsplash API.
 *
 * The address, authentication and versioning are defined here and nowhere else.
 * Change them in this function if the backend uses another scheme.
 * The access key of [credentials] must come from the build or the environment, never from VCS.
 */
fun apiNetworkConfig(
    credentials: ApiCredentials,
    isEnabledLogging: Boolean = false
): NetworkConfig = StaticNetworkConfig(
    baseUrl = API_BASE_URL,
    isEnabledLogging = isEnabledLogging,
    defaultHeaders = mapOf(
        ACCEPT_VERSION_HEADER to API_VERSION,
        AUTHORIZATION_HEADER to "$ACCESS_KEY_SCHEME ${credentials.accessKey}"
    )
)

/** Address of the API; the desktop network monitor checks that its host is reachable. */
internal const val API_BASE_URL = "https://api.unsplash.com/"

/** Address of the backend's website; the pages the app opens in the browser and the authorization live there. */
internal const val WEB_BASE_URL = "https://unsplash.com/"

/** Address of the user authorization endpoints; they live on another host than the API. */
internal const val OAUTH_BASE_URL = WEB_BASE_URL + "oauth/"

/** Header that pins the version of the API. */
private const val ACCEPT_VERSION_HEADER = "Accept-Version"

/** Header that tells who asks: the app or a signed-in user. */
private const val AUTHORIZATION_HEADER = "Authorization"

/** The version of the API the response models are written for. */
private const val API_VERSION = "v1"

/** Scheme of the header for a request without a user. */
private const val ACCESS_KEY_SCHEME = "Client-ID"