package org.kimoteru.wallify.feature.collections

import org.koin.core.annotation.ComponentScan
import org.koin.core.annotation.Configuration
import org.koin.core.annotation.Module

/** Puts the logics and the repositories of the two collection screens into the Koin graph. */
@Module
@Configuration
@ComponentScan("org.kimoteru.wallify.feature.collections")
class CollectionsModule