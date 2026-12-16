package com.example.tempo.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Duration
import java.time.Instant
import java.time.LocalDate

class NotificationRulesTest {
    private val now = Instant.parse("2026-01-01T00:00:00Z")

    private fun windowState(
        phaseStart: Instant = now,
        phaseDuration: Duration = Duration.ofDays(3),
        windowOpenedNotified: Boolean = false,
        closingSoonNotified: Boolean = false,
    ) = SectionState(
        level = 1,
        dialSegments = 0,
        streak = 0,
        phase = Phase.WINDOW,
        phaseStart = phaseStart,
        phaseDuration = phaseDuration,
        windowOpenedNotified = windowOpenedNotified,
        closingSoonNotified = closingSoonNotified,
    )

    private fun restState(phaseStart: Instant = now) =
        SectionState(
            level = 1,
            dialSegments = 0,
            streak = 0,
            phase = Phase.REST,
            phaseStart = phaseStart,
            phaseDuration = Duration.ofDays(1),
        )

    private fun appStateOf(vararg sections: Pair<SectionType, SectionState>): AppState =
        AppState(sections = SectionType.entries.associateWith { restState() } + sections)

    // --- A. Workout window open ---

    @Test
    fun `sections in an un-notified window are ready for the open notification`() {
        val appState =
            appStateOf(
                SectionType.STRENGTH to windowState(windowOpenedNotified = false),
                SectionType.CARDIO to windowState(windowOpenedNotified = true),
                SectionType.FOCUS to restState(),
            )

        assertEquals(listOf(SectionType.STRENGTH), NotificationRules.sectionsReadyForOpenNotification(appState))
    }

    @Test
    fun `marking open notified only changes the given sections`() {
        val appState =
            appStateOf(
                SectionType.STRENGTH to windowState(),
                SectionType.CARDIO to windowState(),
            )

        val marked = NotificationRules.markOpenNotified(appState, listOf(SectionType.STRENGTH))

        assertTrue(marked.sections.getValue(SectionType.STRENGTH).windowOpenedNotified)
        assertFalse(marked.sections.getValue(SectionType.CARDIO).windowOpenedNotified)
    }

    @Test
    fun `open notification can only be sent once per local day`() {
        val today = LocalDate.of(2026, 1, 1)
        val fresh = NotificationBookkeeping()
        assertFalse(NotificationRules.hasSentOpenNotificationToday(fresh, today))

        val recorded = NotificationRules.recordOpenNotification(fresh, today)
        assertTrue(NotificationRules.hasSentOpenNotificationToday(recorded, today))
        assertFalse(NotificationRules.hasSentOpenNotificationToday(recorded, today.plusDays(1)))
    }

    // --- B. Window closing soon ---

    @Test
    fun `a section should be scheduled only while its closing-soon mark is still in the future`() {
        val sixHoursLeft = windowState(phaseStart = now, phaseDuration = Duration.ofHours(6).plusMinutes(1))
        val markPassed = windowState(phaseStart = now, phaseDuration = Duration.ofHours(5))
        val alreadyNotified =
            windowState(
                phaseStart = now,
                phaseDuration = Duration.ofHours(6).plusMinutes(1),
                closingSoonNotified = true,
            )

        assertTrue(NotificationRules.shouldScheduleClosingSoon(sixHoursLeft, now))
        assertFalse(NotificationRules.shouldScheduleClosingSoon(markPassed, now))
        assertFalse(NotificationRules.shouldScheduleClosingSoon(alreadyNotified, now))
    }

    @Test
    fun `a rest phase is never ready to schedule closing-soon`() {
        assertFalse(NotificationRules.shouldScheduleClosingSoon(restState(), now))
    }

    @Test
    fun `sections due now or within the combine window are grouped together`() {
        val dueNow = windowState(phaseStart = now, phaseDuration = Duration.ofHours(6))
        val dueInTenMinutes = windowState(phaseStart = now, phaseDuration = Duration.ofHours(6).plusMinutes(10))
        val dueInTwentyMinutes = windowState(phaseStart = now, phaseDuration = Duration.ofHours(6).plusMinutes(20))
        val alreadyHandled =
            windowState(phaseStart = now, phaseDuration = Duration.ofHours(6), closingSoonNotified = true)

        val appState =
            AppState(
                sections =
                    mapOf(
                        SectionType.STRENGTH to dueNow,
                        SectionType.CARDIO to dueInTenMinutes,
                        SectionType.FOCUS to dueInTwentyMinutes,
                    ),
            )

        assertEquals(
            listOf(SectionType.STRENGTH, SectionType.CARDIO),
            NotificationRules.sectionsReadyForClosingSoonNotification(appState, now),
        )

        val withOneAlreadyHandled =
            appState.copy(sections = appState.sections + (SectionType.STRENGTH to alreadyHandled))
        assertEquals(
            listOf(SectionType.CARDIO),
            NotificationRules.sectionsReadyForClosingSoonNotification(withOneAlreadyHandled, now),
        )
    }

    @Test
    fun `marking closing-soon notified only changes the given sections`() {
        val appState =
            appStateOf(
                SectionType.STRENGTH to windowState(),
                SectionType.CARDIO to windowState(),
            )

        val marked = NotificationRules.markClosingSoonNotified(appState, listOf(SectionType.CARDIO))

        assertFalse(marked.sections.getValue(SectionType.STRENGTH).closingSoonNotified)
        assertTrue(marked.sections.getValue(SectionType.CARDIO).closingSoonNotified)
    }

    @Test
    fun `closing-soon notifications are capped at 3 per local day`() {
        val today = LocalDate.of(2026, 1, 1)
        var bookkeeping = NotificationBookkeeping()
        assertTrue(NotificationRules.canSendClosingSoonNotification(bookkeeping, today))

        repeat(3) {
            assertTrue(NotificationRules.canSendClosingSoonNotification(bookkeeping, today))
            bookkeeping = NotificationRules.recordClosingSoonNotification(bookkeeping, today)
        }

        assertEquals(3, bookkeeping.closingSoonNotificationCount)
        assertFalse(NotificationRules.canSendClosingSoonNotification(bookkeeping, today))
    }

    @Test
    fun `the closing-soon cap resets on a new local day`() {
        val today = LocalDate.of(2026, 1, 1)
        val tomorrow = today.plusDays(1)
        var bookkeeping = NotificationBookkeeping()
        repeat(3) { bookkeeping = NotificationRules.recordClosingSoonNotification(bookkeeping, today) }

        assertFalse(NotificationRules.canSendClosingSoonNotification(bookkeeping, today))
        assertTrue(NotificationRules.canSendClosingSoonNotification(bookkeeping, tomorrow))

        val recordedTomorrow = NotificationRules.recordClosingSoonNotification(bookkeeping, tomorrow)
        assertEquals(1, recordedTomorrow.closingSoonNotificationCount)
        assertEquals(tomorrow, recordedTomorrow.closingSoonNotificationDate)
    }
}
