package io.github.shhhapp.shhh.core

import android.content.Context
import android.service.quicksettings.TileService
import io.github.shhhapp.shhh.audio.HeadsetReceiver
import io.github.shhhapp.shhh.notify.CountdownNotifier
import io.github.shhhapp.shhh.schedule.HushAlarms
import io.github.shhhapp.shhh.tile.ShhhTileService
import io.github.shhhapp.shhh.widget.ShhhWidget
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset

/**
 * The one entry point every surface (app, tile, widget, shortcuts, alarms,
 * automation intents) uses to change hush state. Wraps [QuietModeController]
 * with timer + notification + surface-refresh orchestration so no caller can
 * forget a piece.
 */
class HushManager(private val context: Context) {

    private val settings = ShhhSettings(context)
    private val controller = QuietModeController(context, settings)

    val isQuiet: Boolean get() = controller.isQuiet
    val isRingAudible: Boolean get() = controller.isRingAudible
    val isMediaAudible: Boolean get() = controller.isMediaAudible
    val hasDndAccess: Boolean get() = controller.hasDndAccess
    val isDndActive: Boolean get() = controller.isDndActive
    val canChangeSound: Boolean get() = controller.canChangeSound

    /** End of the running hush timer (epoch millis), or 0 when none. */
    val activeTimerEnd: Long
        get() = settings.timerEndMillis.takeIf { it > System.currentTimeMillis() } ?: 0L

    /**
     * Extends an active timed hush by [additionalMinutes] (capped at 24 h from
     * now), or starts a fresh timed hush if none is currently running.
     */
    fun extendTimer(additionalMinutes: Long): QuietModeController.Result {
        val now = System.currentTimeMillis()
        val base = activeTimerEnd.takeIf { it > now } ?: now
        val maxEnd = now + MAX_TIMED_HUSH_MINUTES * 60_000L
        val target = (base + additionalMinutes.coerceAtLeast(1L) * 60_000L).coerceAtMost(maxEnd)
        return hushTimed(endMillis = target, fromQuietHours = settings.quietHoursTimerActive)
    }

    fun toggle(): QuietModeController.Result =
        if (controller.isQuiet) unhush() else hush()

    /**
     * Hushes, optionally for a limited time. When already hushed, a duration
     * just (re)arms the timer — tapping "30 min" while hushed does what the
     * user expects.
     *
     * A timed hush needs the exact alarm that ends it. Without the "Alarms &
     * reminders" grant it changes nothing and returns
     * [QuietModeController.Result.NeedsExactAlarmAccess]: a hush promising
     * "sound returns at HH:mm" that nothing would ever end is worse than no
     * hush. An untimed hush needs no alarm and is unaffected.
     */
    fun hush(durationMinutes: Long? = null): QuietModeController.Result {
        if (durationMinutes == null) {
            val result = controller.goQuiet()
            if (result is QuietModeController.Result.Success) refreshSurfaces()
            return result
        }
        // Durations arrive from outside too (automation extras, as numbers or
        // strings): bounded here, so no value can overflow into a timer that
        // ends in the past.
        val minutes = durationMinutes.coerceIn(1L, MAX_TIMED_HUSH_MINUTES)
        return hushTimed(
            endMillis = System.currentTimeMillis() + minutes * 60_000L,
            fromQuietHours = false
        )
    }

    /**
     * Hushes until the next time the clock reads [minutesOfDay] (minutes
     * after midnight): later today, or tomorrow when that time has already
     * passed — picking the current minute means a full day, never "now".
     */
    fun hushUntilTimeOfDay(
        minutesOfDay: Int,
        now: LocalDateTime = LocalDateTime.now()
    ): QuietModeController.Result {
        val today = now.toLocalDate().atTime(minutesOfDay / 60, minutesOfDay % 60)
        return hushUntil(
            end = if (today.isAfter(now)) today else today.plusDays(1),
            fromQuietHours = false
        )
    }

    /** Hushes until [end]; used by quiet-hours starts. Same alarm rule as [hush]. */
    fun hushUntil(
        end: LocalDateTime,
        fromQuietHours: Boolean = false
    ): QuietModeController.Result =
        hushTimed(
            endMillis = end.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(),
            fromQuietHours = fromQuietHours
        )

    /**
     * Hushes for the quiet-hours window [now] falls in, until that window
     * ends, and remembers the window as dealt with once it has actually been
     * handled — so a failed attempt (e.g., missing permission) is NOT marked
     * handled and will retry once the grant arrives, while a handled window
     * is not re-hushed after a reboot if the user manually un-hushed.
     *
     * [onlyIfAudible] leaves an already hushed phone untouched, for the case
     * where the user is editing the schedule rather than a start coming due.
     */
    fun hushForQuietWindow(
        now: LocalDateTime = LocalDateTime.now(),
        onlyIfAudible: Boolean = false
    ) {
        val window = QuietHours.activeWindow(now, QuietHours.fromSettings(settings)) ?: return
        val windowKey = window.start.toEpochSecond(ZoneOffset.UTC)
        if (onlyIfAudible && controller.isQuiet) {
            settings.lastQuietWindowStart = windowKey
            return
        }
        val result = hushUntil(window.end, fromQuietHours = true)
        if (result is QuietModeController.Result.Success) {
            settings.lastQuietWindowStart = windowKey
        }
    }

    /**
     * Re-syncs the quiet-hours alarm and reconciles any active quiet-hours
     * hush with the updated schedule:
     *  - If quiet hours were disabled or [now] is no longer inside a window
     *    while a quiet-hours timer is running, cancels that quiet-hours timer
     *    and restores sound (never touching a manual user timer).
     *  - If [now] IS inside a window and a quiet-hours timer is already
     *    running, updates the timer/countdown to the new window end.
     *  - If [now] IS inside a window and the phone is audible, hushes now.
     */
    fun onQuietHoursScheduleChanged(now: LocalDateTime = LocalDateTime.now()) {
        HushAlarms.syncQuietHoursAlarm(context, now)
        val window = QuietHours.activeWindow(now, QuietHours.fromSettings(settings))
        if (window == null) {
            if (settings.quietHoursTimerActive) {
                if (controller.isQuiet) {
                    unhush()
                } else {
                    disarmTimer()
                    refreshSurfaces()
                }
            }
            return
        }
        if (settings.quietHoursTimerActive && controller.isQuiet) {
            val newEndMillis = window.end.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
            armTimer(newEndMillis, fromQuietHours = true)
            settings.lastQuietWindowStart = window.start.toEpochSecond(ZoneOffset.UTC)
            refreshSurfaces()
        } else {
            hushForQuietWindow(now = now, onlyIfAudible = true)
        }
    }

    /**
     * True when [now] is inside a quiet-hours window whose start shhh never
     * acted on: the phone was off (or the clock elsewhere) when it came due.
     */
    fun isQuietWindowStartMissed(now: LocalDateTime = LocalDateTime.now()): Boolean {
        val window = QuietHours.activeWindow(now, QuietHours.fromSettings(settings))
            ?: return false
        return settings.lastQuietWindowStart != window.start.toEpochSecond(ZoneOffset.UTC)
    }

    private fun hushTimed(
        endMillis: Long,
        fromQuietHours: Boolean
    ): QuietModeController.Result {
        // Checked before any volume write, so a refusal really changed nothing.
        if (!HushAlarms.canScheduleExact(context)) {
            return QuietModeController.Result.NeedsExactAlarmAccess
        }
        val result = controller.goQuiet()
        if (result is QuietModeController.Result.Success) {
            armTimer(endMillis, fromQuietHours = fromQuietHours)
            refreshSurfaces()
        }
        return result
    }

    fun unhush(): QuietModeController.Result {
        val result = controller.restoreSound()
        if (result is QuietModeController.Result.Success) {
            disarmTimer()
            refreshSurfaces()
        }
        return result
    }

    /**
     * Timer fired: restore — unless the user already un-hushed some other way.
     *
     * The stored timer and its notification are cleared only once the restore
     * has actually succeeded. If it was refused (Do Not Disturb access revoked
     * while the timer ran) the countdown notification stays up, so its
     * "Restore now" action remains available instead of the phone sitting
     * hushed with nothing left to retry.
     */
    fun onTimerFired(): QuietModeController.Result {
        if (!controller.isQuiet) {
            controller.clearSession()
            clearTimer()
            return QuietModeController.Result.Success(quiet = false)
        }
        val result = controller.restoreSound()
        if (result is QuietModeController.Result.Success) {
            clearTimer()
            refreshSurfaces()
        }
        return result
    }

    private fun clearTimer() {
        settings.timerEndMillis = 0L
        settings.quietHoursTimerActive = false
        clearNotifications()
    }

    /**
     * Shhh is off: nothing it posted is true any more, so all of it comes
     * down — the countdown, and a headphones offer the user never tapped.
     */
    private fun clearNotifications() {
        CountdownNotifier.cancel(context)
        HeadsetReceiver.cancelRestoreOffer(context)
    }

    /**
     * Retires everything a hush left standing once the phone turns out to be
     * audible again: active session markers, a running timer (its alarm and
     * stored end), the countdown notification, and the headphones offer.
     *
     * Call it ONLY where a surface observes the phone (activity resume, the
     * ringer / interruption-filter broadcasts, the shade opening), never on
     * the refresh that follows shhh's own transition.
     */
    fun retireStaleHush() {
        if (!controller.isQuiet) {
            controller.clearSession()
            disarmTimer()
        }
    }

    /** True when the headphones option is on and the phone is currently hushed. */
    val isHeadphoneRestoreWanted: Boolean
        get() = settings.headphonesAutoRestore && controller.isQuiet

    /** Headphones connected while hushed: bring media back, keep ringer hushed. */
    fun onHeadphonesConnected(): Boolean {
        if (!isHeadphoneRestoreWanted) return false
        return restoreMediaOnly()
    }

    /**
     * Restores media volume only (ringer untouched). Returns true on success,
     * which also retires the headphones offer: media is back, however that
     * came about (the offer's own tap, an automation intent, a reconnect).
     */
    fun restoreMediaOnly(): Boolean {
        val restored = controller.restoreMediaVolumeOnly()
        if (restored) HeadsetReceiver.cancelRestoreOffer(context)
        return restored
    }

    /**
     * Stores the timer and shows its countdown only once the alarm that ends
     * it is really scheduled. The grant can vanish between [hushTimed]'s check
     * and this call; the hush then stands untimed (it already happened) and
     * nothing claims a restore that no alarm will perform.
     */
    private fun armTimer(endMillis: Long, fromQuietHours: Boolean) {
        if (!HushAlarms.scheduleTimerRestore(context, endMillis)) return
        settings.timerEndMillis = endMillis
        settings.quietHoursTimerActive = fromQuietHours
        CountdownNotifier.showIfEnabled(context, endMillis)
    }

    private fun disarmTimer() {
        if (settings.timerEndMillis != 0L) {
            settings.timerEndMillis = 0L
            HushAlarms.cancelTimerRestore(context)
        }
        settings.quietHoursTimerActive = false
        clearNotifications()
    }

    /**
     * Re-publishes the real state to every surface after a transition.
     *
     * The tile is pushed through a direct in-process call:
     * [TileService.requestListeningState] is a documented no-op for a passive
     * tile (no META_DATA_ACTIVE_TILE), and the tile's own broadcast receiver
     * is deaf to a hush while any Do Not Disturb mode runs.
     */
    fun refreshSurfaces() {
        ShhhWidget.requestRefresh(context)
        ShhhTileService.requestTileRefresh()
    }

    companion object {
        /** Longest timed hush accepted: a day. Longer requests are cut to it. */
        const val MAX_TIMED_HUSH_MINUTES = 24L * 60L
    }
}
