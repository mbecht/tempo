package com.example.tempo.data

import androidx.datastore.core.DataStore
import com.example.tempo.domain.AppState
import com.example.tempo.domain.Clock
import com.example.tempo.domain.NotificationRules
import com.example.tempo.domain.ProgressionEngine
import com.example.tempo.domain.SectionState
import com.example.tempo.domain.SectionType
import com.example.tempo.domain.Settings
import com.example.tempo.notifications.NotificationRescheduler
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import java.time.Duration
import java.time.Instant
import java.time.LocalDate

/**
 * Single source of truth for [AppState], backed by a DataStore<AppState?>
 * (null meaning "nothing saved yet"). Every read recalculates phases up to
 * "now" before anything is persisted or observed (rule 3.4). [rescheduler]
 * is told about the result of every mutation, which is how Phase 6's
 * NotificationScheduler.reschedule ends up called "on app start, after any
 * state change, after settings changes, and at the end of every worker run"
 * (section 5) without this class knowing anything about WorkManager.
 */
class AppStateRepository(
    private val dataStore: DataStore<AppState?>,
    private val clock: Clock,
    private val rescheduler: NotificationRescheduler = NotificationRescheduler {},
) {
    private var pendingUndo: UndoEntry? = null

    val appState: Flow<AppState> =
        flow {
            advanceIfNeeded()
            emitAll(dataStore.data.map { it ?: AppState.initial(clock.now()) })
        }

    /** Recalculates every section up to now and persists the result if anything changed. */
    suspend fun advanceIfNeeded(): AppState {
        val now = clock.now()
        val updated =
            checkNotNull(
                dataStore.updateData { stored ->
                    val base = stored ?: AppState.initial(now)
                    ProgressionEngine.advance(base, now)
                },
            )
        rescheduler.reschedule(updated)
        return updated
    }

    /** Marks [section] complete. Only valid while that section is in its workout window. */
    suspend fun complete(section: SectionType) {
        val now = clock.now()
        lateinit var previous: SectionState
        val updated =
            checkNotNull(
                dataStore.updateData { stored ->
                    val base = stored ?: AppState.initial(now)
                    val advanced = ProgressionEngine.advance(base, now)
                    previous = advanced.sections.getValue(section)
                    val completed = ProgressionEngine.complete(previous, now, advanced.settings)
                    advanced.copy(sections = advanced.sections + (section to completed))
                },
            )
        pendingUndo = UndoEntry(section, previous, now)
        rescheduler.reschedule(updated)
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

        val updated =
            dataStore.updateData { stored ->
                val base = stored ?: return@updateData stored
                base.copy(sections = base.sections + (entry.section to entry.previousState))
            }
        updated?.let { rescheduler.reschedule(it) }
        return true
    }

    suspend fun updateSettings(transform: (Settings) -> Settings) {
        val updated =
            checkNotNull(
                dataStore.updateData { stored ->
                    val base = stored ?: AppState.initial(clock.now())
                    base.copy(settings = transform(base.settings))
                },
            )
        rescheduler.reschedule(updated)
    }

    /**
     * The daily 9am "workout window open" check (rule 3.8.A): advances state, then — if the toggle is on and
     * nothing has been sent yet today — marks and returns any sections whose window hasn't been reported open
     * yet. Returns an empty list (nothing to notify about) otherwise.
     */
    suspend fun processWindowOpenCheck(today: LocalDate): List<SectionType> {
        val now = clock.now()
        var readySections = emptyList<SectionType>()
        val updated =
            checkNotNull(
                dataStore.updateData { stored ->
                    val base = stored ?: AppState.initial(now)
                    val advanced = ProgressionEngine.advance(base, now)
                    val bookkeeping = advanced.notificationBookkeeping
                    if (!advanced.settings.notifyWindowOpen ||
                        NotificationRules.hasSentOpenNotificationToday(bookkeeping, today)
                    ) {
                        return@updateData advanced
                    }
                    val ready = NotificationRules.sectionsReadyForOpenNotification(advanced)
                    if (ready.isEmpty()) return@updateData advanced
                    readySections = ready
                    NotificationRules.markOpenNotified(advanced, ready).copy(
                        notificationBookkeeping = NotificationRules.recordOpenNotification(bookkeeping, today),
                    )
                },
            )
        rescheduler.reschedule(updated)
        return readySections
    }

    /**
     * A "window closing soon" check (rule 3.8.B), run by a work request scheduled for one section's 6-hour
     * mark. Advances state, then — if the toggle is on — gathers every section due now or within the combine
     * window and, unless today's send cap is already reached, returns them to notify about together.
     */
    suspend fun processClosingSoonCheck(today: LocalDate): List<SectionType> {
        val now = clock.now()
        var readySections = emptyList<SectionType>()
        val updated =
            checkNotNull(
                dataStore.updateData { stored ->
                    val base = stored ?: AppState.initial(now)
                    val advanced = ProgressionEngine.advance(base, now)
                    if (!advanced.settings.notifyWindowClosingSoon) return@updateData advanced
                    val candidates = NotificationRules.sectionsReadyForClosingSoonNotification(advanced, now)
                    if (candidates.isEmpty()) return@updateData advanced

                    val bookkeeping = advanced.notificationBookkeeping
                    if (!NotificationRules.canSendClosingSoonNotification(bookkeeping, today)) {
                        // Over the daily cap: mark handled so this worker doesn't keep re-firing, but don't send.
                        return@updateData NotificationRules.markClosingSoonNotified(advanced, candidates)
                    }
                    readySections = candidates
                    NotificationRules.markClosingSoonNotified(advanced, candidates).copy(
                        notificationBookkeeping = NotificationRules.recordClosingSoonNotification(bookkeeping, today),
                    )
                },
            )
        rescheduler.reschedule(updated)
        return readySections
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
