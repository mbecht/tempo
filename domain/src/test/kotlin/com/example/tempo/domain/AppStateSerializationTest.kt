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
                    listOf(
                        Section.builtIn(
                            Section.STRENGTH_ID,
                            "Strength",
                            SectionColorKey.STRENGTH,
                            SectionIconKey.HEART,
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
                        ),
                        Section.builtIn(
                            Section.CARDIO_ID,
                            "Cardio",
                            SectionColorKey.CARDIO,
                            SectionIconKey.BOLT,
                            SectionState(
                                level = 1,
                                dialSegments = 0,
                                streak = 0,
                                phase = Phase.REST,
                                phaseStart = now.minus(Duration.ofHours(4)),
                                phaseDuration = Duration.ofDays(1),
                            ),
                        ),
                        Section.builtIn(
                            Section.FOCUS_ID,
                            "Focus",
                            SectionColorKey.FOCUS,
                            SectionIconKey.EYE,
                            SectionState.initial(now, Duration.ofDays(3)),
                        ),
                        Section.custom(
                            name = "Yoga Flow",
                            colorKey = SectionColorKey.AMBER,
                            windowDuration = Duration.ofHours(4),
                            restDuration = Duration.ofHours(2),
                            closingReminderEnabled = true,
                            state = SectionState.initial(now, Duration.ofHours(4)),
                        ),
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

    @Test
    fun `a schema version 1 app state migrates to the current section-list shape`() {
        val now = Instant.parse("2026-01-01T00:00:00Z")
        val legacy =
            LegacyAppStateV1(
                sections =
                    mapOf(
                        LegacySectionType.STRENGTH to
                            SectionState(
                                level = 3,
                                dialSegments = 2,
                                streak = 7,
                                phase = Phase.WINDOW,
                                phaseStart = now,
                                phaseDuration = Duration.ofDays(3),
                            ),
                        LegacySectionType.CARDIO to SectionState.initial(now, Duration.ofDays(3)),
                        LegacySectionType.FOCUS to SectionState.initial(now, Duration.ofDays(3)),
                    ),
                settings = Settings(recoveryDays = 2, windowDays = 5),
            )

        val migrated = AppStateMigration.fromLegacyV1(legacy)

        assertEquals(3, migrated.sections.size)
        assertEquals(null, migrated.customSection())
        assertEquals(3, migrated.section(Section.STRENGTH_ID).state.level)
        assertEquals(2, migrated.section(Section.STRENGTH_ID).state.dialSegments)
        assertEquals(Settings(recoveryDays = 2, windowDays = 5), migrated.settings)
        assertEquals(AppState.CURRENT_SCHEMA_VERSION, migrated.schemaVersion)
    }

    @Test
    fun `decodeLegacyV1 parses a raw json object missing the newer fields`() {
        val now = Instant.parse("2026-01-01T00:00:00Z")
        val json = Json { ignoreUnknownKeys = true }
        val raw =
            """
            {
              "sections": {
                "STRENGTH": {"level":2,"dialSegments":1,"streak":3,"phase":"WINDOW","phaseStart":"$now","phaseDuration":259200},
                "CARDIO": {"level":1,"dialSegments":0,"streak":0,"phase":"WINDOW","phaseStart":"$now","phaseDuration":259200},
                "FOCUS": {"level":1,"dialSegments":0,"streak":0,"phase":"WINDOW","phaseStart":"$now","phaseDuration":259200}
              }
            }
            """.trimIndent()

        val migrated =
            AppStateMigration.decodeLegacyV1(
                json,
                json.parseToJsonElement(raw).let {
                    it as kotlinx.serialization.json.JsonObject
                },
            )

        assertEquals(2, migrated.section(Section.STRENGTH_ID).state.level)
        assertEquals(3, migrated.sections.size)
    }
}
