package com.example.tempo.domain

import kotlinx.serialization.Serializable
import java.time.Duration

/** A [Section]'s stable identity; see [Section.STRENGTH_ID] etc. and [Section.CUSTOM_ID]. */
typealias SectionId = String

/**
 * One workout section — Strength, Cardio, Focus, or (Phase 7.2) the user's
 * one allowed custom section — combining its identity/appearance with its
 * live progress ([state]). [windowDuration] and [restDuration] are set only
 * for a [SectionKind.CUSTOM] section; a built-in section always reads its
 * durations from [Settings] instead (see [ProgressionEngine.durationsFor]).
 */
@Serializable
data class Section(
    val id: SectionId,
    val kind: SectionKind,
    val name: String,
    val colorKey: SectionColorKey,
    val iconKey: SectionIconKey,
    @Serializable(with = DurationSerializer::class) val windowDuration: Duration? = null,
    @Serializable(with = DurationSerializer::class) val restDuration: Duration? = null,
    val closingReminderEnabled: Boolean = false,
    val state: SectionState,
) {
    init {
        when (kind) {
            SectionKind.BUILT_IN ->
                require(windowDuration == null && restDuration == null) {
                    "a built-in section reads its durations from Settings, not its own fields"
                }
            SectionKind.CUSTOM -> {
                requireNotNull(windowDuration) { "a custom section must have its own windowDuration" }
                requireNotNull(restDuration) { "a custom section must have its own restDuration" }
            }
        }
    }

    companion object {
        const val STRENGTH_ID: SectionId = "strength"
        const val CARDIO_ID: SectionId = "cardio"
        const val FOCUS_ID: SectionId = "focus"
        const val CUSTOM_ID: SectionId = "custom"

        fun builtIn(
            id: SectionId,
            name: String,
            colorKey: SectionColorKey,
            iconKey: SectionIconKey,
            state: SectionState,
        ): Section =
            Section(
                id = id,
                kind = SectionKind.BUILT_IN,
                name = name,
                colorKey = colorKey,
                iconKey = iconKey,
                state = state,
            )

        fun custom(
            name: String,
            colorKey: SectionColorKey,
            windowDuration: Duration,
            restDuration: Duration,
            closingReminderEnabled: Boolean = false,
            state: SectionState,
        ): Section =
            Section(
                id = CUSTOM_ID,
                kind = SectionKind.CUSTOM,
                name = name,
                colorKey = colorKey,
                iconKey = SectionIconKey.STAR,
                windowDuration = windowDuration,
                restDuration = restDuration,
                closingReminderEnabled = closingReminderEnabled,
                state = state,
            )
    }
}
