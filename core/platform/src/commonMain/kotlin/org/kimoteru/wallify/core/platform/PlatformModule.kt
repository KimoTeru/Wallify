package org.kimoteru.wallify.core.platform

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import org.kimoteru.wallify.core.common.dispatcher.AppDispatchers
import org.kimoteru.wallify.core.common.dispatcher.AppDispatchersImpl
import org.koin.core.annotation.ComponentScan
import org.koin.core.annotation.Configuration
import org.koin.core.annotation.Module
import org.koin.core.annotation.Singleton

/** Koin module of the platform: its managers and what the whole app shares for background work. */
@Module(includes = [PlatformSystemModule::class])
@Configuration
@ComponentScan("org.kimoteru.wallify.core.platform")
class PlatformModule {
    /** The dispatchers every class takes, so that a test can replace them. */
    @Singleton
    fun appDispatchers(): AppDispatchers = AppDispatchersImpl()

    /** The scope of work that outlives screens; a failure of one child does not cancel the others. */
    @Singleton
    fun coroutineScope(dispatchers: AppDispatchers): CoroutineScope = CoroutineScope(SupervisorJob() + dispatchers.io)
}