package com.example.tempo.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.tempo.domain.SectionId
import com.example.tempo.ui.theme.SectionColorSet

private const val CARD_CORNER_RADIUS_DP = 16
private const val EDIT_TOUCH_TARGET_DP = 48

@Composable
fun SectionCard(
    state: SectionUiState,
    colors: SectionColorSet,
    onComplete: (SectionId) -> Unit,
    onUndo: (SectionId) -> Unit,
    modifier: Modifier = Modifier,
    onEdit: (() -> Unit)? = null,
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
                    Row {
                        Text(
                            text = state.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.accent,
                        )
                        if (onEdit != null) {
                            IconButton(onClick = onEdit, modifier = Modifier.size(EDIT_TOUCH_TARGET_DP.dp)) {
                                Icon(Icons.Filled.Edit, contentDescription = "Edit ${state.name}")
                            }
                        }
                    }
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
                    iconKey = state.iconKey,
                    fraction = dialAnimation.animatedFraction,
                    nextTickFraction = state.nextTickFraction,
                    accentColor = colors.accent,
                )
            }
            StatusBox(
                state = state,
                colors = colors,
                onComplete = { onComplete(state.id) },
                onUndo = { onUndo(state.id) },
                modifier = Modifier.padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
            )
        }
    }
}
