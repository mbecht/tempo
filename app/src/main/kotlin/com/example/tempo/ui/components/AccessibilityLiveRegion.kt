package com.example.tempo.ui.components

import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/**
 * An otherwise invisible node that TalkBack announces whenever [message]
 * changes, for events (section 7's level-ups and misses) that have no
 * dedicated on-screen text of their own to announce.
 */
@Composable
fun AccessibilityLiveRegion(message: String) {
    if (message.isEmpty()) return
    Text(
        text = message,
        modifier =
            Modifier
                .size(1.dp)
                .semantics { liveRegion = LiveRegionMode.Polite },
    )
}
