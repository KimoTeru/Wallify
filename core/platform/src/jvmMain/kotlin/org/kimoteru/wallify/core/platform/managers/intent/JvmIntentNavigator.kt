package org.kimoteru.wallify.core.platform.managers.intent

import java.awt.Desktop
import java.net.URI
import org.kimoteru.wallify.core.common.log.log
import org.koin.core.annotation.Singleton

/** Opens addresses in the browser of a computer; its system has no settings pages of the app. */
@Singleton
class JvmIntentNavigator(
    private val desktop: Lazy<Desktop>
) : IntentNavigator {
    override fun openAppSettings() = Unit
    override fun openNotificationSettings() = Unit

    override fun openUrl(url: String) {
        // No desktop or no browser: nothing to do, the app keeps running.
        runCatching { desktop.value.browse(URI(url)) }
            .onFailure { exception -> log { "The address was not opened: ${exception.message}" } }
    }
}