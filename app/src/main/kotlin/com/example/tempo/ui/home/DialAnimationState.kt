package com.example.tempo.ui.home

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.example.tempo.ui.accessibility.rememberReducedMotionEnabled

private const val ANIMATION_DURATION_MS = 400

data class DialAnimationState(
    val animatedFraction: Float,
    val displayedLevel: Int,
)

/**
 * Drives the dial arc animation (section 4.1): animates toward [targetFraction]
 * over ~400ms in both directions, except on a level-up, where it fills to
 * full first (while still showing the old level), then snaps to the new
 * (emptier) fraction at the same moment [displayedLevel] switches. Section 7:
 * when [reducedMotion] (the system's "Remove animations" setting) is on,
 * every change snaps instead of animating.
 */
@Composable
fun rememberDialAnimationState(
    targetLevel: Int,
    targetFraction: Float,
    reducedMotion: Boolean = rememberReducedMotionEnabled(),
): DialAnimationState {
    val animatedFraction = remember { Animatable(targetFraction) }
    var previousLevel by remember { mutableIntStateOf(targetLevel) }
    var displayedLevel by remember { mutableIntStateOf(targetLevel) }

    LaunchedEffect(targetLevel, targetFraction, reducedMotion) {
        if (reducedMotion) {
            displayedLevel = targetLevel
            animatedFraction.snapTo(targetFraction)
        } else if (targetLevel > previousLevel) {
            animatedFraction.animateTo(1f, animationSpec = tween(ANIMATION_DURATION_MS))
            displayedLevel = targetLevel
            animatedFraction.snapTo(targetFraction)
        } else {
            displayedLevel = targetLevel
            animatedFraction.animateTo(targetFraction, animationSpec = tween(ANIMATION_DURATION_MS))
        }
        previousLevel = targetLevel
    }

    return DialAnimationState(animatedFraction.value, displayedLevel)
}
