package org.kimoteru.wallify.feature.main

import org.koin.core.annotation.ComponentScan
import org.koin.core.annotation.Configuration
import org.koin.core.annotation.Module

/** Puts the logic of the tab navigation into the Koin graph. */
@Module
@Configuration
@ComponentScan("org.kimoteru.wallify.feature.main")
class MainModule