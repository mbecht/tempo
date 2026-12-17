package com.example.tempo.data

import com.example.tempo.domain.AppState
import com.example.tempo.domain.Phase
import com.example.tempo.domain.Section
import com.example.tempo.domain.SectionColorKey
import com.example.tempo.domain.SectionIconKey
import com.example.tempo.domain.SectionKind
import com.example.tempo.domain.SectionState
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.time.Instant

/**
 * A freshly-written [AppState] always has `schemaVersion == AppState.CURRENT_SCHEMA_VERSION`,
 * which kotlinx.serialization would otherwise omit from the JSON as "just the default value" —
 * then readFrom's version check sees no schemaVersion key, assumes pre-7.2 legacy data, and
 * fails to decode it (sections is a list, not the legacy map). These tests pin down the
 * write-then-read round trip that regresses if `encodeDefaults` is ever turned back off.
 */
class AppStateSerializerTest {
    private val now = Instant.parse("2026-01-01T00:00:00Z")

    private suspend fun roundTrip(state: AppState): AppState? {
        val bytes = ByteArrayOutputStream()
        AppStateSerializer.writeTo(state, bytes)
        return AppStateSerializer.readFrom(ByteArrayInputStream(bytes.toByteArray()))
    }

    @Test
    fun `a freshly initialized state round-trips without being mistaken for legacy data`() =
        runTest {
            val state = AppState.initial(now)

            val decoded = roundTrip(state)

            assertEquals(state, decoded)
        }

    @Test
    fun `a state with a custom section round-trips correctly`() =
        runTest {
            val custom =
                Section.custom(
                    name = "Yoga",
                    colorKey = SectionColorKey.AMBER,
                    windowDuration = java.time.Duration.ofDays(1),
                    restDuration = java.time.Duration.ofDays(1),
                    closingReminderEnabled = true,
                    state = SectionState.initial(now, java.time.Duration.ofDays(1)),
                )
            val state = AppState.initial(now).withCustomSection(custom)

            val decoded = roundTrip(state)

            assertEquals(state, decoded)
        }

    @Test
    fun `legacy pre-7-point-2 data without a schemaVersion still migrates`() =
        runTest {
            val legacyJson =
                """
                {
                  "sections": {
                    "STRENGTH": {
                      "level": 2, "dialSegments": 1, "streak": 3, "phase": "WINDOW",
                      "phaseStart": "$now", "phaseDuration": 259200
                    },
                    "CARDIO": {
                      "level": 1, "dialSegments": 0, "streak": 0, "phase": "REST",
                      "phaseStart": "$now", "phaseDuration": 86400
                    },
                    "FOCUS": {
                      "level": 1, "dialSegments": 0, "streak": 0, "phase": "WINDOW",
                      "phaseStart": "$now", "phaseDuration": 259200
                    }
                  },
                  "settings": {
                    "windowDays": 3, "recoveryDays": 1,
                    "notifyWindowOpen": true, "notifyWindowClosingSoon": true
                  },
                  "notificationBookkeeping": {}
                }
                """.trimIndent()

            val decoded = AppStateSerializer.readFrom(ByteArrayInputStream(legacyJson.toByteArray()))

            assertEquals(3, decoded?.sections?.size)
            assertEquals(2, decoded?.section(Section.STRENGTH_ID)?.state?.level)
            assertEquals(Phase.WINDOW, decoded?.section(Section.STRENGTH_ID)?.state?.phase)
            assertEquals(SectionKind.BUILT_IN, decoded?.section(Section.STRENGTH_ID)?.kind)
            assertEquals(SectionIconKey.HEART, decoded?.section(Section.STRENGTH_ID)?.iconKey)
        }
}
