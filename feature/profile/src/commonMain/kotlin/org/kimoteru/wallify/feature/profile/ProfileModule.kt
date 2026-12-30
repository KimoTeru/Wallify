package org.kimoteru.wallify.feature.profile

import org.koin.core.annotation.ComponentScan
import org.koin.core.annotation.Configuration
import org.koin.core.annotation.Module

/** Puts the logic and the repository of the profile screen into the Koin graph. */
@Module
@Configuration
@ComponentScan("org.kimoteru.wallify.feature.profile")
class ProfileModule