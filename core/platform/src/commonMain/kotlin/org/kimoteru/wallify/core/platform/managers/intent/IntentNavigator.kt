package org.kimoteru.wallify.core.platform.managers.intent

interface IntentNavigator {
    fun openAppSettings()

    fun openNotificationSettings()

    fun openUrl(url: String)
}