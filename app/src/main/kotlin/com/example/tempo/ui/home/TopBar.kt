package com.example.tempo.ui.home

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.Newspaper
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

private const val TOUCH_TARGET_DP = 48

/** Section 4.1's top bar: App Updates (newspaper) on the left, app name centered, FAQ and Settings on the right. */
@Composable
fun TopBar(
    onOpenAppUpdates: () -> Unit,
    onOpenFaq: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onOpenAppUpdates, modifier = Modifier.size(TOUCH_TARGET_DP.dp)) {
            Icon(Icons.Filled.Newspaper, contentDescription = "App updates")
        }
        Text(
            text = "Tempo",
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.weight(1f),
            textAlign = TextAlign.Center,
        )
        IconButton(onClick = onOpenFaq, modifier = Modifier.size(TOUCH_TARGET_DP.dp)) {
            Icon(Icons.AutoMirrored.Filled.HelpOutline, contentDescription = "FAQ")
        }
        IconButton(onClick = onOpenSettings, modifier = Modifier.size(TOUCH_TARGET_DP.dp)) {
            Icon(Icons.Filled.Settings, contentDescription = "Settings")
        }
    }
}
