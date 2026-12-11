package io.github.shhhapp.shhh.schedule

import android.app.Notification
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.IBinder
import androidx.core.app.NotificationCompat
import io.github.shhhapp.shhh.R
import io.github.shhhapp.shhh.audio.HeadsetReceiver
import io.github.shhhapp.shhh.core.HushManager
import io.github.shhhapp.shhh.core.QuietModeController
import io.github.shhhapp.shhh.notify.CountdownNotifier
import java.time.LocalDateTime
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Momentary foreground service that applies a scheduled hush transition and
 * stops. Runs for well under a second; its notification is silent and
 * minimum-importance, so it never visibly interrupts.
 *
 * Volume writes and bounded settle checks run off the main thread on a
 * single-threaded worker dispatcher so incoming intents execute in order
 * without ever stalling the UI thread.
 */
class HushService : Service() {

    private var serviceScope: CoroutineScope? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startAsForeground()
        val scope = serviceScope ?: CoroutineScope(SupervisorJob() + workerDispatcher).also {
            serviceScope = it
        }
        scope.launch {
            try {
                handleIntent(intent)
            } finally {
                stopSelf(startId)
            }
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        serviceScope?.cancel()
        serviceScope = null
        super.onDestroy()
    }

    internal fun handleIntent(intent: Intent?, now: LocalDateTime = LocalDateTime.now()) {
        val manager = HushManager(this)
        when (intent?.action) {
            HushAlarms.ACTION_TIMER_RESTORE -> manager.onTimerFired()

            // The tile flips itself optimistically when it sends this; on a
            // refused toggle nothing changed, so re-publish reality to snap
            // the tile (and widget) back. Successful toggles refresh inside
            // HushManager already.
            ACTION_TOGGLE -> if (manager.toggle() !is QuietModeController.Result.Success) {
                manager.refreshSurfaces()
            }
            // Refused the same way (a timed hush without the "Alarms &
            // reminders" grant changes nothing): re-publish reality.
            ACTION_HUSH -> {
                val result = manager.hush(durationMinutes = intent.durationExtra())
                if (result !is QuietModeController.Result.Success) manager.refreshSurfaces()
            }
            ACTION_UNHUSH -> manager.unhush()
            ACTION_RESTORE_MEDIA -> if (manager.restoreMediaOnly()) manager.refreshSurfaces()
            // Bluetooth headphones connected while hushed; the receiver that
            // heard it is a background context and cannot write the volume.
            ACTION_HEADPHONES_CONNECTED -> HeadsetReceiver.restoreMediaOrOffer(this)

            HushAlarms.ACTION_QUIET_START -> {
                manager.hushForQuietWindow(now)
                // Line up the next occurrence.
                HushAlarms.syncQuietHoursAlarm(this, now)
            }
        }
    }

    private fun startAsForeground() {
        CountdownNotifier.ensureChannels(this)
        val notification: Notification =
            NotificationCompat.Builder(this, CountdownNotifier.CHANNEL_SERVICE)
                .setSmallIcon(R.drawable.ic_vibration)
                .setContentTitle(getString(R.string.service_notification_title))
                .setSilent(true)
                .build()
        startForeground(
            NOTIFICATION_ID,
            notification,
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
        )
    }

    /** Accepts both int and string extras, matching ToggleActivity. */
    private fun Intent.durationExtra(): Long? {
        val fromInt = getIntExtra(EXTRA_DURATION_MINUTES, -1)
        if (fromInt > 0) return fromInt.toLong()
        return getStringExtra(EXTRA_DURATION_MINUTES)?.toLongOrNull()?.takeIf { it > 0 }
    }

    companion object {
        private const val NOTIFICATION_ID = 2

        /** Runs service work off the main thread in order; overridable in tests. */
        internal var workerDispatcher: CoroutineDispatcher =
            Dispatchers.Default.limitedParallelism(1)

        const val ACTION_TOGGLE = "io.github.shhhapp.shhh.service.TOGGLE"
        const val ACTION_HUSH = "io.github.shhhapp.shhh.service.HUSH"
        const val ACTION_UNHUSH = "io.github.shhhapp.shhh.service.UNHUSH"
        const val ACTION_RESTORE_MEDIA = "io.github.shhhapp.shhh.service.RESTORE_MEDIA"
        const val ACTION_HEADPHONES_CONNECTED =
            "io.github.shhhapp.shhh.service.HEADPHONES_CONNECTED"
        const val EXTRA_DURATION_MINUTES = "duration_minutes"

        /** The intent a surface with no UI of its own uses to change hush state. */
        fun intent(context: Context, action: String): Intent =
            Intent(context, HushService::class.java).setAction(action)
    }
}
