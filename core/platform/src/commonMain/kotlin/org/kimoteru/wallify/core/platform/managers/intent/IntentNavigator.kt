package org.kimoteru.wallify.core.platform.managers.intent

/** Opens what is outside the app: pages of the system settings and web addresses. */
interface IntentNavigator {
    /** Opens the page of the app in the system settings, where a refused permission is given. */
    fun openAppSettings()

    /** Opens the settings of the notifications of the app. */
    fun openNotificationSettings()

    /** Opens [url] in the browser of the system. */
    fun openUrl(url: String)
}