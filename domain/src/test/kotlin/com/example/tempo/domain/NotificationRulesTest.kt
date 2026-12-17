package com.example.tempo.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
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

    private fun appStateOf(
        strength: SectionState = restState(),
        cardio: SectionState = restState(),
        focus: SectionState = restState(),
    ): AppState =
        AppState(
            sections =
                listOf(
                    Section.builtIn(
                        Section.STRENGTH_ID,
                        "Strength",
                        SectionColorKey.STRENGTH,
                        SectionIconKey.HEART,
                        strength,
                    ),
                    Section.builtIn(Section.CARDIO_ID, "Cardio", SectionColorKey.CARDIO, SectionIconKey.BOLT, cardio),
                    Section.builtIn(Section.FOCUS_ID, "Focus", SectionColorKey.FOCUS, SectionIconKey.EYE, focus),
                ),
        )

    private fun withCustom(
        appState: AppState,
        state: SectionState,
        closingReminderEnabled: Boolean = false,
        windowDuration: Duration = Duration.ofHours(1),
        restDuration: Duration = Duration.ofHours(1),
    ): AppState =
        appState.withCustomSection(
            Section.custom(
                name = "Yoga Flow",
                colorKey = SectionColorKey.AMBER,
                windowDuration = windowDuration,
                restDuration = restDuration,
                closingReminderEnabled = closingReminderEnabled,
                state = state,
            ),
        )

    // --- A. Workout window open ---

    @Test
    fun `sections in an un-notified window are ready for the open notification`() {
        val appState =
            appStateOf(
                strength = windowState(windowOpenedNotified = false),
                cardio = windowState(windowOpenedNotified = true),
                focus = restState(),
            )

        assertEquals(
            listOf(Section.STRENGTH_ID),
            NotificationRules.sectionsReadyForOpenNotification(appState).map { it.id },
        )
    }

    @Test
    fun `the custom section is included in the open notification check`() {
        val appState = withCustom(appStateOf(), state = windowState())

        val ready = NotificationRules.sectionsReadyForOpenNotification(appState)

        assertTrue(ready.any { it.id == Section.CUSTOM_ID })
    }

    @Test
    fun `marking open notified only changes the given sections`() {
        val appState = appStateOf(strength = windowState(), cardio = windowState())

        val marked = NotificationRules.markOpenNotified(appState, listOf(Section.STRENGTH_ID))

        assertTrue(marked.section(Section.STRENGTH_ID).state.windowOpenedNotified)
        assertFalse(marked.section(Section.CARDIO_ID).state.windowOpenedNotified)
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

    // --- B. Window closing soon (built-in 6-hour warning) ---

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

        val appState = appStateOf(strength = dueNow, cardio = dueInTenMinutes, focus = dueInTwentyMinutes)

        assertEquals(
            listOf(Section.STRENGTH_ID, Section.CARDIO_ID),
            NotificationRules.sectionsReadyForClosingSoonNotification(appState, now).map { it.id },
        )

        val alreadyHandled =
            windowState(phaseStart = now, phaseDuration = Duration.ofHours(6), closingSoonNotified = true)
        val withOneAlreadyHandled =
            appState.withSection(
                appState.section(Section.STRENGTH_ID).copy(state = alreadyHandled),
            )
        assertEquals(
            listOf(Section.CARDIO_ID),
            NotificationRules.sectionsReadyForClosingSoonNotification(withOneAlreadyHandled, now).map { it.id },
        )
    }

    @Test
    fun `the custom section is never included in the built-in 6-hour grouping`() {
        val appState =
            withCustom(
                appStateOf(),
                state = windowState(phaseDuration = Duration.ofHours(6)),
                windowDuration = Duration.ofHours(6),
            )

        val ready = NotificationRules.sectionsReadyForClosingSoonNotification(appState, now)

        assertTrue(ready.none { it.id == Section.CUSTOM_ID })
    }

    @Test
    fun `marking closing-soon notified only changes the given sections`() {
        val appState = appStateOf(strength = windowState(), cardio = windowState())

        val marked = NotificationRules.markClosingSoonNotified(appState, listOf(Section.CARDIO_ID))

        assertFalse(marked.section(Section.STRENGTH_ID).state.closingSoonNotified)
        assertTrue(marked.section(Section.CARDIO_ID).state.closingSoonNotified)
    }

    @Test
    fun `closing-soon notifications are capped at 4 per local day`() {
        val today = LocalDate.of(2026, 1, 1)
        var bookkeeping = NotificationBookkeeping()
        assertTrue(NotificationRules.canSendClosingSoonNotification(bookkeeping, today))

        repeat(4) {
            assertTrue(NotificationRules.canSendClosingSoonNotification(bookkeeping, today))
            bookkeeping = NotificationRules.recordClosingSoonNotification(bookkeeping, today)
        }

        assertEquals(4, bookkeeping.closingSoonNotificationCount)
        assertFalse(NotificationRules.canSendClosingSoonNotification(bookkeeping, today))
    }

    @Test
    fun `the closing-soon cap resets on a new local day`() {
        val today = LocalDate.of(2026, 1, 1)
        val tomorrow = today.plusDays(1)
        var bookkeeping = NotificationBookkeeping()
        repeat(4) { bookkeeping = NotificationRules.recordClosingSoonNotification(bookkeeping, today) }

        assertFalse(NotificationRules.canSendClosingSoonNotification(bookkeeping, today))
        assertTrue(NotificationRules.canSendClosingSoonNotification(bookkeeping, tomorrow))

        val recordedTomorrow = NotificationRules.recordClosingSoonNotification(bookkeeping, tomorrow)
        assertEquals(1, recordedTomorrow.closingSoonNotificationCount)
        assertEquals(tomorrow, recordedTomorrow.closingSoonNotificationDate)
    }

    // --- Phase 7.2: the custom section's own 30-minute closing reminder ---

    @Test
    fun `the custom section is ready for its 30-minute reminder only when its own toggle is on`() {
        val dueState = windowState(phaseStart = now, phaseDuration = Duration.ofMinutes(30))
        val withToggleOff = withCustom(appStateOf(), state = dueState, closingReminderEnabled = false)
        val withToggleOn = withCustom(appStateOf(), state = dueState, closingReminderEnabled = true)

        assertNull(NotificationRules.customSectionReadyForClosingSoon(withToggleOff, now))
        assertEquals(Section.CUSTOM_ID, NotificationRules.customSectionReadyForClosingSoon(withToggleOn, now)?.id)
    }

    @Test
    fun `the global closing-soon setting does not affect the custom section's own reminder`() {
        val dueState = windowState(phaseStart = now, phaseDuration = Duration.ofMinutes(30))
        val appState =
            withCustom(appStateOf(), state = dueState, closingReminderEnabled = true)
                .copy(settings = Settings(notifyWindowClosingSoon = false))

        assertEquals(Section.CUSTOM_ID, NotificationRules.customSectionReadyForClosingSoon(appState, now)?.id)
    }

    @Test
    fun `the custom reminder is not scheduled once its mark has already passed when the toggle is turned on`() {
        // Rule 3.7/7.2: "not sent if the mark had already passed when the toggle was turned on" governs
        // whether a work request gets scheduled at all, via shouldScheduleClosingSoon with the 30-minute
        // threshold — not whether an already-scheduled worker should fire once it reaches that instant.
        val alreadyPassed = windowState(phaseStart = now, phaseDuration = Duration.ofMinutes(29))

        assertFalse(
            NotificationRules.shouldScheduleClosingSoon(
                alreadyPassed,
                now,
                NotificationRules.CUSTOM_CLOSING_SOON_THRESHOLD,
            ),
        )
    }

    @Test
    fun `the custom section is ready once its 30-minute mark is reached`() {
        val dueState = windowState(phaseStart = now, phaseDuration = Duration.ofMinutes(30))
        val appState = withCustom(appStateOf(), state = dueState, closingReminderEnabled = true)

        assertEquals(Section.CUSTOM_ID, NotificationRules.customSectionReadyForClosingSoon(appState, now)?.id)
    }

    @Test
    fun `the custom reminder is not sent once it has already been notified or the workout is complete`() {
        val notified =
            windowState(phaseStart = now, phaseDuration = Duration.ofMinutes(30), closingSoonNotified = true)
        val resting = restState()

        assertNull(
            NotificationRules.customSectionReadyForClosingSoon(
                withCustom(appStateOf(), state = notified, closingReminderEnabled = true),
                now,
            ),
        )
        assertNull(
            NotificationRules.customSectionReadyForClosingSoon(
                withCustom(appStateOf(), state = resting, closingReminderEnabled = true),
                now,
            ),
        )
    }

    @Test
    fun `there is nothing to remind about when there is no custom section`() {
        assertNull(NotificationRules.customSectionReadyForClosingSoon(appStateOf(), now))
    }
}
