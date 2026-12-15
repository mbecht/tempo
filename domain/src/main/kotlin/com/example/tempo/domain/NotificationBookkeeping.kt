package com.example.tempo.domain

import kotlinx.serialization.Serializable
import java.time.LocalDate

/**
 * Tracks what notifications have already fired, so the Phase 6 scheduler can
 * enforce "at most 1 open notification per day" and "at most 3 closing-soon
 * notifications per day" (rule 3.8). Local calendar dates are used here
 * deliberately, since the caps are defined per local day — unlike
 * [SectionState]'s phase timing, which must stay in absolute [java.time.Instant] terms.
 */
@Serializable
data class NotificationBookkeeping(
    @Serializable(with = LocalDateSerializer::class) val lastWindowOpenNotificationDate: LocalDate? = null,
    @Serializable(with = LocalDateSerializer::class) val closingSoonNotificationDate: LocalDate? = null,
    val closingSoonNotificationCount: Int = 0,
) {
    init {
        require(closingSoonNotificationCount >= 0) {
            "closingSoonNotificationCount must not be negative, was $closingSoonNotificationCount"
        }
    }
}
