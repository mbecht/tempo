package com.example.tempo.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.tempo.data.AppStateRepository
import com.example.tempo.domain.AppState
import com.example.tempo.domain.Clock
import com.example.tempo.domain.SectionType
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class HomeViewModel(
    private val repository: AppStateRepository,
    private val clock: Clock,
    tickIntervalMillis: Long = TICK_INTERVAL_MILLIS,
) : ViewModel() {
    private val _completionEvents = MutableSharedFlow<SectionType>(extraBufferCapacity = 1)
    val completionEvents: SharedFlow<SectionType> = _completionEvents.asSharedFlow()

    /** Section 7's "announce level-ups and misses with a live region": one line of text per event. */
    private val _accessibilityAnnouncements = MutableSharedFlow<String>(extraBufferCapacity = SectionType.entries.size)
    val accessibilityAnnouncements: SharedFlow<String> = _accessibilityAnnouncements.asSharedFlow()

    private var previousAppState: AppState? = null
    private var lastCompletedSection: SectionType? = null
    private var suppressedUndoSection: SectionType? = null

    val uiState =
        combine(repository.appState, ticker(tickIntervalMillis)) { appState, _ ->
            emitSectionEvents(appState)
            val now = clock.now()
            HomeUiState(
                sections =
                    SectionType.entries.map { type ->
                        appState.sections.getValue(type).toUiState(type, now)
                    },
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), HomeUiState())

    /** Call from ON_RESUME: recalculates catch-up immediately instead of waiting for the next tick. */
    fun onResume() {
        viewModelScope.launch { repository.advanceIfNeeded() }
    }

    fun completeSection(section: SectionType) {
        viewModelScope.launch {
            repository.complete(section)
            lastCompletedSection = section
            _completionEvents.emit(section)
        }
    }

    fun undo() {
        viewModelScope.launch {
            val section = lastCompletedSection
            if (repository.undo() && section != null) {
                suppressedUndoSection = section
            }
        }
    }

    /**
     * Compares [appState] against the previous emission to detect level-ups and misses
     * per section (rules 3.2 and 3.3), skipping the one section [undo] just restored so
     * that reverting a completion is never announced as a miss.
     */
    private suspend fun emitSectionEvents(appState: AppState) {
        val previous = previousAppState
        previousAppState = appState
        if (previous == null || previous === appState) return

        for (type in SectionType.entries) {
            val old = previous.sections.getValue(type)
            val new = appState.sections.getValue(type)
            if (old == new) continue
            if (type == suppressedUndoSection) {
                suppressedUndoSection = null
                continue
            }
            val wasReset = old.streak > 0 || new.level < old.level || new.dialSegments < old.dialSegments
            val event =
                when {
                    new.level > old.level -> SectionEvent.LeveledUp(type, new.level)
                    new.streak == 0 && wasReset -> SectionEvent.Missed(type)
                    else -> null
                }
            event?.let { _accessibilityAnnouncements.emit(it.announcement()) }
        }
    }

    private fun ticker(intervalMillis: Long): Flow<Unit> =
        flow {
            while (true) {
                emit(Unit)
                delay(intervalMillis)
            }
        }

    companion object {
        private const val TICK_INTERVAL_MILLIS = 60_000L
        private const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}

class HomeViewModelFactory(
    private val repository: AppStateRepository,
    private val clock: Clock,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T = HomeViewModel(repository, clock) as T
}
