package com.example.tempo.ui.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.example.tempo.domain.SectionIconKey
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private const val DIAL_SIZE_DP = 64
private const val ICON_SIZE_DP = 28
private const val STROKE_WIDTH_DP = 5
private const val TICK_LENGTH_DP = 7
private const val START_ANGLE_DEGREES = -90f
private const val FULL_SWEEP_DEGREES = 360f

/**
 * Section 4.1's radial dial: a track ring, a progress arc that fills
 * clockwise from 12 o'clock in thirds, a center section icon, and (while in
 * WINDOW, unless at Level 4 full) a tick mark at the point the arc will
 * reach after the next completion.
 *
 * Purely presentational — [fraction] is the value to draw right now;
 * [rememberDialAnimationState] is what animates it (including the
 * fill-then-reset choreography on a level-up).
 */
@Composable
fun RadialDial(
    iconKey: SectionIconKey,
    fraction: Float,
    nextTickFraction: Float?,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.size(DIAL_SIZE_DP.dp), contentAlignment = Alignment.Center) {
        DialArc(fraction = fraction, tickFraction = nextTickFraction, accentColor = accentColor)
        Icon(
            imageVector = iconKey.icon(),
            contentDescription = null,
            tint = accentColor,
            modifier = Modifier.size(ICON_SIZE_DP.dp),
        )
    }
}

@Composable
private fun DialArc(
    fraction: Float,
    tickFraction: Float?,
    accentColor: Color,
) {
    val trackColor = MaterialTheme.colorScheme.outlineVariant
    Canvas(modifier = Modifier.size(DIAL_SIZE_DP.dp)) {
        val strokeWidthPx = STROKE_WIDTH_DP.dp.toPx()
        val stroke = Stroke(width = strokeWidthPx)
        val inset = strokeWidthPx / 2
        val arcSize = Size(size.width - strokeWidthPx, size.height - strokeWidthPx)
        val topLeft = Offset(inset, inset)

        drawArc(
            color = trackColor,
            startAngle = 0f,
            sweepAngle = FULL_SWEEP_DEGREES,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = stroke,
        )
        if (fraction > 0f) {
            drawArc(
                color = accentColor,
                startAngle = START_ANGLE_DEGREES,
                sweepAngle = FULL_SWEEP_DEGREES * fraction,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = stroke,
            )
        }
        if (tickFraction != null) {
            val angleRadians = (START_ANGLE_DEGREES + FULL_SWEEP_DEGREES * tickFraction) * PI / 180.0
            val radius = size.minDimension / 2f
            val tickLengthPx = TICK_LENGTH_DP.dp.toPx()
            val center = Offset(size.width / 2f, size.height / 2f)
            val outer =
                Offset(
                    x = center.x + (radius * cos(angleRadians)).toFloat(),
                    y = center.y + (radius * sin(angleRadians)).toFloat(),
                )
            val inner =
                Offset(
                    x = center.x + ((radius - tickLengthPx) * cos(angleRadians)).toFloat(),
                    y = center.y + ((radius - tickLengthPx) * sin(angleRadians)).toFloat(),
                )
            drawLine(color = trackColor, start = inner, end = outer, strokeWidth = strokeWidthPx / 2)
        }
    }
}
