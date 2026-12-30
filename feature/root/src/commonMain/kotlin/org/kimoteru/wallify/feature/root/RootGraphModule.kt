package org.kimoteru.wallify.feature.root

import org.koin.core.annotation.ComponentScan
import org.koin.core.annotation.Configuration
import org.koin.core.annotation.Module

/** The Koin module of the root graph: its logic and the repository of its screen. */
@Module
@Configuration
@ComponentScan("org.kimoteru.wallify.feature.root")
class RootGraphModule