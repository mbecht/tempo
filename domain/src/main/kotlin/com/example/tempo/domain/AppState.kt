package com.example.tempo.domain

import kotlinx.serialization.Serializable
import java.time.Duration
import java.time.Instant

@Serializable
data class AppState(
    val sections: Map<SectionType, SectionState>,
    val settings: Settings = Settings(),
    val notificationBookkeeping: NotificationBookkeeping = NotificationBookkeeping(),
) {
    init {
        require(sections.keys == SectionType.entries.toSet()) {
            "sections must contain exactly one entry per SectionType, was ${sections.keys}"
        }
    }

    companion object {
        /** First-launch state: all sections start in WINDOW, Level 1, dial 0/3, streak 0 (rule 3.1). */
        fun initial(
            now: Instant,
            settings: Settings = Settings(),
        ): AppState {
            val windowDuration = Duration.ofDays(settings.windowDays.toLong())
            val initialSection = SectionState.initial(now, windowDuration)
            return AppState(
                sections = SectionType.entries.associateWith { initialSection },
                settings = settings,
            )
        }
    }
}
