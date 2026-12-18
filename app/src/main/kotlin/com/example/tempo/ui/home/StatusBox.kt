package com.example.tempo.ui.home

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.tempo.domain.Phase
import com.example.tempo.ui.theme.SectionColorSet

private const val STATUS_BOX_CORNER_RADIUS_DP = 12
private const val STATUS_BOX_MIN_HEIGHT_DP = 48

/**
 * Phase 7.1's tinted status box. In [Phase.WINDOW] the whole box completes
 * the workout (rule 3): a single tappable area with a ripple, `Role.Button`
 * and a content description, plus a "Tap to complete" hint. For the 30
 * seconds after a completion (rule 3.6, [SectionUiState.canUndo]) the box
 * stays just as tappable, now to undo instead, with a "Tap to undo" hint
 * that fades into the static rest copy once that window closes — at which
 * point the box is no longer clickable until its next workout window.
 */
@Composable
fun StatusBox(
    state: SectionUiState,
    colors: SectionColorSet,
    onComplete: () -> Unit,
    onUndo: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isWindow = state.phase == Phase.WINDOW
    val clickModifier =
        when {
            isWindow ->
                Modifier
                    .clickable(onClickLabel = null, role = Role.Button, onClick = onComplete)
                    .semantics(mergeDescendants = true) {
                        contentDescription = "Complete ${state.name} workout, ${state.statusText}"
                    }
            state.canUndo ->
                Modifier
                    .clickable(onClickLabel = null, role = Role.Button, onClick = onUndo)
                    .semantics(mergeDescendants = true) {
                        contentDescription = "Undo ${state.name} workout completion"
                    }
            else -> Modifier
        }

    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .heightIn(min = STATUS_BOX_MIN_HEIGHT_DP.dp)
                .clip(RoundedCornerShape(STATUS_BOX_CORNER_RADIUS_DP.dp))
                .background(colors.boxBackground)
                .then(clickModifier)
                .padding(12.dp),
    ) {
        if (isWindow) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                WindowBar(
                    remainingText = state.statusText,
                    remainingFraction = state.windowRemainingFraction,
                    fillColor = colors.accent,
                    trackColor = colors.barTrack,
                    onBoxColor = colors.onBox,
                )
                Text(
                    text = "Tap to complete",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onBox,
                )
            }
        } else {
            Crossfade(targetState = state.canUndo, label = "undo-fade") { canUndo ->
                if (canUndo) {
                    UndoBox(textColor = colors.onBox)
                } else {
                    RestBox(nextWindowText = state.statusText, textColor = colors.onBox)
                }
            }
        }
    }
}
