package com.example.tempo.data

import androidx.datastore.core.DataStore
import com.example.tempo.domain.AppState
import com.example.tempo.domain.Clock
import com.example.tempo.domain.ProgressionEngine
import com.example.tempo.domain.SectionState
import com.example.tempo.domain.SectionType
import com.example.tempo.domain.Settings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import java.time.Duration
import java.time.Instant

/**
 * Single source of truth for [AppState], backed by a DataStore<AppState?>
 * (null meaning "nothing saved yet"). Every read recalculates phases up to
 * "now" before anything is persisted or observed (rule 3.4).
 */
class AppStateRepository(
    private val dataStore: DataStore<AppState?>,
    private val clock: Clock,
) {
    private var pendingUndo: UndoEntry? = null

    val appState: Flow<AppState> =
        flow {
            advanceIfNeeded()
            emitAll(dataStore.data.map { it ?: AppState.initial(clock.now()) })
        }

    /** Recalculates every section up to now and persists the result if anything changed. */
    suspend fun advanceIfNeeded() {
        val now = clock.now()
        dataStore.updateData { stored ->
            val base = stored ?: AppState.initial(now)
            ProgressionEngine.advance(base, now)
        }
    }

    /** Marks [section] complete. Only valid while that section is in its workout window. */
    suspend fun complete(section: SectionType) {
        val now = clock.now()
        lateinit var previous: SectionState
        dataStore.updateData { stored ->
            val base = stored ?: AppState.initial(now)
            val advanced = ProgressionEngine.advance(base, now)
            previous = advanced.sections.getValue(section)
            val updated = ProgressionEngine.complete(previous, now, advanced.settings)
            advanced.copy(sections = advanced.sections + (section to updated))
        }
        pendingUndo = UndoEntry(section, previous, now)
    }

    /**
     * Restores the section to exactly its state just before the most recent
     * [complete] call (rule 3.6). Returns false if there is nothing to undo,
     * or if more than [UNDO_WINDOW] has passed since that completion.
     */
    suspend fun undo(): Boolean {
        val entry = pendingUndo ?: return false
        pendingUndo = null
        if (Duration.between(entry.completedAt, clock.now()) > UNDO_WINDOW) return false

        dataStore.updateData { stored ->
            val base = stored ?: return@updateData stored
            base.copy(sections = base.sections + (entry.section to entry.previousState))
        }
        return true
    }

    suspend fun updateSettings(transform: (Settings) -> Settings) {
        dataStore.updateData { stored ->
            val base = stored ?: AppState.initial(clock.now())
            base.copy(settings = transform(base.settings))
        }
    }

    private data class UndoEntry(
        val section: SectionType,
        val previousState: SectionState,
        val completedAt: Instant,
    )

    companion object {
        val UNDO_WINDOW: Duration = Duration.ofSeconds(5)
    }
}
