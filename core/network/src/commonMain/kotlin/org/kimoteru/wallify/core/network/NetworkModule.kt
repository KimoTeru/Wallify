package org.kimoteru.wallify.core.network

import io.ktor.client.HttpClient
import org.kimoteru.wallify.core.network.client.DownloadHttpClient
import org.kimoteru.wallify.core.network.client.HttpClientFactory
import org.kimoteru.wallify.core.network.config.ApiBuildConfig
import org.kimoteru.wallify.core.network.config.ApiCredentials
import org.kimoteru.wallify.core.network.config.AppBuild
import org.kimoteru.wallify.core.network.config.NetworkConfig
import org.kimoteru.wallify.core.network.config.apiNetworkConfig
import org.koin.core.annotation.ComponentScan
import org.koin.core.annotation.Configuration
import org.koin.core.annotation.Module
import org.koin.core.annotation.Singleton

/**
 * Shared HTTP stack.
 *
 * The backend address is embedded in `apiNetworkConfig`. Both keys are build constants (`ApiBuildConfig`, generated
 * from `local.properties` or the environment), do not hardcode keys here. The session layer updates
 * `HeadersCollectorRepository` (user token, language) and the client reads it per request. HTTP logging is on in
 * debug builds (`AppBuild`).
 */
@Module
@Configuration
@ComponentScan("org.kimoteru.wallify.core.network")
class NetworkModule {
    /** The keys of the backend from the build of this app. */
    @Singleton
    fun apiCredentials(): ApiCredentials = ApiCredentials(
        accessKey = ApiBuildConfig.ACCESS_KEY,
        secretKey = ApiBuildConfig.SECRET_KEY
    )

    /** How the app reaches the backend; requests are logged only in debug builds. */
    @Singleton
    fun networkConfig(credentials: ApiCredentials, appBuild: AppBuild): NetworkConfig = apiNetworkConfig(
        credentials = credentials,
        isEnabledLogging = appBuild.isDebug
    )

    /** The client of the API, one for the whole app. */
    @Singleton
    fun httpClient(factory: HttpClientFactory): HttpClient = factory.create()

    /** The client for files; a type of its own, so it is not taken for the API client. */
    @Singleton
    fun downloadHttpClient(factory: HttpClientFactory): DownloadHttpClient =
        DownloadHttpClient(factory.createPlain())
}