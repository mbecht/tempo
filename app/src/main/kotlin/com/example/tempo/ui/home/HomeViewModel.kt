package com.example.tempo.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.tempo.data.AppStateRepository
import com.example.tempo.domain.AppState
import com.example.tempo.domain.Clock
import com.example.tempo.domain.SectionColorKey
import com.example.tempo.domain.SectionId
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Duration
import java.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModel(
    private val repository: AppStateRepository,
    private val clock: Clock,
    tickIntervalMillis: Long = TICK_INTERVAL_MILLIS,
) : ViewModel() {
    private val _completionEvents = MutableSharedFlow<SectionId>(extraBufferCapacity = 1)
    val completionEvents: SharedFlow<SectionId> = _completionEvents.asSharedFlow()

    /** Section 7's "announce level-ups and misses with a live region": one line of text per event. */
    private val _accessibilityAnnouncements = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val accessibilityAnnouncements: SharedFlow<String> = _accessibilityAnnouncements.asSharedFlow()

    private var previousAppState: AppState? = null
    private var lastCompletedSection: SectionId? = null
    private var suppressedUndoSection: SectionId? = null

    /** The section awaiting undo (rule 3.6), while its 30-second window is still open. */
    private val pendingUndo = MutableStateFlow<PendingUndo?>(null)

    /** Ticks quickly while [pendingUndo] is set, so the status box flips back within the same
     * second its undo window closes, instead of waiting for the next 60-second [ticker]. */
    private val undoTicker: Flow<Unit> =
        pendingUndo.flatMapLatest { pending ->
            if (pending == null) {
                flowOf(Unit)
            } else {
                flow {
                    while (true) {
                        emit(Unit)
                        delay(UNDO_TICK_INTERVAL_MILLIS)
                    }
                }
            }
        }

    val uiState =
        combine(repository.appState, ticker(tickIntervalMillis), undoTicker) { appState, _, _ ->
            emitSectionEvents(appState)
            val now = clock.now()
            val pending = pendingUndo.value
            if (pending != null && Duration.between(pending.completedAt, now) >= AppStateRepository.UNDO_WINDOW) {
                pendingUndo.value = null
            }
            val stillPending = pendingUndo.value
            HomeUiState(
                sections =
                    appState.sections.map {
                        it.toUiState(now, canUndo = stillPending?.sectionId == it.id)
                    },
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), HomeUiState())

    /** Call from ON_RESUME: recalculates catch-up immediately instead of waiting for the next tick. */
    fun onResume() {
        viewModelScope.launch { repository.advanceIfNeeded() }
    }

    fun completeSection(sectionId: SectionId) {
        viewModelScope.launch {
            repository.complete(sectionId)
            lastCompletedSection = sectionId
            pendingUndo.value = PendingUndo(sectionId, clock.now())
            _completionEvents.emit(sectionId)
        }
    }

    fun undo() {
        viewModelScope.launch {
            val section = lastCompletedSection
            if (repository.undo() && section != null) {
                suppressedUndoSection = section
            }
            pendingUndo.value = null
        }
    }

    fun addCustomSection(
        name: String,
        colorKey: SectionColorKey,
        windowDuration: Duration,
        restDuration: Duration,
        closingReminderEnabled: Boolean,
    ) {
        viewModelScope.launch {
            repository.addCustomSection(name, colorKey, windowDuration, restDuration, closingReminderEnabled)
        }
    }

    fun updateCustomSection(
        name: String,
        colorKey: SectionColorKey,
        windowDuration: Duration,
        restDuration: Duration,
        closingReminderEnabled: Boolean,
    ) {
        viewModelScope.launch {
            repository.updateCustomSection(name, colorKey, windowDuration, restDuration, closingReminderEnabled)
        }
    }

    fun deleteCustomSection() {
        viewModelScope.launch { repository.deleteCustomSection() }
    }

    /**
     * Compares [appState] against the previous emission to detect level-ups and misses per
     * section (rules 3.2 and 3.3), skipping the one section [undo] just restored so that
     * reverting a completion is never announced as a miss. A section present in only one of the
     * two states (just added or just deleted) has nothing to compare, so it is skipped too.
     */
    private suspend fun emitSectionEvents(appState: AppState) {
        val previous = previousAppState
        previousAppState = appState
        if (previous == null || previous === appState) return

        for (section in appState.sections) {
            val old = previous.sectionOrNull(section.id)?.state ?: continue
            val new = section.state
            if (old == new) continue
            if (section.id == suppressedUndoSection) {
                suppressedUndoSection = null
                continue
            }
            val wasReset = old.streak > 0 || new.level < old.level || new.dialSegments < old.dialSegments
            val event =
                when {
                    new.level > old.level -> SectionEvent.LeveledUp(section.name, new.level)
                    new.streak == 0 && wasReset -> SectionEvent.Missed(section.name)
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

    private data class PendingUndo(val sectionId: SectionId, val completedAt: Instant)

    companion object {
        private const val TICK_INTERVAL_MILLIS = 60_000L
        private const val STOP_TIMEOUT_MILLIS = 5_000L
        private const val UNDO_TICK_INTERVAL_MILLIS = 500L
    }
}

class HomeViewModelFactory(
    private val repository: AppStateRepository,
    private val clock: Clock,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T = HomeViewModel(repository, clock) as T
}
