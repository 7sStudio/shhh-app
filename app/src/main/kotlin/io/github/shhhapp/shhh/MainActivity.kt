package io.github.shhhapp.shhh

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.media.AudioManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleResumeEffect
import io.github.shhhapp.shhh.core.HushManager
import io.github.shhhapp.shhh.core.QuietModeController
import io.github.shhhapp.shhh.core.ShhhSettings
import io.github.shhhapp.shhh.schedule.HushAlarms
import io.github.shhhapp.shhh.ui.ExactAlarmDialog
import io.github.shhhapp.shhh.ui.HomeScreen
import io.github.shhhapp.shhh.ui.SettingsScreen
import io.github.shhhapp.shhh.ui.UpdateDialog
import io.github.shhhapp.shhh.ui.expressiveScreenTransition
import io.github.shhhapp.shhh.ui.theme.ShhhTheme
import io.github.shhhapp.shhh.update.CheckResult
import io.github.shhhapp.shhh.update.ReleaseInfo
import io.github.shhhapp.shhh.update.UpdateChecker
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {

    /**
     * Whether the exact-alarm explanation is up. Set by a launch carrying
     * [EXTRA_EXPLAIN_EXACT_ALARMS] (a timed hush from a shortcut or an
     * automation intent that had no alarm to end it), both on a fresh launch
     * and on one delivered to the running activity; kept across recreation so
     * a rotation neither drops the dialog nor brings back a dismissed one.
     */
    private val explainExactAlarms = mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        explainExactAlarms.value = savedInstanceState?.getBoolean(EXTRA_EXPLAIN_EXACT_ALARMS)
            ?: intent.asksToExplainExactAlarms()
        setContent {
            ShhhTheme {
                ShhhApp(
                    explainExactAlarms = explainExactAlarms,
                    audioDispatcher = Dispatchers.Default
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.asksToExplainExactAlarms()) {
            explainExactAlarms.value = true
        }
    }

    /**
     * A task reopened from Recents is relaunched with the intent that first
     * started it, extra included. That is the system replaying history, not
     * a timed hush being refused again, so it must not bring the dialog back.
     */
    private fun Intent.asksToExplainExactAlarms(): Boolean =
        getBooleanExtra(EXTRA_EXPLAIN_EXACT_ALARMS, false) &&
            flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY == 0

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean(EXTRA_EXPLAIN_EXACT_ALARMS, explainExactAlarms.value)
    }

    companion object {
        /** Boolean extra: open on the exact-alarm ("Alarms & reminders") explanation. */
        const val EXTRA_EXPLAIN_EXACT_ALARMS = "io.github.shhhapp.shhh.extra.EXPLAIN_EXACT_ALARMS"
    }
}

private enum class Screen { HOME, SETTINGS }

@Composable
fun ShhhApp(
    updateChecker: UpdateChecker = remember { UpdateChecker() },
    explainExactAlarms: MutableState<Boolean> = remember { mutableStateOf(false) },
    audioDispatcher: CoroutineDispatcher = Dispatchers.Unconfined
) {
    val context = LocalContext.current
    val manager = remember { HushManager(context) }
    val settings = remember { ShhhSettings(context) }
    val audioScope = rememberCoroutineScope()

    var screen by rememberSaveable { mutableStateOf(Screen.HOME) }
    var quiet by remember { mutableStateOf(manager.isQuiet) }
    var ringAudible by remember { mutableStateOf(manager.isRingAudible) }
    var mediaAudible by remember { mutableStateOf(manager.isMediaAudible) }
    var hasDndAccess by remember { mutableStateOf(manager.hasDndAccess) }
    var canChangeSound by remember { mutableStateOf(manager.canChangeSound) }
    var timerEnd by remember { mutableLongStateOf(manager.activeTimerEnd) }
    var canScheduleExact by remember { mutableStateOf(HushAlarms.canScheduleExact(context)) }
    // Bumped whenever persisted settings change so summaries recompose.
    var settingsRevision by remember { mutableIntStateOf(0) }

    // Re-reads the phone into the screen. Render only: this also runs right
    // after shhh's own transitions, where a ring write that has not settled
    // yet must not be taken for an un-hush (see observe()).
    fun refresh() {
        quiet = manager.isQuiet
        ringAudible = manager.isRingAudible
        mediaAudible = manager.isMediaAudible
        hasDndAccess = manager.hasDndAccess
        canChangeSound = manager.canChangeSound
        timerEnd = manager.activeTimerEnd
        canScheduleExact = HushAlarms.canScheduleExact(context)
        settingsRevision++
    }

    // The app looking at the phone on its own account (resume, a ringer or
    // Do Not Disturb change made elsewhere): an un-hush shhh never saw shows
    // up here, so retire what that hush left standing before rendering.
    fun observe() {
        manager.retireStaleHush()
        refresh()
    }

    // Runs audio transitions off the main thread in production so bounded
    // settle waits never stall Compose spring animations.
    fun runAudioAction(
        onResult: (QuietModeController.Result) -> Unit = {},
        block: () -> QuietModeController.Result
    ) {
        audioScope.launch {
            val result = withContext(audioDispatcher) { block() }
            onResult(result)
            refresh()
        }
    }

    // Refresh when returning from Settings (permission grant) or recents.
    LifecycleResumeEffect(Unit) {
        observe()
        onPauseOrDispose { }
    }

    // Opt-in update check: at most once an hour, prompting once per new version.
    var foundUpdate by remember { mutableStateOf<ReleaseInfo?>(null) }
    LaunchedEffect(Unit) {
        val now = System.currentTimeMillis()
        if (settings.autoUpdateCheckEnabled &&
            UpdateChecker.isCheckDue(settings.lastUpdateCheckMillis, now)
        ) {
            // Stamped at attempt time so a failing network isn't hammered.
            settings.lastUpdateCheckMillis = now
            val result = updateChecker.check(BuildConfig.VERSION_NAME)
            if (result is CheckResult.UpdateAvailable &&
                result.release.versionName != settings.lastPromptedUpdateVersion
            ) {
                settings.lastPromptedUpdateVersion = result.release.versionName
                foundUpdate = result.release
            }
        }
    }
    foundUpdate?.let { release ->
        UpdateDialog(
            release = release,
            checker = updateChecker,
            onDismiss = { foundUpdate = null }
        )
    }

    // Stay in sync with ringer and Do Not Disturb changes made anywhere else.
    DisposableEffect(Unit) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context?, i: Intent?) = observe()
        }
        context.registerReceiver(
            receiver,
            IntentFilter().apply {
                addAction(AudioManager.RINGER_MODE_CHANGED_ACTION)
                addAction(android.app.NotificationManager.ACTION_INTERRUPTION_FILTER_CHANGED)
            },
            Context.RECEIVER_NOT_EXPORTED
        )
        onDispose { context.unregisterReceiver(receiver) }
    }

    val permissionsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { }

    fun ensurePermissions(vararg permissions: String) {
        val missing = permissions.filter {
            context.checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED
        }
        if (missing.isNotEmpty()) {
            permissionsLauncher.launch(missing.toTypedArray())
        }
    }

    fun requestExactAlarmAccess() {
        context.startActivity(
            Intent(android.provider.Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)
                .setData(android.net.Uri.fromParts("package", context.packageName, null))
        )
    }

    if (explainExactAlarms.value) {
        ExactAlarmDialog(
            onGrant = {
                explainExactAlarms.value = false
                requestExactAlarmAccess()
            },
            onDismiss = { explainExactAlarms.value = false }
        )
    }

    BackHandler(enabled = screen != Screen.HOME) { screen = Screen.HOME }

    val screenTransition = expressiveScreenTransition()
    AnimatedContent(
        targetState = screen,
        transitionSpec = { screenTransition },
        label = "screen"
    ) { current ->
        when (current) {
            Screen.HOME -> HomeScreen(
                quiet = quiet,
                ringAudible = ringAudible,
                mediaAudible = mediaAudible,
                hasDndAccess = hasDndAccess,
                canChangeSound = canChangeSound,
                canScheduleExact = canScheduleExact,
                timerEndMillis = timerEnd,
                settings = settings,
                settingsRevision = settingsRevision,
                onToggle = {
                    runAudioAction { manager.toggle() }
                },
                onHushFor = { minutes ->
                    ensurePermissions(Manifest.permission.POST_NOTIFICATIONS)
                    runAudioAction(
                        onResult = { result ->
                            if (result == QuietModeController.Result.NeedsExactAlarmAccess) {
                                explainExactAlarms.value = true
                            }
                        }
                    ) { manager.hush(durationMinutes = minutes) }
                },
                onHushUntil = { minutesOfDay ->
                    ensurePermissions(Manifest.permission.POST_NOTIFICATIONS)
                    runAudioAction(
                        onResult = { result ->
                            if (result == QuietModeController.Result.NeedsExactAlarmAccess) {
                                explainExactAlarms.value = true
                            }
                        }
                    ) { manager.hushUntilTimeOfDay(minutesOfDay) }
                },
                onExtendTimer = {
                    ensurePermissions(Manifest.permission.POST_NOTIFICATIONS)
                    runAudioAction(
                        onResult = { result ->
                            if (result == QuietModeController.Result.NeedsExactAlarmAccess) {
                                explainExactAlarms.value = true
                            }
                        }
                    ) { manager.extendTimer(15L) }
                },
                onEndTimer = {
                    runAudioAction { manager.unhush() }
                },
                onQuietHoursToggled = { enabled ->
                    settings.quietHoursEnabled = enabled
                    audioScope.launch {
                        withContext(audioDispatcher) { manager.onQuietHoursScheduleChanged() }
                        refresh()
                    }
                },
                onRequestExactAlarmAccess = { requestExactAlarmAccess() },
                onOpenSettings = { screen = Screen.SETTINGS }
            )

            Screen.SETTINGS -> SettingsScreen(
                settings = settings,
                canScheduleExact = canScheduleExact,
                onBack = { screen = Screen.HOME },
                onQuietHoursChanged = {
                    audioScope.launch {
                        withContext(audioDispatcher) { manager.onQuietHoursScheduleChanged() }
                        refresh()
                    }
                },
                onSettingChanged = { settingsRevision++ },
                onRequestNotificationPermission = {
                    ensurePermissions(Manifest.permission.POST_NOTIFICATIONS)
                },
                onRequestBluetoothPermission = {
                    ensurePermissions(Manifest.permission.BLUETOOTH_CONNECT)
                },
                onRequestHeadphonesPermissions = {
                    ensurePermissions(
                        Manifest.permission.BLUETOOTH_CONNECT,
                        Manifest.permission.POST_NOTIFICATIONS
                    )
                },
                onRequestExactAlarmAccess = { requestExactAlarmAccess() },
                updateChecker = updateChecker
            )
        }
    }
}
