package org.kimoteru.wallify.feature.photo

import org.koin.core.annotation.ComponentScan
import org.koin.core.annotation.Configuration
import org.koin.core.annotation.Module

/** Koin module of the photo screen: its logics and its repository. */
@Module
@Configuration
@ComponentScan("org.kimoteru.wallify.feature.photo")
class PhotoModule