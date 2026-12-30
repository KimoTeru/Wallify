package org.kimoteru.wallify.feature.random

import org.koin.core.annotation.ComponentScan
import org.koin.core.annotation.Configuration
import org.koin.core.annotation.Module

/** Koin bindings of the random screen: its logic and its repository, found by the scan of the package. */
@Module
@Configuration
@ComponentScan("org.kimoteru.wallify.feature.random")
class RandomModule