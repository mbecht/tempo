package com.example.tempo.ui.home

import java.time.Duration

/**
 * Formats a duration as the magnitude shown in section 4.1: "2d 4h", "18h",
 * or "45m" once under an hour. Callers add their own suffix ("... left",
 * "Next window in ...").
 */
fun formatDurationMagnitude(remaining: Duration): String {
    val clamped = if (remaining.isNegative) Duration.ZERO else remaining
    val days = clamped.toDays()
    if (days >= 1) {
        val hours = clamped.minusDays(days).toHours()
        return "${days}d ${hours}h"
    }
    val hours = clamped.toHours()
    if (hours >= 1) {
        return "${hours}h"
    }
    val minutes = clamped.toMinutes()
    return "${minutes}m"
}

fun formatWindowRemaining(remaining: Duration): String = "${formatDurationMagnitude(remaining)} left"

fun formatNextWindowIn(remaining: Duration): String = "Next window in ${formatDurationMagnitude(remaining)}"
