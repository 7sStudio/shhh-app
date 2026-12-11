package io.github.shhhapp.shhh.ui

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment

/**
 * Fallback non-composable fade pair retained for simple non-spatial transitions.
 */
val RevealEnter: EnterTransition = fadeIn(tween(durationMillis = 150))
val RevealExit: ExitTransition = fadeOut(tween(durationMillis = 150))

/**
 * Expressive effects-only crossfade for [AnimatedContent] transitions.
 * Evaluate inside a `@Composable` scope and return from `transitionSpec`.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun expressiveFadeTransition(): ContentTransform =
    fadeIn(animationSpec = MaterialTheme.motionScheme.fastEffectsSpec()) togetherWith
        fadeOut(animationSpec = MaterialTheme.motionScheme.fastEffectsSpec())

/**
 * Expressive spatial expand/collapse for cards and expandable settings sections
 * (e.g. countdown card, Quiet Hours dial, fixed volume slider).
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun expressiveExpandEnter(): EnterTransition =
    expandVertically(
        animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
        expandFrom = Alignment.Top
    ) + fadeIn(animationSpec = MaterialTheme.motionScheme.fastEffectsSpec())

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun expressiveShrinkExit(): ExitTransition =
    shrinkVertically(
        animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
        shrinkTowards = Alignment.Top
    ) + fadeOut(animationSpec = MaterialTheme.motionScheme.fastEffectsSpec())

/**
 * Expressive container-scale + fade transition between Home and Settings.
 * Evaluate inside a `@Composable` scope and return from `transitionSpec`.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun expressiveScreenTransition(): ContentTransform =
    (fadeIn(animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec()) +
        scaleIn(
            initialScale = 0.96f,
            animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec()
        )) togetherWith
        (fadeOut(animationSpec = MaterialTheme.motionScheme.fastEffectsSpec()) +
            scaleOut(
                targetScale = 0.98f,
                animationSpec = MaterialTheme.motionScheme.fastSpatialSpec()
            ))
