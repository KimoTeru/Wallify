package org.kimoteru.wallify.core.network.config

/**
 * The address, authentication and versioning are defined here and nowhere else.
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

/** The desktop network monitor also checks that its host is reachable. */
internal const val API_BASE_URL = "https://api.unsplash.com/"

internal const val WEB_BASE_URL = "https://unsplash.com/"

/** Authorization lives on another host than the API. */
internal const val OAUTH_BASE_URL = WEB_BASE_URL + "oauth/"

private const val ACCEPT_VERSION_HEADER = "Accept-Version"

private const val AUTHORIZATION_HEADER = "Authorization"

/** The response models are written for this version. */
private const val API_VERSION = "v1"

private const val ACCESS_KEY_SCHEME = "Client-ID"