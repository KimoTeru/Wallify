package org.kimoteru.wallify.core.data.cache

import kotlinx.coroutines.test.TestScope

/** The function of the library with this name is experimental, the one of its scheduler is stable. */
internal fun TestScope.runCurrent() = testScheduler.runCurrent()