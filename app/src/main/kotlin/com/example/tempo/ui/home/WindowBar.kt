package com.example.tempo.ui.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.unit.dp

private const val BAR_HEIGHT_DP = 16

/**
 * Phase 7.1's taller "vial" window bar: full width at all times, the
 * remaining time as a rounded [fillColor] rect anchored left, the spent time
 * showing through as an off-black [trackColor] track. A custom [Canvas]
 * rather than [androidx.compose.material3.LinearProgressIndicator] so both
 * ends are always fully rounded with no gap between fill and track.
 */
@Composable
fun WindowBar(
    remainingText: String,
    remainingFraction: Float,
    fillColor: Color,
    trackColor: Color,
    onBoxColor: Color,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(text = "Workout window", style = MaterialTheme.typography.labelMedium, color = onBoxColor)
            Text(text = remainingText, style = MaterialTheme.typography.labelMedium, color = onBoxColor)
        }
        Canvas(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(BAR_HEIGHT_DP.dp),
        ) {
            val corner = CornerRadius(size.height / 2f)
            val shape = Path().apply { addRoundRect(RoundRect(Rect(Offset.Zero, size), corner)) }
            clipPath(shape) {
                drawRect(color = trackColor)
                if (remainingFraction > 0f) {
                    drawRect(color = fillColor, size = size.copy(width = size.width * remainingFraction))
                }
            }
        }
    }
}
