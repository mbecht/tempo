package com.example.tempo.domain

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Duration
import java.time.Instant

class ClockTest {
    @Test
    fun `fake clock advances by the given duration`() {
        val start = Instant.parse("2026-01-01T00:00:00Z")
        val clock = FakeClock(start)

        clock.advanceBy(Duration.ofDays(3))

        assertEquals(start.plus(Duration.ofDays(3)), clock.now())
    }

    @Test
    fun `fake clock can be set to an exact instant`() {
        val clock = FakeClock(Instant.parse("2026-01-01T00:00:00Z"))
        val target = Instant.parse("2026-06-15T09:00:00Z")

        clock.setTo(target)

        assertEquals(target, clock.now())
    }
}
