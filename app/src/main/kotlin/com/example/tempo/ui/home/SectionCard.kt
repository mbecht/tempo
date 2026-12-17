package com.example.tempo.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.tempo.domain.SectionType
import com.example.tempo.ui.theme.SectionColorSet

private const val CARD_CORNER_RADIUS_DP = 16

@Composable
fun SectionCard(
    state: SectionUiState,
    colors: SectionColorSet,
    onComplete: (SectionType) -> Unit,
    modifier: Modifier = Modifier,
) {
    val dialAnimation = rememberDialAnimationState(state.level, state.dialFraction)

    Card(
        modifier = modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
        shape = RoundedCornerShape(CARD_CORNER_RADIUS_DP.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 16.dp)) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = state.type.displayName(),
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.accent,
                    )
                    Text(
                        text = "Level ${dialAnimation.displayedLevel}/4",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier =
                            Modifier.clearAndSetSemantics {
                                contentDescription = "Level ${dialAnimation.displayedLevel} of 4"
                            },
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
                    accentColor = colors.accent,
                )
            }
            StatusBox(
                state = state,
                colors = colors,
                onComplete = { onComplete(state.type) },
                modifier = Modifier.padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
            )
        }
    }
}
