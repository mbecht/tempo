package com.example.tempo.notifications

import com.example.tempo.domain.Section

/** "Strength", "Strength and Cardio", or "Strength, Cardio and Focus". */
internal fun joinSectionNames(sections: List<Section>): String {
    val names = sections.map { it.name }
    return when (names.size) {
        0 -> ""
        1 -> names[0]
        else -> names.dropLast(1).joinToString(", ") + " and " + names.last()
    }
}

/** Rule 3.8.A's combined "ready for a workout" message, e.g. "Cardio and Focus are ready for a workout." */
internal fun windowOpenMessage(sections: List<Section>): String {
    val verb = if (sections.size == 1) "is" else "are"
    return "${joinSectionNames(sections)} $verb ready for a workout."
}

/** Rule 3.8.B's "N hours left" message, e.g. "Strength: 6 hours left in your workout window." */
internal fun closingSoonMessage(sections: List<Section>): String =
    "${joinSectionNames(sections)}: 6 hours left in your workout window."

/** Phase 7.2's custom reminder, e.g. "Yoga Flow: 30 minutes left in your workout window." */
internal fun customClosingSoonMessage(section: Section): String =
    "${section.name}: 30 minutes left in your workout window."
