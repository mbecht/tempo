package com.example.tempo.ui.customexercise

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.tempo.domain.SectionColorKey
import com.example.tempo.ui.components.AppDialog
import com.example.tempo.ui.components.rememberNotificationPermissionToggle
import com.example.tempo.ui.theme.DarkSectionColors
import com.example.tempo.ui.theme.TempoTheme
import java.time.Duration

private const val MIN_NAME_LENGTH = 1
private const val MAX_NAME_LENGTH = 25
private const val MIN_DURATION_VALUE = 1
private const val MAX_DURATION_VALUE = 24
private const val HOURS_PER_DAY = 24
private const val COLOR_CIRCLE_SIZE_DP = 40
private const val COLOR_TOUCH_TARGET_DP = 48
private const val COLOR_SELECTED_RING_WIDTH_DP = 3
private val NAME_PATTERN = Regex("^[A-Za-z0-9 ]*$")
private val CUSTOM_COLOR_KEYS =
    listOf(
        SectionColorKey.AMBER,
        SectionColorKey.SKY,
        SectionColorKey.ORCHID,
        SectionColorKey.LIME,
        SectionColorKey.SLATE,
    )

enum class DurationUnit { HOURS, DAYS }

/** What the dialog is for: a blank Add, or an Edit prefilled from the existing custom section. */
sealed interface CustomExerciseMode {
    data object Add : CustomExerciseMode

    data class Edit(
        val name: String,
        val colorKey: SectionColorKey,
        val windowDuration: Duration,
        val restDuration: Duration,
        val closingReminderEnabled: Boolean,
    ) : CustomExerciseMode
}

private fun Duration.toValueAndUnit(): Pair<Int, DurationUnit> {
    val hours = toHours()
    return if (hours % HOURS_PER_DAY == 0L) {
        (hours / HOURS_PER_DAY).toInt() to DurationUnit.DAYS
    } else {
        hours.toInt() to DurationUnit.HOURS
    }
}

private fun durationFrom(
    value: Int,
    unit: DurationUnit,
): Duration =
    when (unit) {
        DurationUnit.HOURS -> Duration.ofHours(value.toLong())
        DurationUnit.DAYS -> Duration.ofDays(value.toLong())
    }

private fun SectionColorKey.label(): String =
    when (this) {
        SectionColorKey.AMBER -> "Amber"
        SectionColorKey.SKY -> "Sky"
        SectionColorKey.ORCHID -> "Orchid"
        SectionColorKey.LIME -> "Lime"
        SectionColorKey.SLATE -> "Slate"
        else -> name
    }

/**
 * Phase 7.2's Add/Edit "Custom Exercise" dialog. All fields are required; Save stays disabled
 * until every field is valid. Closing with unsaved input asks "Discard changes?" first. In Edit
 * mode, a "Delete custom exercise" button at the bottom asks for confirmation before calling
 * [onDelete].
 */
@Composable
fun CustomExerciseDialog(
    mode: CustomExerciseMode,
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        colorKey: SectionColorKey,
        windowDuration: Duration,
        restDuration: Duration,
        closingReminderEnabled: Boolean,
    ) -> Unit,
    onDelete: () -> Unit = {},
) {
    val edit = mode as? CustomExerciseMode.Edit
    val initialName = edit?.name ?: ""
    val initialColorKey = edit?.colorKey
    val (initialWindowValue, initialWindowUnit) = edit?.windowDuration?.toValueAndUnit() ?: (1 to DurationUnit.DAYS)
    val (initialRestValue, initialRestUnit) = edit?.restDuration?.toValueAndUnit() ?: (1 to DurationUnit.DAYS)
    val initialReminderEnabled = edit?.closingReminderEnabled ?: false

    var name by remember { mutableStateOf(initialName) }
    var colorKey by remember { mutableStateOf(initialColorKey) }
    var windowValueText by remember { mutableStateOf(initialWindowValue.toString()) }
    var windowUnit by remember { mutableStateOf(initialWindowUnit) }
    var restValueText by remember { mutableStateOf(initialRestValue.toString()) }
    var restUnit by remember { mutableStateOf(initialRestUnit) }
    var closingReminderEnabled by remember { mutableStateOf(initialReminderEnabled) }
    var showDiscardConfirm by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val permission = rememberNotificationPermissionToggle()

    val trimmedName = name.trim()
    val windowValue = windowValueText.toIntOrNull()
    val restValue = restValueText.toIntOrNull()
    val nameValid = trimmedName.length in MIN_NAME_LENGTH..MAX_NAME_LENGTH
    val windowValid = windowValue != null && windowValue in MIN_DURATION_VALUE..MAX_DURATION_VALUE
    val restValid = restValue != null && restValue in MIN_DURATION_VALUE..MAX_DURATION_VALUE
    val allValid = nameValid && windowValid && restValid && colorKey != null

    val hasChanges =
        name != initialName ||
            colorKey != initialColorKey ||
            windowValueText != initialWindowValue.toString() ||
            windowUnit != initialWindowUnit ||
            restValueText != initialRestValue.toString() ||
            restUnit != initialRestUnit ||
            closingReminderEnabled != initialReminderEnabled

    val attemptDismiss = { if (hasChanges) showDiscardConfirm = true else onDismiss() }

    AppDialog(
        title = if (edit != null) "Edit Custom Exercise" else "Custom Exercise",
        onDismiss = attemptDismiss,
    ) {
        Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            NameField(name = name, onNameChange = { name = it }, isValid = nameValid)
            DurationField(
                label = "Workout window time",
                valueText = windowValueText,
                onValueChange = { windowValueText = it },
                unit = windowUnit,
                onUnitChange = { windowUnit = it },
                isValid = windowValid,
            )
            DurationField(
                label = "Rest and recover time",
                valueText = restValueText,
                onValueChange = { restValueText = it },
                unit = restUnit,
                onUnitChange = { restUnit = it },
                isValid = restValid,
            )
            if (edit != null) {
                Text(
                    text = "Changes apply from your next cycle.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            ColorPicker(selected = colorKey, onSelect = { colorKey = it })
            ClosingReminderToggle(
                checked = closingReminderEnabled,
                onCheckedChange = { enabled -> permission.requestToggle(enabled) { closingReminderEnabled = it } },
            )
            if (permission.deniedMessage != null) {
                Text(
                    text = permission.deniedMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
            Button(
                onClick = {
                    onSave(
                        trimmedName,
                        checkNotNull(colorKey),
                        durationFrom(checkNotNull(windowValue), windowUnit),
                        durationFrom(checkNotNull(restValue), restUnit),
                        closingReminderEnabled,
                    )
                },
                enabled = allValid,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Save")
            }
            if (edit != null) {
                TextButton(onClick = { showDeleteConfirm = true }, modifier = Modifier.fillMaxWidth()) {
                    Text("Delete custom exercise")
                }
            }
        }
    }

    if (showDiscardConfirm) {
        AlertDialog(
            onDismissRequest = { showDiscardConfirm = false },
            title = { Text("Discard changes?") },
            confirmButton = {
                TextButton(onClick = {
                    showDiscardConfirm = false
                    onDismiss()
                }) { Text("Discard") }
            },
            dismissButton = {
                TextButton(onClick = { showDiscardConfirm = false }) { Text("Keep editing") }
            },
        )
    }

    if (showDeleteConfirm && edit != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete ${edit.name}?") },
            text = { Text("Its level and streak will be lost. This can't be undone.") },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteConfirm = false
                    onDelete()
                }) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun NameField(
    name: String,
    onNameChange: (String) -> Unit,
    isValid: Boolean,
) {
    Column {
        TextField(
            value = name,
            onValueChange = { candidate ->
                if (candidate.length <= MAX_NAME_LENGTH && NAME_PATTERN.matches(candidate)) onNameChange(candidate)
            },
            label = { Text("Name") },
            singleLine = true,
            isError = name.isNotEmpty() && !isValid,
            modifier = Modifier.fillMaxWidth(),
        )
        Text(
            text = "${name.length}/$MAX_NAME_LENGTH",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DurationField(
    label: String,
    valueText: String,
    onValueChange: (String) -> Unit,
    unit: DurationUnit,
    onUnitChange: (DurationUnit) -> Unit,
    isValid: Boolean,
) {
    Column {
        Text(label, style = MaterialTheme.typography.bodyLarge)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            TextField(
                value = valueText,
                onValueChange = { candidate ->
                    if (candidate.length <= 2 && candidate.all(Char::isDigit)) onValueChange(candidate)
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                isError = valueText.isNotEmpty() && !isValid,
                singleLine = true,
                modifier = Modifier.size(width = 80.dp, height = 56.dp),
            )
            SingleChoiceSegmentedButtonRow {
                DurationUnit.entries.forEachIndexed { index, option ->
                    SegmentedButton(
                        selected = unit == option,
                        onClick = { onUnitChange(option) },
                        shape = SegmentedButtonDefaults.itemShape(index = index, count = DurationUnit.entries.size),
                    ) {
                        Text(if (option == DurationUnit.HOURS) "hrs" else "days")
                    }
                }
            }
        }
    }
}

@Composable
private fun ColorPicker(
    selected: SectionColorKey?,
    onSelect: (SectionColorKey) -> Unit,
) {
    val isDark = TempoTheme.sectionColors === DarkSectionColors
    val ringColor = if (isDark) Color.White else Color(0xFF1A1A1A)

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        for (key in CUSTOM_COLOR_KEYS) {
            val isSelected = key == selected
            val accent = TempoTheme.sectionColors.accentFor(key)
            Box(
                modifier =
                    Modifier
                        .size(COLOR_TOUCH_TARGET_DP.dp)
                        .selectable(
                            selected = isSelected,
                            onClick = { onSelect(key) },
                            role = Role.RadioButton,
                        ).semantics {
                            contentDescription = key.label() + if (isSelected) ", selected" else ""
                        },
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier =
                        Modifier
                            .size(COLOR_CIRCLE_SIZE_DP.dp)
                            .clip(CircleShape)
                            .background(accent)
                            .let {
                                if (isSelected) {
                                    it.border(
                                        COLOR_SELECTED_RING_WIDTH_DP.dp,
                                        ringColor,
                                        CircleShape,
                                    )
                                } else {
                                    it
                                }
                            },
                )
            }
        }
    }
}

@Composable
private fun ClosingReminderToggle(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .toggleable(value = checked, onValueChange = onCheckedChange, role = Role.Switch),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "Remind me 30 min before window closes",
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f).padding(end = 12.dp),
        )
        Switch(checked = checked, onCheckedChange = null)
    }
}
