package com.example.tempo.domain

import java.time.Duration
import java.time.Instant
import java.time.LocalDate

/**
 * Pure rules for the two notification types (section 3.8). Nothing here
 * touches a real clock, WorkManager or Android notification APIs — callers
 * supply `now`/`today` and act on the sections these functions return.
 */
object NotificationRules {
    val CLOSING_SOON_THRESHOLD: Duration = Duration.ofHours(6)

    /** Sections whose closing-soon mark is due within this long of each other get one combined notification. */
    val CLOSING_SOON_COMBINE_WINDOW: Duration = Duration.ofMinutes(15)

    const val MAX_CLOSING_SOON_PER_DAY = 3

    // --- A. Workout window open ---

    /** Sections currently in an un-notified window (rule 3.8.A's "opened since the last open notification"). */
    fun sectionsReadyForOpenNotification(appState: AppState): List<SectionType> =
        SectionType.entries.filter { type ->
            val state = appState.sections.getValue(type)
            state.phase == Phase.WINDOW && !state.windowOpenedNotified
        }

    fun markOpenNotified(
        appState: AppState,
        sections: Collection<SectionType>,
    ): AppState =
        appState.copy(
            sections =
                appState.sections.mapValues { (type, state) ->
                    if (type in sections) state.copy(windowOpenedNotified = true) else state
                },
        )

    fun hasSentOpenNotificationToday(
        bookkeeping: NotificationBookkeeping,
        today: LocalDate,
    ): Boolean = bookkeeping.lastWindowOpenNotificationDate == today

    fun recordOpenNotification(
        bookkeeping: NotificationBookkeeping,
        today: LocalDate,
    ): NotificationBookkeeping = bookkeeping.copy(lastWindowOpenNotificationDate = today)

    // --- B. Window closing soon ---

    /** The instant [state] crosses the "6 hours left" mark; meaningless unless [state] is in [Phase.WINDOW]. */
    fun closingSoonTriggerAt(state: SectionState): Instant = state.phaseEnd.minus(CLOSING_SOON_THRESHOLD)

    /**
     * Whether a closing-soon work request should be scheduled for [state] right now. False once the mark has
     * already passed (rule 3.7: "not sent if the 6-hour mark had already passed when the toggle was turned on").
     */
    fun shouldScheduleClosingSoon(
        state: SectionState,
        now: Instant,
    ): Boolean = state.phase == Phase.WINDOW && !state.closingSoonNotified && closingSoonTriggerAt(state).isAfter(now)

    /**
     * Sections whose closing-soon mark is due now, or within [CLOSING_SOON_COMBINE_WINDOW] from now — the set a
     * worker firing at [now] should notify about together (rule 3.8.B's "combine ... within 15 minutes").
     */
    fun sectionsReadyForClosingSoonNotification(
        appState: AppState,
        now: Instant,
    ): List<SectionType> =
        SectionType.entries.filter { type ->
            val state = appState.sections.getValue(type)
            state.phase == Phase.WINDOW &&
                !state.closingSoonNotified &&
                !closingSoonTriggerAt(state).isAfter(now.plus(CLOSING_SOON_COMBINE_WINDOW))
        }

    fun markClosingSoonNotified(
        appState: AppState,
        sections: Collection<SectionType>,
    ): AppState =
        appState.copy(
            sections =
                appState.sections.mapValues { (type, state) ->
                    if (type in sections) state.copy(closingSoonNotified = true) else state
                },
        )

    fun canSendClosingSoonNotification(
        bookkeeping: NotificationBookkeeping,
        today: LocalDate,
    ): Boolean =
        bookkeeping.closingSoonNotificationDate != today ||
            bookkeeping.closingSoonNotificationCount < MAX_CLOSING_SOON_PER_DAY

    fun recordClosingSoonNotification(
        bookkeeping: NotificationBookkeeping,
        today: LocalDate,
    ): NotificationBookkeeping =
        if (bookkeeping.closingSoonNotificationDate == today) {
            bookkeeping.copy(closingSoonNotificationCount = bookkeeping.closingSoonNotificationCount + 1)
        } else {
            bookkeeping.copy(closingSoonNotificationDate = today, closingSoonNotificationCount = 1)
        }
}
