package com.example.tempo.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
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
import com.example.tempo.domain.SectionType
import com.example.tempo.ui.components.AccessibilityLiveRegion
import com.example.tempo.ui.theme.TempoTheme
import kotlinx.coroutines.withTimeoutOrNull

private const val UNDO_SNACKBAR_TIMEOUT_MILLIS = 5_000L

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
    )
}

@Composable
fun HomeScreen(
    uiState: HomeUiState,
    snackbarHostState: SnackbarHostState,
    onComplete: (SectionType) -> Unit,
    onOpenAppUpdates: () -> Unit,
    onOpenFaq: () -> Unit,
    onOpenSettings: () -> Unit,
    announcement: String = "",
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
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(horizontal = 16.dp)
                    .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            AccessibilityLiveRegion(announcement)
            uiState.sections.forEach { section ->
                SectionCard(
                    state = section,
                    accentColor = TempoTheme.sectionColors.colorFor(section.type),
                    onComplete = onComplete,
                )
            }
        }
    }
}
