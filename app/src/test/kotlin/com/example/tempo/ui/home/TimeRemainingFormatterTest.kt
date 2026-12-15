package com.example.tempo.ui.home

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Duration

class TimeRemainingFormatterTest {
    @Test
    fun `days and hours format when a day or more remains`() {
        assertEquals("2d 4h left", formatWindowRemaining(Duration.ofDays(2).plusHours(4)))
        assertEquals("1d 0h left", formatWindowRemaining(Duration.ofDays(1)))
    }

    @Test
    fun `whole hours format when under a day but an hour or more remains`() {
        assertEquals("18h left", formatWindowRemaining(Duration.ofHours(18).plusMinutes(45)))
        assertEquals("1h left", formatWindowRemaining(Duration.ofHours(1)))
    }

    @Test
    fun `minutes format when under an hour remains`() {
        assertEquals("45m left", formatWindowRemaining(Duration.ofMinutes(45)))
        assertEquals("0m left", formatWindowRemaining(Duration.ofSeconds(30)))
    }

    @Test
    fun `negative remaining duration clamps to zero instead of going negative`() {
        assertEquals("0m left", formatWindowRemaining(Duration.ofMinutes(-5)))
    }

    @Test
    fun `next window in uses the same magnitude formatting`() {
        assertEquals("Next window in 18h", formatNextWindowIn(Duration.ofHours(18)))
        assertEquals("Next window in 1d 0h", formatNextWindowIn(Duration.ofDays(1)))
    }
}
