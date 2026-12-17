package com.example.tempo.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import com.example.tempo.R

/**
 * A notification toggle's current denial message, and a [requestToggle] that runs rule 3.7's
 * permission flow: request `POST_NOTIFICATIONS` only when turning a toggle on needs it, revert
 * (by simply never calling [requestToggle]'s setter) and show [deniedMessage] on refusal. Shared
 * by the Settings toggles and Phase 7.2's Custom Exercise closing-reminder toggle.
 */
class NotificationPermissionToggle(
    val deniedMessage: String?,
    val requestToggle: (enabled: Boolean, setter: (Boolean) -> Unit) -> Unit,
)

@Composable
fun rememberNotificationPermissionToggle(): NotificationPermissionToggle {
    val context = LocalContext.current
    var deniedMessage by remember { mutableStateOf<String?>(null) }
    var pendingSetter by remember { mutableStateOf<((Boolean) -> Unit)?>(null) }

    val permissionLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            val setter = pendingSetter
            pendingSetter = null
            if (granted) {
                deniedMessage = null
                setter?.invoke(true)
            } else {
                deniedMessage = context.getString(R.string.settings_notification_permission_denied)
            }
        }

    val requestToggle: (Boolean, (Boolean) -> Unit) -> Unit = { enabled, setter ->
        val needsRuntimePermission = enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
        if (!needsRuntimePermission) {
            deniedMessage = null
            setter(enabled)
        } else {
            val granted =
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                    PackageManager.PERMISSION_GRANTED
            if (granted) {
                deniedMessage = null
                setter(true)
            } else {
                pendingSetter = setter
                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    return NotificationPermissionToggle(deniedMessage = deniedMessage, requestToggle = requestToggle)
}
