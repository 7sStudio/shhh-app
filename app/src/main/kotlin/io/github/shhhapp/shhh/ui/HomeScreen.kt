package io.github.shhhapp.shhh.ui

import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.ripple
import androidx.compose.material3.toPath
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.center
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.Morph
import io.github.shhhapp.shhh.R
import io.github.shhhapp.shhh.core.ShhhSettings
import io.github.shhhapp.shhh.core.TimeFormat
import io.github.shhhapp.shhh.ui.theme.expressiveCanvasColor
import io.github.shhhapp.shhh.ui.theme.expressiveCardColor

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun HomeScreen(
    quiet: Boolean,
    hasDndAccess: Boolean,
    canChangeSound: Boolean,
    canScheduleExact: Boolean,
    timerEndMillis: Long,
    settings: ShhhSettings,
    settingsRevision: Int,
    onToggle: () -> Unit,
    onHushFor: (Long) -> Unit,
    onHushUntil: (Int) -> Unit,
    onEndTimer: () -> Unit,
    onQuietHoursToggled: (Boolean) -> Unit,
    onRequestExactAlarmAccess: () -> Unit,
    onOpenSettings: () -> Unit,
    ringAudible: Boolean = !quiet,
    mediaAudible: Boolean = !quiet,
    onExtendTimer: () -> Unit = { onHushFor(15L) }
) {
    var showExactAlarmDialog by rememberSaveable { mutableStateOf(false) }
    var showUntilPicker by rememberSaveable { mutableStateOf(false) }

    val canvasColor = expressiveCanvasColor()

    Scaffold(
        containerColor = canvasColor,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = canvasColor,
                    scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer
                ),
                title = {
                    Column {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = stringResource(R.string.app_tagline),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                actions = {
                    FilledTonalIconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.padding(end = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Settings,
                            contentDescription = stringResource(R.string.settings_title)
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(20.dp))

            QuietToggle(quiet = quiet, enabled = canChangeSound, onToggle = onToggle)

            Spacer(Modifier.height(20.dp))

            val statusRes = when {
                quiet -> R.string.status_quiet_on
                !ringAudible && mediaAudible -> R.string.status_vibrate_media_loud
                else -> R.string.status_quiet_off
            }
            val statusTransition = expressiveFadeTransition()
            AnimatedContent(
                targetState = statusRes,
                transitionSpec = { statusTransition },
                label = "status"
            ) { res ->
                Text(
                    text = stringResource(res),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (res == R.string.status_vibrate_media_loud) {
                        MaterialTheme.colorScheme.tertiary
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    textAlign = TextAlign.Center
                )
            }

            Spacer(Modifier.height(12.dp))

            StreamStatusRow(
                quiet = quiet,
                ringAudible = ringAudible,
                mediaAudible = mediaAudible
            )

            Spacer(Modifier.height(24.dp))

            if (!hasDndAccess) {
                PermissionCard()
                Spacer(Modifier.height(16.dp))
            }

            AnimatedVisibility(
                visible = timerEndMillis > 0,
                enter = expressiveExpandEnter(),
                exit = expressiveShrinkExit()
            ) {
                Column {
                    CountdownCard(
                        endMillis = timerEndMillis,
                        onExtendTimer = {
                            if (canScheduleExact) onExtendTimer() else showExactAlarmDialog = true
                        },
                        onEndTimer = onEndTimer
                    )
                    Spacer(Modifier.height(16.dp))
                }
            }

            TimerChips(
                enabled = canChangeSound,
                onHushFor = { minutes ->
                    if (canScheduleExact) onHushFor(minutes) else showExactAlarmDialog = true
                },
                onPickUntil = {
                    if (canScheduleExact) showUntilPicker = true else showExactAlarmDialog = true
                }
            )

            Spacer(Modifier.height(16.dp))

            // Recompose the summary when persisted settings change outside Compose.
            androidx.compose.runtime.key(settingsRevision) {
                val stalled = settings.quietHoursEnabled && !canScheduleExact
                QuietHoursCard(
                    settings = settings,
                    stalled = stalled,
                    onToggled = { enabled ->
                        if (enabled && !canScheduleExact) {
                            showExactAlarmDialog = true
                        } else {
                            onQuietHoursToggled(enabled)
                        }
                    },
                    onOpen = {
                        if (stalled) showExactAlarmDialog = true else onOpenSettings()
                    }
                )
            }

            Spacer(Modifier.height(32.dp))
        }
    }

    if (showExactAlarmDialog) {
        ExactAlarmDialog(
            onGrant = {
                showExactAlarmDialog = false
                onRequestExactAlarmAccess()
            },
            onDismiss = { showExactAlarmDialog = false }
        )
    }

    if (showUntilPicker) {
        // Opens an hour ahead: the common case is "until this is over".
        val oneHourAhead = remember {
            java.time.LocalTime.now().plusHours(1).let { it.hour * 60 + it.minute }
        }
        TimePickerDialog(
            initialMinutes = oneHourAhead,
            onDismiss = { showUntilPicker = false },
            onConfirm = { minutesOfDay ->
                showUntilPicker = false
                onHushUntil(minutesOfDay)
            }
        )
    }
}

@Composable
internal fun ExactAlarmDialog(onGrant: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                painter = painterResource(R.drawable.ic_alarm),
                contentDescription = null
            )
        },
        title = { Text(stringResource(R.string.exact_alarm_title)) },
        text = { Text(stringResource(R.string.exact_alarm_body)) },
        confirmButton = {
            Button(onClick = onGrant) {
                Text(stringResource(R.string.exact_alarm_grant))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(android.R.string.cancel))
            }
        }
    )
}

/**
 * Material 3 Expressive switch with a crisp check/close glyph inside the thumb.
 */
@Composable
internal fun ExpressiveSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = modifier,
        enabled = enabled,
        thumbContent = {
            Icon(
                imageVector = if (checked) Icons.Filled.Check else Icons.Filled.Close,
                contentDescription = null,
                modifier = Modifier.size(SwitchDefaults.IconSize)
            )
        }
    )
}

/**
 * Shape wrapper that morphs smoothly between two Material Expressive
 * [androidx.graphics.shapes.RoundedPolygon]s.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
private class MorphPolygonShape(
    private val morph: Morph,
    private val progress: Float
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val path = morph.toPath(progress = progress, path = Path())
        val scaleMatrix = Matrix().apply { scale(x = size.width, y = size.height) }
        path.transform(scaleMatrix)
        path.translate(size.center - path.getBounds().center)
        return Outline.Generic(path)
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun QuietToggle(quiet: Boolean, enabled: Boolean, onToggle: () -> Unit) {
    val haptics = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    val motion = MaterialTheme.motionScheme
    val morph = remember { Morph(MaterialShapes.Circle, MaterialShapes.Cookie4Sided) }

    // Organic Material 3 Expressive shape morph: Circle when sound is on,
    // Cookie4Sided when hushed, driven by expressive spring physics.
    val morphProgress by animateFloatAsState(
        targetValue = if (quiet) 1f else 0f,
        animationSpec = motion.slowSpatialSpec(),
        label = "morphProgress"
    )
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.92f else 1f,
        animationSpec = motion.fastSpatialSpec(),
        label = "scale"
    )
    val container by animateColorAsState(
        targetValue = when {
            !enabled -> MaterialTheme.colorScheme.surfaceContainerHighest
            quiet -> MaterialTheme.colorScheme.primary
            else -> MaterialTheme.colorScheme.secondaryContainer
        },
        animationSpec = motion.defaultEffectsSpec(),
        label = "container"
    )
    val content by animateColorAsState(
        targetValue = when {
            !enabled -> MaterialTheme.colorScheme.onSurfaceVariant
            quiet -> MaterialTheme.colorScheme.onPrimary
            else -> MaterialTheme.colorScheme.onSecondaryContainer
        },
        animationSpec = motion.defaultEffectsSpec(),
        label = "content"
    )

    val shape = remember(morph, morphProgress) { MorphPolygonShape(morph, morphProgress) }

    Box(
        modifier = Modifier
            .size(224.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(container)
            // A switch, not a button: a screen reader announces it with its
            // on/off state instead of leaving the state to the glyph alone.
            .toggleable(
                value = quiet,
                interactionSource = interactionSource,
                indication = ripple(),
                enabled = enabled,
                role = Role.Switch
            ) {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                onToggle()
            },
        contentAlignment = Alignment.Center
    ) {
        // Springy scale+fade swap between the speaker and the vibrating phone.
        AnimatedContent(
            targetState = quiet,
            transitionSpec = {
                (scaleIn(
                    initialScale = 0.6f,
                    animationSpec = motion.defaultSpatialSpec()
                ) + fadeIn(motion.fastEffectsSpec())) togetherWith
                    (scaleOut(
                        targetScale = 0.7f,
                        animationSpec = motion.fastSpatialSpec()
                    ) + fadeOut(motion.fastEffectsSpec()))
            },
            label = "glyph"
        ) { isQuiet ->
            Icon(
                painter = painterResource(
                    if (isQuiet) R.drawable.ic_vibration else R.drawable.ic_volume_up
                ),
                contentDescription = stringResource(R.string.tile_content_description),
                modifier = Modifier.size(96.dp),
                tint = content
            )
        }
    }
}

@Composable
private fun StreamStatusRow(
    quiet: Boolean,
    ringAudible: Boolean,
    mediaAudible: Boolean
) {
    val vibrateOnlyLoudMedia = !quiet && !ringAudible && mediaAudible
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        StatusPill(
            iconRes = if (ringAudible && !quiet) R.drawable.ic_volume_up else R.drawable.ic_vibration,
            label = stringResource(R.string.stream_ring),
            containerColor = if (ringAudible && !quiet) {
                MaterialTheme.colorScheme.secondaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceContainerHighest
            },
            contentColor = if (ringAudible && !quiet) {
                MaterialTheme.colorScheme.onSecondaryContainer
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            }
        )
        StatusPill(
            iconRes = if (mediaAudible && !quiet) R.drawable.ic_volume_up else R.drawable.ic_volume_off,
            label = stringResource(R.string.stream_media),
            containerColor = when {
                vibrateOnlyLoudMedia -> MaterialTheme.colorScheme.tertiaryContainer
                mediaAudible && !quiet -> MaterialTheme.colorScheme.secondaryContainer
                else -> MaterialTheme.colorScheme.surfaceContainerHighest
            },
            contentColor = when {
                vibrateOnlyLoudMedia -> MaterialTheme.colorScheme.onTertiaryContainer
                mediaAudible && !quiet -> MaterialTheme.colorScheme.onSecondaryContainer
                else -> MaterialTheme.colorScheme.onSurfaceVariant
            }
        )
        StatusPill(
            iconRes = R.drawable.ic_alarm,
            label = stringResource(R.string.stream_alarms_on),
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun StatusPill(
    iconRes: Int,
    label: String,
    containerColor: Color,
    contentColor: Color
) {
    Surface(
        shape = CircleShape,
        color = containerColor,
        contentColor = contentColor
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun CountdownCard(
    endMillis: Long,
    onExtendTimer: () -> Unit,
    onEndTimer: () -> Unit
) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val endText = remember(endMillis, context, configuration) {
        TimeFormat.epochMillis(context, endMillis)
    }
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        )
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            painter = painterResource(R.drawable.ic_schedule),
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Text(
                    text = stringResource(R.string.timer_running_until, endText),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.weight(1f)
                )
            }
            LinearWavyProgressIndicator(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.6f)
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilledTonalButton(
                    onClick = onExtendTimer,
                    modifier = Modifier.testTag("timer_extend_15"),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                        contentColor = MaterialTheme.colorScheme.onSurface
                    )
                ) {
                    Text(stringResource(R.string.timer_extend_15))
                }
                Button(onClick = onEndTimer) {
                    Text(stringResource(R.string.timer_end_now))
                }
            }
        }
    }
}

private const val DISABLED_CHIP_ALPHA = 0.38f

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun TimerChips(enabled: Boolean, onHushFor: (Long) -> Unit, onPickUntil: () -> Unit) {
    val durations = listOf(
        Triple(R.string.timer_chip_15, 15L, null),
        Triple(R.string.timer_chip_30, 30L, "chip_30"),
        Triple(R.string.timer_chip_60, 60L, null),
        Triple(R.string.timer_chip_120, 120L, null)
    )

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = expressiveCardColor()
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(
                text = stringResource(R.string.timer_section_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = stringResource(R.string.timer_section_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(14.dp))
            ButtonGroup(
                overflowIndicator = {},
                modifier = Modifier
                    .fillMaxWidth()
                    .alpha(if (enabled) 1f else DISABLED_CHIP_ALPHA),
                expandedRatio = ButtonGroupDefaults.ExpandedRatio,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                durations.forEach { (labelRes, minutes, tag) ->
                    customItem(
                        buttonGroupContent = {
                            val interactionSource = remember { MutableInteractionSource() }
                            val baseModifier = Modifier
                                .weight(1f)
                                .animateWidth(interactionSource)
                                .let { if (tag != null) it.testTag(tag) else it }
                            FilledTonalButton(
                                onClick = { onHushFor(minutes) },
                                enabled = enabled,
                                interactionSource = interactionSource,
                                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 10.dp),
                                modifier = baseModifier
                            ) {
                                Text(
                                    text = stringResource(labelRes),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.testTag("text_$minutes")
                                )
                            }
                        },
                        menuContent = {}
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            FilledTonalButton(
                onClick = onPickUntil,
                enabled = enabled,
                modifier = Modifier
                    .fillMaxWidth()
                    .alpha(if (enabled) 1f else DISABLED_CHIP_ALPHA)
                    .testTag("chip_until")
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_schedule),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.timer_chip_until),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun QuietHoursCard(
    settings: ShhhSettings,
    stalled: Boolean,
    onToggled: (Boolean) -> Unit,
    onOpen: () -> Unit
) {
    val enabled = settings.quietHoursEnabled
    val containerColor = when {
        stalled -> MaterialTheme.colorScheme.errorContainer
        enabled -> MaterialTheme.colorScheme.secondaryContainer
        else -> expressiveCardColor()
    }
    val iconContainer = when {
        stalled -> MaterialTheme.colorScheme.error
        enabled -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val iconTint = when {
        stalled -> MaterialTheme.colorScheme.onError
        enabled -> MaterialTheme.colorScheme.onPrimary
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    SegmentedListItem(
        onClick = onOpen,
        shapes = ListItemDefaults.segmentedShapes(index = 0, count = 1),
        colors = ListItemDefaults.segmentedColors(containerColor = containerColor),
        leadingContent = {
            Surface(
                shape = CircleShape,
                color = iconContainer,
                contentColor = iconTint,
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        painter = painterResource(R.drawable.ic_bedtime),
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        },
        supportingContent = {
            Column {
                Text(
                    text = "${formatMinutes(settings.quietStartMinutes)} – " +
                        "${formatMinutes(settings.quietEndMinutes)} · " +
                        daysSummary(
                            LocalContext.current,
                            settings,
                            LocalConfiguration.current.locales[0]
                        ),
                    style = MaterialTheme.typography.bodySmall
                )
                if (stalled) {
                    Text(
                        text = stringResource(R.string.exact_alarm_title),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.testTag("quiet_hours_stalled")
                    )
                }
            }
        },
        trailingContent = {
            ExpressiveSwitch(
                checked = enabled,
                onCheckedChange = onToggled,
                modifier = Modifier.testTag("quiet_hours_switch")
            )
        }
    ) {
        Text(
            text = stringResource(R.string.quiet_hours_title),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun PermissionCard() {
    val context = LocalContext.current
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer
        )
    ) {
        Column(Modifier.padding(20.dp)) {
            Text(
                text = stringResource(R.string.permission_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.permission_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )
            Spacer(Modifier.height(16.dp))
            Button(onClick = {
                context.startActivity(
                    Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)
                )
            }) {
                Text(stringResource(R.string.permission_button))
            }
        }
    }
}

/**
 * Minutes-after-midnight as a clock face. Reading [LocalConfiguration] is what
 * makes every readout re-format when the language or the 24-hour setting
 * changes under the app.
 */
@Composable
internal fun formatMinutes(minutesOfDay: Int): String {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    return remember(minutesOfDay, context, configuration) {
        TimeFormat.minutesOfDay(context, minutesOfDay)
    }
}

internal fun daysSummary(
    context: Context,
    settings: ShhhSettings,
    locale: java.util.Locale
): String {
    val days = settings.quietDays
    if (days.size == 7) return context.getString(R.string.quiet_days_every_day)
    return java.time.DayOfWeek.entries
        .filter { it in days }
        .joinToString(", ") {
            it.getDisplayName(java.time.format.TextStyle.SHORT, locale)
        }
        .ifEmpty { context.getString(R.string.quiet_days_none) }
}
