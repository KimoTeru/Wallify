package org.kimoteru.wallify.feature.downloads

import org.koin.core.annotation.ComponentScan
import org.koin.core.annotation.Configuration
import org.koin.core.annotation.Module

/** The Koin module of the downloads feature: the logic and the repository of its screen. */
@Module
@Configuration
@ComponentScan("org.kimoteru.wallify.feature.downloads")
class DownloadsModule