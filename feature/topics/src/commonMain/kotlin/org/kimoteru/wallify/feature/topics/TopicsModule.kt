package org.kimoteru.wallify.feature.topics

import org.koin.core.annotation.ComponentScan
import org.koin.core.annotation.Configuration
import org.koin.core.annotation.Module

/** Koin bindings of the topics screen: its logic and its repository, found by the scan of the package. */
@Module
@Configuration
@ComponentScan("org.kimoteru.wallify.feature.topics")
class TopicsModule