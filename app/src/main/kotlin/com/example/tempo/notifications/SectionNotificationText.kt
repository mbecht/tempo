package com.example.tempo.notifications

import com.example.tempo.domain.SectionType
import com.example.tempo.ui.home.displayName

/** "Strength", "Strength and Cardio", or "Strength, Cardio and Focus". */
internal fun joinSectionNames(sections: List<SectionType>): String {
    val names = sections.map { it.displayName() }
    return when (names.size) {
        0 -> ""
        1 -> names[0]
        else -> names.dropLast(1).joinToString(", ") + " and " + names.last()
    }
}

/** Rule 3.8.A's combined "ready for a workout" message, e.g. "Cardio and Focus are ready for a workout." */
internal fun windowOpenMessage(sections: List<SectionType>): String {
    val verb = if (sections.size == 1) "is" else "are"
    return "${joinSectionNames(sections)} $verb ready for a workout."
}

/** Rule 3.8.B's "N hours left" message, e.g. "Strength: 6 hours left in your workout window." */
internal fun closingSoonMessage(sections: List<SectionType>): String =
    "${joinSectionNames(sections)}: 6 hours left in your workout window."
