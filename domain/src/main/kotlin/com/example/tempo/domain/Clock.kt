package com.example.tempo.domain

import java.time.Instant

/**
 * Abstraction over "now" so domain and ViewModel logic can be driven by a
 * [FakeClock] in tests instead of depending on real wall-clock time.
 */
fun interface Clock {
    fun now(): Instant
}

class SystemClock : Clock {
    override fun now(): Instant = Instant.now()
}

/**
 * Test clock. Starts at [initial] and only moves when advanced explicitly,
 * so tests can assert behavior at exact instants (including across DST
 * changes, by picking an [initial] zoned time and advancing in [java.time.Duration] steps).
 */
class FakeClock(private var instant: Instant) : Clock {
    override fun now(): Instant = instant

    fun advanceBy(duration: java.time.Duration) {
        instant = instant.plus(duration)
    }

    fun setTo(newInstant: Instant) {
        instant = newInstant
    }
}
