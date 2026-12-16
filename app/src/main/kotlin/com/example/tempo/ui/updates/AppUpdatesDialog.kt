package com.example.tempo.ui.updates

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.tempo.BuildConfig
import com.example.tempo.R
import com.example.tempo.ui.components.AppDialog

/** App Updates dialog (section 4.4): the installed version and the changelog. */
@Composable
fun AppUpdatesDialog(onDismiss: () -> Unit) {
    AppDialog(title = stringResource(R.string.app_updates_title), onDismiss = onDismiss) {
        Text(
            text = stringResource(R.string.app_updates_version_label, BuildConfig.VERSION_NAME),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(bottom = 16.dp),
        )
        changelogEntries.forEach { entry ->
            Text(
                text = "Version ${entry.version} – ${entry.description}",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(bottom = 12.dp),
            )
        }
    }
}
