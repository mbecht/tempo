package com.example.tempo.ui.settings

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.tempo.R
import com.example.tempo.domain.Settings
import com.example.tempo.domain.ThemeOption
import com.example.tempo.ui.components.AppDialog
import kotlin.math.roundToInt

@Composable
fun SettingsDialog(
    viewModel: SettingsViewModel,
    onDismiss: () -> Unit,
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var permissionDeniedMessage by remember { mutableStateOf<String?>(null) }
    var pendingSetter by remember { mutableStateOf<((Boolean) -> Unit)?>(null) }

    val permissionLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            val setter = pendingSetter
            pendingSetter = null
            if (granted) {
                permissionDeniedMessage = null
                setter?.invoke(true)
            } else {
                permissionDeniedMessage = context.getString(R.string.settings_notification_permission_denied)
            }
        }

    fun requestToggle(
        enabled: Boolean,
        setter: (Boolean) -> Unit,
    ) {
        val needsRuntimePermission = enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
        if (!needsRuntimePermission) {
            permissionDeniedMessage = null
            setter(enabled)
            return
        }
        val granted =
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
        if (granted) {
            permissionDeniedMessage = null
            setter(true)
        } else {
            pendingSetter = setter
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    SettingsDialogContent(
        settings = settings,
        onRecoveryDaysChange = viewModel::setRecoveryDays,
        onWindowDaysChange = viewModel::setWindowDays,
        onNotifyWindowOpenChange = { enabled -> requestToggle(enabled, viewModel::setNotifyWindowOpen) },
        onNotifyWindowClosingSoonChange = { enabled ->
            requestToggle(enabled, viewModel::setNotifyWindowClosingSoon)
        },
        onThemeChange = viewModel::setTheme,
        permissionDeniedMessage = permissionDeniedMessage,
        onDismiss = onDismiss,
    )
}

@Composable
fun SettingsDialogContent(
    settings: Settings,
    onRecoveryDaysChange: (Int) -> Unit,
    onWindowDaysChange: (Int) -> Unit,
    onNotifyWindowOpenChange: (Boolean) -> Unit,
    onNotifyWindowClosingSoonChange: (Boolean) -> Unit,
    onThemeChange: (ThemeOption) -> Unit,
    onDismiss: () -> Unit,
    permissionDeniedMessage: String? = null,
) {
    AppDialog(title = stringResource(R.string.settings_title), onDismiss = onDismiss) {
        DaysSlider(
            label = stringResource(R.string.settings_recovery_label),
            days = settings.recoveryDays,
            onDaysChange = onRecoveryDaysChange,
        )
        DaysSlider(
            label = stringResource(R.string.settings_window_label),
            days = settings.windowDays,
            onDaysChange = onWindowDaysChange,
        )
        Text(
            text = stringResource(R.string.settings_cycle_note),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp, bottom = 16.dp),
        )
        NotificationToggleRow(
            title = stringResource(R.string.settings_notify_open_title),
            description = stringResource(R.string.settings_notify_open_description),
            checked = settings.notifyWindowOpen,
            onCheckedChange = onNotifyWindowOpenChange,
        )
        NotificationToggleRow(
            title = stringResource(R.string.settings_notify_closing_title),
            description = stringResource(R.string.settings_notify_closing_description),
            checked = settings.notifyWindowClosingSoon,
            onCheckedChange = onNotifyWindowClosingSoonChange,
        )
        if (permissionDeniedMessage != null) {
            Text(
                text = permissionDeniedMessage,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
        Text(
            text = stringResource(R.string.settings_theme_label),
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.padding(top = 12.dp, bottom = 8.dp),
        )
        ThemeSelector(selected = settings.theme, onSelect = onThemeChange)
    }
}

@Composable
private fun DaysSlider(
    label: String,
    days: Int,
    onDaysChange: (Int) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(label, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = pluralStringResource(R.plurals.days_value, days, days),
                style = MaterialTheme.typography.bodyLarge,
            )
        }
        Slider(
            value = days.toFloat(),
            onValueChange = { onDaysChange(it.roundToInt()) },
            valueRange = Settings.MIN_DAYS.toFloat()..Settings.MAX_DAYS.toFloat(),
            steps = Settings.MAX_DAYS - Settings.MIN_DAYS - 1,
            modifier = Modifier.semantics { contentDescription = label },
        )
    }
}

@Composable
private fun NotificationToggleRow(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .toggleable(value = checked, onValueChange = onCheckedChange, role = Role.Switch)
                .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(checked = checked, onCheckedChange = null)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ThemeSelector(
    selected: ThemeOption,
    onSelect: (ThemeOption) -> Unit,
) {
    val options = ThemeOption.entries
    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        options.forEachIndexed { index, option ->
            SegmentedButton(
                selected = selected == option,
                onClick = { onSelect(option) },
                shape = SegmentedButtonDefaults.itemShape(index = index, count = options.size),
            ) {
                Text(option.label())
            }
        }
    }
}

@Composable
private fun ThemeOption.label(): String =
    when (this) {
        ThemeOption.DARK -> stringResource(R.string.settings_theme_dark)
        ThemeOption.LIGHT -> stringResource(R.string.settings_theme_light)
        ThemeOption.SYSTEM -> stringResource(R.string.settings_theme_system)
    }
