package com.example.tempo.domain

import kotlinx.serialization.Serializable
import java.time.Duration
import java.time.Instant

/**
 * [sections] replaces a fixed per-type map (Phase 7.2's "Data and engine
 * changes"): the three built-ins are always present, plus at most one
 * [SectionKind.CUSTOM] section. List order is render order — the custom
 * section, when present, sits first (above Strength, per section 4.1/7.2).
 */
@Serializable
data class AppState(
    val sections: List<Section>,
    val settings: Settings = Settings(),
    val notificationBookkeeping: NotificationBookkeeping = NotificationBookkeeping(),
    val schemaVersion: Int = CURRENT_SCHEMA_VERSION,
) {
    init {
        val ids = sections.map { it.id }
        require(ids.toSet().size == ids.size) { "section ids must be unique, was $ids" }
        require(sections.count { it.kind == SectionKind.CUSTOM } <= 1) {
            "at most one custom section is allowed, was ${sections.count { it.kind == SectionKind.CUSTOM }}"
        }
        val builtInIds = sections.filter { it.kind == SectionKind.BUILT_IN }.map { it.id }.toSet()
        require(builtInIds == BUILT_IN_IDS) {
            "sections must contain exactly the three built-in sections, was $builtInIds"
        }
    }

    fun section(id: SectionId): Section = sections.first { it.id == id }

    fun sectionOrNull(id: SectionId): Section? = sections.firstOrNull { it.id == id }

    fun customSection(): Section? = sections.firstOrNull { it.kind == SectionKind.CUSTOM }

    fun withSection(updated: Section): AppState =
        copy(
            sections = sections.map { if (it.id == updated.id) updated else it },
        )

    /** Adds [section] above Strength (rule: the custom section sits above Strength). */
    fun withCustomSection(section: Section): AppState {
        check(section.kind == SectionKind.CUSTOM) { "withCustomSection requires a CUSTOM section" }
        check(customSection() == null) { "a custom section already exists" }
        return copy(sections = listOf(section) + sections)
    }

    fun withoutCustomSection(): AppState = copy(sections = sections.filterNot { it.kind == SectionKind.CUSTOM })

    companion object {
        const val CURRENT_SCHEMA_VERSION = 2
        private val BUILT_IN_IDS = setOf(Section.STRENGTH_ID, Section.CARDIO_ID, Section.FOCUS_ID)

        /** First-launch state: all built-in sections start in WINDOW, Level 1, dial 0/3, streak 0 (rule 3.1). */
        fun initial(
            now: Instant,
            settings: Settings = Settings(),
        ): AppState {
            val windowDuration = Duration.ofDays(settings.windowDays.toLong())
            val initialState = SectionState.initial(now, windowDuration)
            return AppState(
                sections =
                    listOf(
                        Section.builtIn(
                            Section.STRENGTH_ID,
                            "Strength",
                            SectionColorKey.STRENGTH,
                            SectionIconKey.HEART,
                            initialState,
                        ),
                        Section.builtIn(
                            Section.CARDIO_ID,
                            "Cardio",
                            SectionColorKey.CARDIO,
                            SectionIconKey.BOLT,
                            initialState,
                        ),
                        Section.builtIn(
                            Section.FOCUS_ID,
                            "Focus",
                            SectionColorKey.FOCUS,
                            SectionIconKey.EYE,
                            initialState,
                        ),
                    ),
                settings = settings,
            )
        }
    }
}
