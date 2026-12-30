package org.kimoteru.wallify.feature.feed

import org.koin.core.annotation.ComponentScan
import org.koin.core.annotation.Configuration
import org.koin.core.annotation.Module

/** Puts the logic and the repository of the feed screen into the Koin graph. */
@Module
@Configuration
@ComponentScan("org.kimoteru.wallify.feature.feed")
class FeedModule