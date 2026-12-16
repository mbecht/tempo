package com.example.tempo.domain

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Duration
import java.time.Instant
import java.time.LocalDate

class AppStateSerializationTest {
    @Test
    fun `app state round-trips through json without losing any field`() {
        val now = Instant.parse("2026-06-15T09:30:00Z")
        val appState =
            AppState(
                sections =
                    mapOf(
                        SectionType.STRENGTH to
                            SectionState(
                                level = 3,
                                dialSegments = 2,
                                streak = 7,
                                phase = Phase.WINDOW,
                                phaseStart = now,
                                phaseDuration = Duration.ofDays(3),
                                windowOpenedNotified = true,
                                closingSoonNotified = true,
                            ),
                        SectionType.CARDIO to
                            SectionState(
                                level = 1,
                                dialSegments = 0,
                                streak = 0,
                                phase = Phase.REST,
                                phaseStart = now.minus(Duration.ofHours(4)),
                                phaseDuration = Duration.ofDays(1),
                            ),
                        SectionType.FOCUS to SectionState.initial(now, Duration.ofDays(3)),
                    ),
                settings =
                    Settings(
                        recoveryDays = 2,
                        windowDays = 5,
                        notifyWindowOpen = true,
                        notifyWindowClosingSoon = false,
                        theme = ThemeOption.LIGHT,
                    ),
                notificationBookkeeping =
                    NotificationBookkeeping(
                        lastWindowOpenNotificationDate = LocalDate.of(2026, 6, 14),
                        closingSoonNotificationDate = LocalDate.of(2026, 6, 15),
                        closingSoonNotificationCount = 2,
                    ),
            )

        val json = Json.encodeToString(AppState.serializer(), appState)
        val decoded = Json.decodeFromString(AppState.serializer(), json)

        assertEquals(appState, decoded)
    }

    @Test
    fun `a null notification bookkeeping dates round-trip as null`() {
        val now = Instant.parse("2026-01-01T00:00:00Z")
        val appState = AppState.initial(now)

        val json = Json.encodeToString(AppState.serializer(), appState)
        val decoded = Json.decodeFromString(AppState.serializer(), json)

        assertEquals(appState, decoded)
        assertEquals(null, decoded.notificationBookkeeping.lastWindowOpenNotificationDate)
    }
}
