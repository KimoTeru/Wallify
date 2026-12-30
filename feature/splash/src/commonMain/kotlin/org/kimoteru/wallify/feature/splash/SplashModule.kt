package org.kimoteru.wallify.feature.splash

import org.koin.core.annotation.ComponentScan
import org.koin.core.annotation.Configuration
import org.koin.core.annotation.Module

/** Puts the logic of the splash screen into the Koin graph. */
@Module
@Configuration
@ComponentScan("org.kimoteru.wallify.feature.splash")
class SplashModule