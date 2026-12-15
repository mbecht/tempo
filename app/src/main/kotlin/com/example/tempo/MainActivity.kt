package com.example.tempo

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.Composable
import com.example.tempo.data.AppStateRepository
import com.example.tempo.data.tempoDataStore
import com.example.tempo.domain.SystemClock
import com.example.tempo.ui.home.HomeRoute
import com.example.tempo.ui.home.HomeViewModel
import com.example.tempo.ui.home.HomeViewModelFactory
import com.example.tempo.ui.theme.TempoTheme

class MainActivity : ComponentActivity() {
    private val homeViewModel: HomeViewModel by viewModels {
        HomeViewModelFactory(
            repository = AppStateRepository(applicationContext.tempoDataStore, SystemClock()),
            clock = SystemClock(),
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            TempoApp(homeViewModel)
        }
    }
}

@Composable
private fun TempoApp(homeViewModel: HomeViewModel) {
    TempoTheme {
        HomeRoute(
            viewModel = homeViewModel,
            onOpenAppUpdates = {},
            onOpenFaq = {},
            onOpenSettings = {},
        )
    }
}
