package com.example.tempo.ui.home

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.tempo.domain.Phase
import com.example.tempo.domain.SectionType

private const val CARD_CORNER_RADIUS_DP = 16
private const val ACCENT_BORDER_WIDTH_DP = 3

@Composable
fun SectionCard(
    state: SectionUiState,
    accentColor: Color,
    onComplete: (SectionType) -> Unit,
    modifier: Modifier = Modifier,
) {
    val dialAnimation = rememberDialAnimationState(state.level, state.dialFraction)
    val accessibilityDescription =
        buildString {
            append(state.type.displayName())
            append(", Level ${dialAnimation.displayedLevel} of 4")
            append(", streak ${state.streak}")
            append(
                when (state.phase) {
                    Phase.WINDOW -> ", workout window, ${state.statusText}"
                    Phase.REST -> ", resting, ${state.statusText}"
                },
            )
        }

    Card(
        modifier =
            modifier
                .fillMaxWidth()
                .border(
                    width = ACCENT_BORDER_WIDTH_DP.dp,
                    color = accentColor,
                    shape = RoundedCornerShape(CARD_CORNER_RADIUS_DP.dp),
                )
                .semantics(mergeDescendants = true) { contentDescription = accessibilityDescription },
        shape = RoundedCornerShape(CARD_CORNER_RADIUS_DP.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = state.type.displayName(), style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "Level ${dialAnimation.displayedLevel}/4",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Text(
                        text = "Streak: ${state.streak}",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                RadialDial(
                    section = state.type,
                    fraction = dialAnimation.animatedFraction,
                    nextTickFraction = state.nextTickFraction,
                    accentColor = accentColor,
                )
            }
            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                when (state.phase) {
                    Phase.WINDOW -> {
                        WindowBar(
                            remainingText = state.statusText,
                            remainingFraction = state.windowRemainingFraction,
                            accentColor = accentColor,
                        )
                        OutlinedButton(
                            onClick = { onComplete(state.type) },
                            modifier = Modifier.align(Alignment.End),
                        ) {
                            Text("Complete")
                        }
                    }
                    Phase.REST -> RestBox(nextWindowText = state.statusText)
                }
            }
        }
    }
}
