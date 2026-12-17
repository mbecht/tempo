package com.example.tempo

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.tempo.data.AppStateRepository
import com.example.tempo.data.tempoDataStore
import com.example.tempo.domain.SystemClock
import com.example.tempo.notifications.NotificationScheduler
import com.example.tempo.ui.faq.FaqDialog
import com.example.tempo.ui.home.HomeRoute
import com.example.tempo.ui.home.HomeViewModel
import com.example.tempo.ui.home.HomeViewModelFactory
import com.example.tempo.ui.settings.SettingsDialog
import com.example.tempo.ui.settings.SettingsViewModel
import com.example.tempo.ui.settings.SettingsViewModelFactory
import com.example.tempo.ui.theme.TempoTheme
import com.example.tempo.ui.updates.AppUpdatesDialog

class MainActivity : ComponentActivity() {
    private val repository by lazy {
        AppStateRepository(applicationContext.tempoDataStore, SystemClock(), NotificationScheduler(applicationContext))
    }

    private val homeViewModel: HomeViewModel by viewModels {
        HomeViewModelFactory(repository = repository, clock = SystemClock())
    }
    private val settingsViewModel: SettingsViewModel by viewModels {
        SettingsViewModelFactory(repository = repository)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            TempoApp(homeViewModel, settingsViewModel)
        }
    }
}

private enum class OverlayDialog { SETTINGS, FAQ, APP_UPDATES }

@Composable
private fun TempoApp(
    homeViewModel: HomeViewModel,
    settingsViewModel: SettingsViewModel,
) {
    val settings by settingsViewModel.settings.collectAsStateWithLifecycle()
    var openDialog by remember { mutableStateOf<OverlayDialog?>(null) }

    TempoTheme(themeOption = settings.theme) {
        HomeRoute(
            viewModel = homeViewModel,
            onOpenAppUpdates = { openDialog = OverlayDialog.APP_UPDATES },
            onOpenFaq = { openDialog = OverlayDialog.FAQ },
            onOpenSettings = { openDialog = OverlayDialog.SETTINGS },
        )

        when (openDialog) {
            OverlayDialog.SETTINGS ->
                SettingsDialog(viewModel = settingsViewModel, onDismiss = { openDialog = null })
            OverlayDialog.FAQ -> FaqDialog(onDismiss = { openDialog = null })
            OverlayDialog.APP_UPDATES -> AppUpdatesDialog(onDismiss = { openDialog = null })
            null -> Unit
        }
    }
}
