package org.kimoteru.wallify.benchmark

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.os.IBinder
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.rules.ExternalResource

private const val CHANNEL = "benchmark"
private const val NOTIFICATION_ID = 1

/**
 * Some phones (vivo) freeze a process as soon as another app is in front, and that is always so here: the measured app
 * is in front, and the benchmark then waits forever. A process with a foreground service is left alone.
 */
class AwakeService : Service() {

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        getSystemService(NotificationManager::class.java)
            .createNotificationChannel(NotificationChannel(CHANNEL, CHANNEL, NotificationManager.IMPORTANCE_LOW))
        startForeground(
            NOTIFICATION_ID,
            Notification.Builder(this, CHANNEL)
                .setSmallIcon(android.R.drawable.ic_menu_recent_history)
                .setContentTitle("Wallify is being measured")
                .build()
        )

        return START_NOT_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null
}

/** Keeps the benchmark awake while its tests run. */
class AwakeRule : ExternalResource() {

    private val context = InstrumentationRegistry.getInstrumentation().context
    private val service = Intent(context, AwakeService::class.java)

    override fun before() {
        context.startForegroundService(service)
    }

    override fun after() {
        context.stopService(service)
    }
}