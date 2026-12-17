package com.example.tempo.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.tempo.domain.SectionId
import com.example.tempo.domain.SectionKind
import com.example.tempo.ui.components.AccessibilityLiveRegion
import com.example.tempo.ui.customexercise.CustomExerciseDialog
import com.example.tempo.ui.customexercise.CustomExerciseMode
import com.example.tempo.ui.theme.TempoTheme
import kotlinx.coroutines.withTimeoutOrNull

private const val UNDO_SNACKBAR_TIMEOUT_MILLIS = 5_000L
private const val ADD_CUSTOM_BUTTON_HEIGHT_DP = 56

@Composable
fun HomeRoute(
    viewModel: HomeViewModel,
    onOpenAppUpdates: () -> Unit,
    onOpenFaq: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer =
            LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME) viewModel.onResume()
            }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var announcement by remember { mutableStateOf("") }
    var showAddDialog by remember { mutableStateOf(false) }
    var showEditDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.completionEvents.collect {
            withTimeoutOrNull(UNDO_SNACKBAR_TIMEOUT_MILLIS) {
                val result =
                    snackbarHostState.showSnackbar(
                        message = "Workout logged",
                        actionLabel = "Undo",
                        withDismissAction = false,
                    )
                if (result == SnackbarResult.ActionPerformed) viewModel.undo()
            }
        }
    }

    LaunchedEffect(Unit) {
        viewModel.accessibilityAnnouncements.collect { announcement = it }
    }

    HomeScreen(
        uiState = uiState,
        snackbarHostState = snackbarHostState,
        announcement = announcement,
        onComplete = viewModel::completeSection,
        onOpenAppUpdates = onOpenAppUpdates,
        onOpenFaq = onOpenFaq,
        onOpenSettings = onOpenSettings,
        onAddCustomSection = { showAddDialog = true },
        onEditCustomSection = { showEditDialog = true },
    )

    val customSection = uiState.sections.firstOrNull { it.kind == SectionKind.CUSTOM }

    if (showAddDialog) {
        CustomExerciseDialog(
            mode = CustomExerciseMode.Add,
            onDismiss = { showAddDialog = false },
            onSave = { name, colorKey, windowDuration, restDuration, closingReminderEnabled ->
                viewModel.addCustomSection(name, colorKey, windowDuration, restDuration, closingReminderEnabled)
                showAddDialog = false
            },
        )
    }

    if (showEditDialog && customSection != null) {
        CustomExerciseDialog(
            mode =
                CustomExerciseMode.Edit(
                    name = customSection.name,
                    colorKey = customSection.colorKey,
                    windowDuration = requireNotNull(customSection.windowDuration),
                    restDuration = requireNotNull(customSection.restDuration),
                    closingReminderEnabled = customSection.closingReminderEnabled,
                ),
            onDismiss = { showEditDialog = false },
            onSave = { name, colorKey, windowDuration, restDuration, closingReminderEnabled ->
                viewModel.updateCustomSection(name, colorKey, windowDuration, restDuration, closingReminderEnabled)
                showEditDialog = false
            },
            onDelete = {
                viewModel.deleteCustomSection()
                showEditDialog = false
            },
        )
    }
}

@Composable
fun HomeScreen(
    uiState: HomeUiState,
    snackbarHostState: SnackbarHostState,
    onComplete: (SectionId) -> Unit,
    onOpenAppUpdates: () -> Unit,
    onOpenFaq: () -> Unit,
    onOpenSettings: () -> Unit,
    announcement: String = "",
    onAddCustomSection: () -> Unit = {},
    onEditCustomSection: () -> Unit = {},
) {
    Scaffold(
        topBar = {
            TopBar(
                onOpenAppUpdates = onOpenAppUpdates,
                onOpenFaq = onOpenFaq,
                onOpenSettings = onOpenSettings,
                modifier = Modifier.padding(top = 4.dp),
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        val hasCustomSection = uiState.sections.any { it.kind == SectionKind.CUSTOM }
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(vertical = 12.dp),
        ) {
            item { AccessibilityLiveRegion(announcement) }
            if (!hasCustomSection) {
                item { AddCustomExerciseButton(onClick = onAddCustomSection) }
            }
            items(uiState.sections, key = { it.id }) { section ->
                SectionCard(
                    state = section,
                    colors = TempoTheme.sectionColors.setFor(section.colorKey),
                    onComplete = onComplete,
                    onEdit = if (section.kind == SectionKind.CUSTOM) onEditCustomSection else null,
                )
            }
        }
    }
}

@Composable
private fun AddCustomExerciseButton(onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().height(ADD_CUSTOM_BUTTON_HEIGHT_DP.dp),
        shape = RoundedCornerShape(16.dp),
    ) {
        Text("+ Custom Exercise")
    }
}
