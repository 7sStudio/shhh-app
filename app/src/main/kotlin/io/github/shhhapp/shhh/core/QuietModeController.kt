package io.github.shhhapp.shhh.core

import android.app.NotificationManager
import android.content.Context
import android.media.AudioManager
import android.os.SystemClock

/**
 * Applies and reads the quiet-mode state. Pure audio logic — timers, alarms
 * and notifications are orchestrated one level up in [HushManager].
 *
 * Quiet ON  = ring volume 0 + media volume 0 (+ unlinked notification volume 0
 *             when the device separates ring and notification sliders).
 *             If the phone is ALREADY on vibrate/silent (ring == 0) when
 *             hushed, Shhh mutes media (and unlinked notifications) without
 *             claiming ownership of the ring slider — so un-hushing brings
 *             media back without ambushing the user by turning their ringer on.
 * Quiet OFF = restores whichever streams Shhh silenced (previous level or a
 *             fixed percentage for media, per settings), each only while it is
 *             still at 0: a slider the user already raised is theirs.
 *
 * Shhh moves volume sliders and nothing else. It deliberately never calls
 * [AudioManager.setRingerMode]: that is AOSP's *external* ringer path, wired
 * straight into ZenModeHelper.onSetRingerModeExternal, where a NORMAL or
 * VIBRATE target ends whatever Do Not Disturb / Bedtime / driving mode the
 * user has running, and a SILENT target starts one. Stream-volume writes take
 * the *internal* path instead, which leaves zen untouched in both directions.
 *
 * Consequence, and the intended behaviour: while a Do Not Disturb mode is
 * active, DND wins. Un-hushing restores the sliders but the phone stays as
 * quiet as the user's own DND policy says it should be.
 */
class QuietModeController(
    context: Context,
    private val settings: ShhhSettings = ShhhSettings(context)
) {

    private val audioManager =
        context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val notificationManager =
        context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    /**
     * Do Not Disturb access, needed ONLY to move the ring volume across the
     * silent boundary while a zen mode is already active — AudioService throws
     * SecurityException("Not allowed to change Do Not Disturb state") there.
     * With no zen running, shhh works without this permission entirely.
     */
    val hasDndAccess: Boolean
        get() = notificationManager.isNotificationPolicyAccessGranted

    /**
     * True while any Do Not Disturb mode is active (the DND tile, Bedtime,
     * driving — all zen modes). UNKNOWN reads as inactive so a filter the
     * system cannot report never blanks out the real state.
     */
    val isDndActive: Boolean
        get() = when (notificationManager.currentInterruptionFilter) {
            NotificationManager.INTERRUPTION_FILTER_ALL,
            NotificationManager.INTERRUPTION_FILTER_UNKNOWN -> false
            else -> true
        }

    /**
     * False only in the one situation Android actually refuses shhh: a zen
     * mode is running AND Do Not Disturb access was never granted, so every
     * ring-volume write across the silent boundary throws. With no zen
     * running shhh needs no permission at all.
     */
    val canChangeSound: Boolean
        get() = hasDndAccess || !isDndActive || zenOwnsRingVolume

    /** True when the ring stream is currently above zero. */
    val isRingAudible: Boolean
        get() = audioManager.getStreamVolume(AudioManager.STREAM_RING) > 0

    /** True when the media stream is currently above zero. */
    val isMediaAudible: Boolean
        get() = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC) > 0

    /**
     * True under the zen modes that take the ring stream over completely
     * ("Alarms only" and "Total silence"). Under those two filters shhh leaves
     * the ring alone entirely — writing it would end the user's zen mode —
     * mutes media only, and trusts the remembered state.
     */
    private val zenOwnsRingVolume: Boolean
        get() = when (notificationManager.currentInterruptionFilter) {
            NotificationManager.INTERRUPTION_FILTER_ALARMS,
            NotificationManager.INTERRUPTION_FILTER_NONE -> true
            else -> false
        }

    /**
     * True when the phone is actually hushed:
     *  - Under a ring-masking zen (Alarms only / Total silence), falls back to
     *    the last known state because the ring slider always reads 0.
     *  - During an active Shhh session that muted the ringer: true while ring
     *    stays at 0 (connecting headphones or raising media keeps the hush and
     *    timer alive until the ringer is raised or Shhh un-hushes).
     *  - During an active Shhh session started on an already-vibrate phone
     *    (media-only hush): true while media stays at 0.
     *  - With no active Shhh session: true only when BOTH ring AND media are 0,
     *    so a phone that is simply on vibrate with loud media is NOT falsely
     *    reported as hushed.
     */
    val isQuiet: Boolean
        get() {
            if (zenOwnsRingVolume) return settings.lastKnownQuiet
            val ringMuted = audioManager.getStreamVolume(AudioManager.STREAM_RING) == 0
            val mediaMuted = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC) == 0
            val quiet = if (settings.shhhSessionActive) {
                if (settings.shhhMutedRing) ringMuted else mediaMuted
            } else {
                ringMuted && mediaMuted
            }
            if (settings.lastKnownQuiet != quiet) settings.lastKnownQuiet = quiet
            return quiet
        }

    /**
     * Clears Shhh's active session markers when the phone is observed audible
     * outside Shhh (e.g., user raised volume via hardware keys).
     */
    fun clearSession() {
        settings.shhhSessionActive = false
        settings.shhhMutedRing = false
        settings.shhhMutedNotification = false
    }

    sealed interface Result {
        /** Toggle applied; [quiet] is the new state. */
        data class Success(val quiet: Boolean) : Result

        /** Do Not Disturb access has not been granted; nothing was changed. */
        data object NeedsDndAccess : Result

        /**
         * A timed hush was asked for, but the "Alarms & reminders" grant
         * (SCHEDULE_EXACT_ALARM) is missing, so nothing could bring the sound
         * back when the time is up. Nothing was changed. Returned by
         * [HushManager], which owns the timer; this class never produces it.
         */
        data object NeedsExactAlarmAccess : Result

        /** The OS silently ignored the volume write (e.g., background hardening). */
        data object Blocked : Result
    }

    /** Flips quiet mode based on the phone's actual current state. */
    fun toggle(): Result = if (isQuiet) restoreSound() else goQuiet()

    /**
     * Silences ring (when audible), unlinked notification volume (when audible),
     * and media volume.
     *
     * When the phone is already on vibrate/silent (`ring == 0`), Shhh leaves
     * the ring slider alone, remembers `shhhMutedRing = false`, and focuses on
     * muting media (and unlinked notifications). If the OS silently ignores the
     * primary stream write (never settles to 0), returns [Result.Blocked] rather
     * than falsely reporting success.
     */
    fun goQuiet(): Result = try {
        val ring = audioManager.getStreamVolume(AudioManager.STREAM_RING)
        val media = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
        val mutedRing: Boolean

        if (zenOwnsRingVolume) {
            mutedRing = false
            if (media > 0) settings.previousMediaVolume = media
            setStreamBestEffort(AudioManager.STREAM_MUSIC, 0)
        } else if (ring > 0) {
            if (!applyStreamVolume(AudioManager.STREAM_RING, 0)) {
                return Result.Blocked
            }
            settings.previousRingVolume = ring
            mutedRing = true

            muteUnlinkedNotificationBestEffort()

            if (media > 0) settings.previousMediaVolume = media
            setStreamBestEffort(AudioManager.STREAM_MUSIC, 0)
        } else {
            // Phone is already on vibrate/silent: mute media (and unlinked
            // notifications) without taking ownership of the ring slider.
            mutedRing = false
            if (media > 0) {
                if (!applyStreamVolume(AudioManager.STREAM_MUSIC, 0)) {
                    return Result.Blocked
                }
                settings.previousMediaVolume = media
            }
            muteUnlinkedNotificationBestEffort()
        }

        settings.shhhSessionActive = true
        settings.shhhMutedRing = mutedRing
        settings.lastKnownQuiet = true
        Result.Success(quiet = true)
    } catch (_: SecurityException) {
        Result.NeedsDndAccess
    }

    /**
     * Restores the streams Shhh silenced, never overwriting a slider the user
     * has already raised above 0.
     *
     * When Shhh hushed a phone that was already on vibrate (`shhhSessionActive`
     * with `!shhhMutedRing`), the ring slider is intentionally left at 0 so
     * un-hushing brings media back without turning the ringer on unexpectedly.
     * When no Shhh session was active (user muted everything manually outside
     * Shhh and tapped Unhush), both ring and media are restored.
     */
    fun restoreSound(): Result = try {
        val shouldRestoreRing = !settings.shhhSessionActive || settings.shhhMutedRing

        if (shouldRestoreRing &&
            !zenOwnsRingVolume &&
            audioManager.getStreamVolume(AudioManager.STREAM_RING) == 0
        ) {
            applyStreamVolume(AudioManager.STREAM_RING, restoreTargetRingVolume())
        }

        if (settings.shhhMutedNotification &&
            !zenOwnsRingVolume &&
            audioManager.getStreamVolume(AudioManager.STREAM_NOTIFICATION) == 0
        ) {
            setStreamBestEffort(
                AudioManager.STREAM_NOTIFICATION,
                restoreTargetNotificationVolume()
            )
        }

        if (audioManager.getStreamVolume(AudioManager.STREAM_MUSIC) == 0) {
            val targetMedia = restoreTargetVolume()
            if (!shouldRestoreRing && !zenOwnsRingVolume) {
                applyStreamVolume(AudioManager.STREAM_MUSIC, targetMedia)
            } else {
                setStreamBestEffort(AudioManager.STREAM_MUSIC, targetMedia)
            }
        }

        clearSession()
        settings.lastKnownQuiet = false
        Result.Success(quiet = false)
    } catch (_: SecurityException) {
        Result.NeedsDndAccess
    }

    /**
     * On Android 14+ devices with unlinked Ring and Notification sliders,
     * setting STREAM_RING to 0 leaves STREAM_NOTIFICATION audible. Mute it
     * best-effort and remember the level so [restoreSound] brings it back.
     * When sliders are linked, STREAM_NOTIFICATION is already 0 here so this
     * is a no-op.
     */
    private fun muteUnlinkedNotificationBestEffort() {
        val notif = audioManager.getStreamVolume(AudioManager.STREAM_NOTIFICATION)
        if (notif > 0) {
            settings.previousNotificationVolume = notif
            settings.shhhMutedNotification = true
            setStreamBestEffort(AudioManager.STREAM_NOTIFICATION, 0)
        } else {
            settings.shhhMutedNotification = false
        }
    }

    /**
     * Writes [target] to [stream], then waits (bounded) until AudioService
     * reflects it. Returns true if the stream settled on [target], false if
     * the deadline elapsed without matching.
     */
    private fun applyStreamVolume(stream: Int, target: Int): Boolean {
        audioManager.setStreamVolume(stream, target, 0)
        val deadline = SystemClock.uptimeMillis() + VOLUME_SETTLE_TIMEOUT_MS
        while (audioManager.getStreamVolume(stream) != target &&
            SystemClock.uptimeMillis() < deadline
        ) {
            SystemClock.sleep(VOLUME_SETTLE_POLL_MS)
        }
        return audioManager.getStreamVolume(stream) == target
    }

    /**
     * Best-effort write for secondary streams (media after ring, or unlinked
     * notification): Android can refuse them on their own (Total silence drops
     * media writes outright) and that must not invalidate a primary transition
     * that already went through.
     */
    private fun setStreamBestEffort(stream: Int, target: Int) {
        try {
            audioManager.setStreamVolume(stream, target, 0)
        } catch (_: SecurityException) {
            // Primary stream already moved; nothing to undo.
        }
    }

    /**
     * Restores ONLY the media volume, leaving the ring hushed (headphones
     * case). Media already above 0 means media is back, whoever brought it
     * back: nothing is written and the answer is true, the same rule as
     * [restoreSound].
     */
    fun restoreMediaVolumeOnly(): Boolean = try {
        if (audioManager.getStreamVolume(AudioManager.STREAM_MUSIC) == 0) {
            audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, restoreTargetVolume(), 0)
        }
        audioManager.getStreamVolume(AudioManager.STREAM_MUSIC) > 0
    } catch (_: SecurityException) {
        false
    }

    private companion object {
        // A stream-volume write settles in 1-3 polls on real devices; this
        // ceiling keeps any refused/masked write tightly bounded.
        const val VOLUME_SETTLE_TIMEOUT_MS = 250L
        const val VOLUME_SETTLE_POLL_MS = 10L
    }

    /** The ring level to come back to; half of max when nothing was saved. */
    private fun restoreTargetRingVolume(): Int {
        val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_RING)
        val saved = settings.previousRingVolume
        return if (saved in 1..max) saved else (max / 2).coerceAtLeast(1)
    }

    private fun restoreTargetNotificationVolume(): Int {
        val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_NOTIFICATION)
        val saved = settings.previousNotificationVolume
        return if (saved in 1..max) saved else (max / 2).coerceAtLeast(1)
    }

    private fun restoreTargetVolume(): Int {
        val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        return when (settings.restoreMode) {
            ShhhSettings.RestoreMode.FIXED ->
                (max * settings.fixedRestorePercent / 100).coerceIn(1, max)
            ShhhSettings.RestoreMode.PREVIOUS -> {
                val saved = settings.previousMediaVolume
                if (saved in 1..max) saved else (max / 2).coerceAtLeast(1)
            }
        }
    }
}
