package org.kimoteru.wallify.core.platform.managers.intent

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.core.net.toUri
import org.kimoteru.wallify.core.common.log.log
import org.koin.core.annotation.Singleton

/** Opens settings pages and addresses through intents of Android. */
@Singleton
class AndroidIntentNavigator(
    private val context: Context
) : IntentNavigator {
    override fun openAppSettings() {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", context.packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    // Before Android 8 there is no such screen: the start fails and the settings of the app open instead.
    @SuppressLint("InlinedApi")
    override fun openNotificationSettings() {
        val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }.onFailure { openAppSettings() }
    }

    override fun openUrl(url: String) {
        val intent = Intent(Intent.ACTION_VIEW, url.toUri()).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        // No app can open the address (no browser): nothing to do, the app keeps running.
        runCatching { context.startActivity(intent) }
            .onFailure { exception -> log { "The address was not opened: ${exception.message}" } }
    }
}