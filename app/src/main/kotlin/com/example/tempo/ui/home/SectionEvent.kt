package com.example.tempo.ui.home

/** Section 7's "announce level-ups and misses": one noteworthy change to a section. */
sealed interface SectionEvent {
    val name: String

    data class LeveledUp(override val name: String, val newLevel: Int) : SectionEvent

    data class Missed(override val name: String) : SectionEvent
}

fun SectionEvent.announcement(): String =
    when (this) {
        is SectionEvent.LeveledUp -> "$name leveled up to Level $newLevel"
        is SectionEvent.Missed -> "$name missed its workout window"
    }
