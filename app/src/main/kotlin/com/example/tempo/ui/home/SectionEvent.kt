package com.example.tempo.ui.home

import com.example.tempo.domain.SectionType

/** Section 7's "announce level-ups and misses": one noteworthy change to a section. */
sealed interface SectionEvent {
    val type: SectionType

    data class LeveledUp(override val type: SectionType, val newLevel: Int) : SectionEvent

    data class Missed(override val type: SectionType) : SectionEvent
}

fun SectionEvent.announcement(): String =
    when (this) {
        is SectionEvent.LeveledUp -> "${type.displayName()} leveled up to Level $newLevel"
        is SectionEvent.Missed -> "${type.displayName()} missed its workout window"
    }
