package com.example.tempo.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.tempo.data.AppStateRepository
import com.example.tempo.domain.Settings
import com.example.tempo.domain.ThemeOption
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Exposes [Settings] for the Settings dialog (section 4.2) and saves edits through the repository immediately. */
class SettingsViewModel(
    private val repository: AppStateRepository,
) : ViewModel() {
    val settings =
        repository.appState
            .map { it.settings }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), Settings())

    fun setRecoveryDays(days: Int) = update { it.copy(recoveryDays = days) }

    fun setWindowDays(days: Int) = update { it.copy(windowDays = days) }

    fun setNotifyWindowOpen(enabled: Boolean) = update { it.copy(notifyWindowOpen = enabled) }

    fun setNotifyWindowClosingSoon(enabled: Boolean) = update { it.copy(notifyWindowClosingSoon = enabled) }

    fun setTheme(theme: ThemeOption) = update { it.copy(theme = theme) }

    private fun update(transform: (Settings) -> Settings) {
        viewModelScope.launch { repository.updateSettings(transform) }
    }

    companion object {
        private const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}

class SettingsViewModelFactory(
    private val repository: AppStateRepository,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T = SettingsViewModel(repository) as T
}
