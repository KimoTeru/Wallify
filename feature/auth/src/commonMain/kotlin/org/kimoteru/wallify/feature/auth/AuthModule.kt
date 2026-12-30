package org.kimoteru.wallify.feature.auth

import org.koin.core.annotation.ComponentScan
import org.koin.core.annotation.Configuration
import org.koin.core.annotation.Module

/** Puts the logic and the screen repository of the sign-in into the Koin graph. */
@Module
@Configuration
@ComponentScan("org.kimoteru.wallify.feature.auth")
class AuthModule