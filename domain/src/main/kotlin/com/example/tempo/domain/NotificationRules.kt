package com.example.tempo.domain

import java.time.Duration
import java.time.Instant
import java.time.LocalDate

/**
 * Pure rules for the three notification checks (section 3.8, extended by
 * Phase 7.2's custom closing reminder). Nothing here touches a real clock,
 * WorkManager or Android notification APIs — callers supply `now`/`today`
 * and act on the sections these functions return.
 */
object NotificationRules {
    val CLOSING_SOON_THRESHOLD: Duration = Duration.ofHours(6)

    /** Phase 7.2's custom section reminder: "30 minutes left," never combined with the 6-hour warning. */
    val CUSTOM_CLOSING_SOON_THRESHOLD: Duration = Duration.ofMinutes(30)

    /** Sections whose closing-soon mark is due within this long of each other get one combined notification. */
    val CLOSING_SOON_COMBINE_WINDOW: Duration = Duration.ofMinutes(15)

    /** Phase 7.2 replaces rule 3.8's cap of 3 with 4, shared across the built-in and custom closing checks. */
    const val MAX_CLOSING_SOON_PER_DAY = 4

    // --- A. Workout window open (every section, built-in or custom) ---

    /** Sections currently in an un-notified window (rule 3.8.A's "opened since the last open notification"). */
    fun sectionsReadyForOpenNotification(appState: AppState): List<Section> =
        appState.sections.filter { it.state.phase == Phase.WINDOW && !it.state.windowOpenedNotified }

    fun markOpenNotified(
        appState: AppState,
        ids: Collection<SectionId>,
    ): AppState =
        appState.copy(
            sections =
                appState.sections.map { section ->
                    if (section.id in ids) {
                        section.copy(
                            state = section.state.copy(windowOpenedNotified = true),
                        )
                    } else {
                        section
                    }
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

    // --- B. Window closing soon (built-in sections' 6-hour warning) ---

    /** The instant [state] crosses the "[threshold] left" mark; meaningless unless [state] is in [Phase.WINDOW]. */
    fun closingSoonTriggerAt(
        state: SectionState,
        threshold: Duration = CLOSING_SOON_THRESHOLD,
    ): Instant = state.phaseEnd.minus(threshold)

    /**
     * Whether a closing-soon work request should be scheduled for [state] right now. False once the mark has
     * already passed (rule 3.7: "not sent if the mark had already passed when the toggle was turned on").
     */
    fun shouldScheduleClosingSoon(
        state: SectionState,
        now: Instant,
        threshold: Duration = CLOSING_SOON_THRESHOLD,
    ): Boolean =
        state.phase == Phase.WINDOW && !state.closingSoonNotified && closingSoonTriggerAt(state, threshold).isAfter(now)

    /**
     * Built-in sections whose closing-soon mark is due now, or within [CLOSING_SOON_COMBINE_WINDOW] from now —
     * the set a worker firing at [now] should notify about together (rule 3.8.B's "combine ... within 15
     * minutes"). The custom section is never included here — see [customSectionReadyForClosingSoon].
     */
    fun sectionsReadyForClosingSoonNotification(
        appState: AppState,
        now: Instant,
    ): List<Section> =
        appState.sections.filter { section ->
            val combineDeadline = now.plus(CLOSING_SOON_COMBINE_WINDOW)
            section.kind == SectionKind.BUILT_IN &&
                section.state.phase == Phase.WINDOW &&
                !section.state.closingSoonNotified &&
                !closingSoonTriggerAt(section.state, CLOSING_SOON_THRESHOLD).isAfter(combineDeadline)
        }

    /**
     * The custom section, if its own 30-minute reminder (controlled only by its own toggle, never the global
     * "Window closing soon" setting) is due now. Never combined with the built-in 6-hour warnings.
     */
    fun customSectionReadyForClosingSoon(
        appState: AppState,
        now: Instant,
    ): Section? {
        val custom = appState.customSection() ?: return null
        if (!custom.closingReminderEnabled) return null
        if (custom.state.phase != Phase.WINDOW || custom.state.closingSoonNotified) return null
        return if (!closingSoonTriggerAt(custom.state, CUSTOM_CLOSING_SOON_THRESHOLD).isAfter(now)) custom else null
    }

    fun markClosingSoonNotified(
        appState: AppState,
        ids: Collection<SectionId>,
    ): AppState =
        appState.copy(
            sections =
                appState.sections.map { section ->
                    if (section.id in ids) {
                        section.copy(
                            state = section.state.copy(closingSoonNotified = true),
                        )
                    } else {
                        section
                    }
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
