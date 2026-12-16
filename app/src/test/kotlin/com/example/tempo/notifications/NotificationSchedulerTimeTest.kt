package com.example.tempo.notifications

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Duration
import java.time.Instant
import java.time.ZoneId

/**
 * Covers [NotificationScheduler]'s "next 9am local" math in isolation from WorkManager, so it can run as a
 * plain JUnit test. The enqueue/cancel behavior that uses this value is covered by
 * [com.example.tempo.notifications.NotificationSchedulerInstrumentedTest] under androidTest.
 */
class NotificationSchedulerTimeTest {
    private val zone = ZoneId.of("America/New_York")

    @Test
    fun `before 9am today schedules later today`() {
        val sixAm = Instant.parse("2026-06-15T10:00:00Z") // 6:00 AM America/New_York
        val delay = NotificationScheduler.durationUntilNextDailyCheck(sixAm, zone)

        assertEquals(Duration.ofHours(3), delay)
    }

    @Test
    fun `after 9am today schedules 9am tomorrow`() {
        val tenAm = Instant.parse("2026-06-15T14:00:00Z") // 10:00 AM America/New_York
        val delay = NotificationScheduler.durationUntilNextDailyCheck(tenAm, zone)

        assertEquals(Duration.ofHours(23), delay)
    }

    @Test
    fun `exactly 9am schedules tomorrow, not immediately`() {
        val nineAm = Instant.parse("2026-06-15T13:00:00Z") // 9:00 AM America/New_York
        val delay = NotificationScheduler.durationUntilNextDailyCheck(nineAm, zone)

        assertEquals(Duration.ofDays(1), delay)
    }
}
