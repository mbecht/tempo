package com.example.tempo.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color

/**
 * Section 4.1's WINDOW status box bar: filled portion anchored on the left,
 * shrinking toward the left as time passes (width = remaining / total).
 * [LinearProgressIndicator] already renders exactly this shape, so no
 * custom Canvas is needed.
 */
@Composable
fun WindowBar(
    remainingText: String,
    remainingFraction: Float,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(text = "Workout window", style = MaterialTheme.typography.labelMedium)
            Text(text = remainingText, style = MaterialTheme.typography.labelMedium)
        }
        LinearProgressIndicator(
            progress = { remainingFraction },
            modifier = Modifier.fillMaxWidth(),
            color = accentColor,
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
        )
    }
}
