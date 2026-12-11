package io.github.shhhapp.shhh.audio

import android.app.PendingIntent
import android.bluetooth.BluetoothA2dp
import android.bluetooth.BluetoothClass
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothHeadset
import android.bluetooth.BluetoothLeAudio
import android.bluetooth.BluetoothProfile
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import io.github.shhhapp.shhh.R
import io.github.shhhapp.shhh.ToggleActivity
import io.github.shhhapp.shhh.core.HushManager
import io.github.shhhapp.shhh.notify.CountdownNotifier
import io.github.shhhapp.shhh.schedule.HushService

/** The "connection state changed" broadcast of each Bluetooth audio profile. */
private val CONNECTION_ACTIONS = setOf(
    BluetoothHeadset.ACTION_CONNECTION_STATE_CHANGED,
    BluetoothA2dp.ACTION_CONNECTION_STATE_CHANGED,
    BluetoothLeAudio.ACTION_LE_AUDIO_CONNECTION_STATE_CHANGED
)

/**
 * Bluetooth audio device classes that broadcast sound into the room rather
 * than privately into ears. Connecting to one while hushed must NOT un-mute
 * media volume.
 */
private val PUBLIC_AUDIO_DEVICE_CLASSES = setOf(
    BluetoothClass.Device.AUDIO_VIDEO_LOUDSPEAKER,
    BluetoothClass.Device.AUDIO_VIDEO_CAR_AUDIO,
    BluetoothClass.Device.AUDIO_VIDEO_PORTABLE_AUDIO,
    BluetoothClass.Device.AUDIO_VIDEO_HIFI_AUDIO,
    BluetoothClass.Device.AUDIO_VIDEO_VIDEO_DISPLAY_AND_LOUDSPEAKER
)

/**
 * Bluetooth headphones connecting. (Wired ACTION_HEADSET_PLUG cannot wake a
 * dead process — it is registerReceiver-only — so this feature covers
 * Bluetooth audio, which IS manifest-registerable. Receiving it requires the
 * user-granted BLUETOOTH_CONNECT permission, requested when the option is
 * turned on.)
 *
 * Earbuds announce themselves on different profiles: hands-free (calls),
 * A2DP (media) and LE Audio. Public speakers and car stereos are filtered out
 * by Bluetooth device class so walking past a speaker never un-mutes media.
 *
 * When headphones connect while hushed and the option is on, media volume
 * comes back — headphones bother nobody — while the ringer stays hushed.
 * A receiver is a background context, where Android 16+ audio hardening
 * drops volume writes, so the restore is handed to the momentary
 * [HushService], the same route the tile and the timers use. When Android
 * refuses that service start, the restore is attempted here anyway; and
 * whenever the volume did not come back, a one-tap notification offers it
 * through the visible [ToggleActivity] trampoline, which is always allowed.
 */
class HeadsetReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action !in CONNECTION_ACTIONS) return
        val state = intent.getIntExtra(BluetoothProfile.EXTRA_STATE, BluetoothProfile.STATE_DISCONNECTED)
        if (state != BluetoothProfile.STATE_CONNECTED) return
        if (isPublicAudioDevice(intent)) return
        if (!HushManager(context).isHeadphoneRestoreWanted) return

        try {
            context.startForegroundService(
                HushService.intent(context, HushService.ACTION_HEADPHONES_CONNECTED)
            )
        } catch (_: IllegalStateException) {
            // ForegroundServiceStartNotAllowedException is an IllegalStateException.
            restoreMediaOrOffer(context)
        }
    }

    companion object {
        const val NOTIFICATION_ID = 3

        /**
         * Returns true when the connected Bluetooth device explicitly identifies
         * itself as a loudspeaker, car stereo, or room audio system. Returns
         * false for headphones/headsets or when class metadata is absent (some
         * LE Audio earbuds omit classic Class-of-Device).
         */
        internal fun isPublicAudioDevice(intent: Intent): Boolean {
            val device = intent.getParcelableExtra(
                BluetoothDevice.EXTRA_DEVICE,
                BluetoothDevice::class.java
            ) ?: return false
            val deviceClass = try {
                device.bluetoothClass?.deviceClass
            } catch (_: SecurityException) {
                return false
            } ?: return false
            return deviceClass in PUBLIC_AUDIO_DEVICE_CLASSES
        }

        /**
         * Brings media back for freshly connected headphones, or offers to
         * when the write did not land. Does nothing unless the option is on
         * and the phone is still hushed — checked again here because the
         * service runs a moment after the broadcast.
         */
        fun restoreMediaOrOffer(context: Context) {
            val manager = HushManager(context)
            if (!manager.isHeadphoneRestoreWanted) return
            if (manager.onHeadphonesConnected()) {
                manager.refreshSurfaces()
            } else {
                postRestoreOffer(context)
            }
        }

        internal fun postRestoreOffer(context: Context) {
            if (!CountdownNotifier.canNotify(context)) return
            CountdownNotifier.ensureChannels(context)

            val restore = PendingIntent.getActivity(
                context,
                2,
                Intent(context, ToggleActivity::class.java)
                    .setAction(ToggleActivity.ACTION_RESTORE_MEDIA)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )

            val notification = NotificationCompat.Builder(context, CountdownNotifier.CHANNEL_COUNTDOWN)
                .setSmallIcon(R.drawable.ic_volume_up)
                .setContentTitle(context.getString(R.string.headphones_notification_title))
                .setContentText(context.getString(R.string.headphones_notification_text))
                .setContentIntent(restore)
                .setAutoCancel(true)
                .setSilent(true)
                .setCategory(NotificationCompat.CATEGORY_STATUS)
                .build()

            try {
                NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
            } catch (_: SecurityException) {
                // Permission revoked between the check and the call; nothing to do.
            }
        }

        /**
         * Takes the "tap to bring media volume back" offer down. Safe to call
         * when nothing is posted.
         */
        fun cancelRestoreOffer(context: Context) {
            NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID)
        }
    }
}
