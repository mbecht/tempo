package com.example.tempo.domain

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject

/** Schema version 1's fixed three-section map, before Phase 7.2 replaced it with a [Section] list. */
@Serializable
enum class LegacySectionType {
    STRENGTH,
    CARDIO,
    FOCUS,
}

/** Schema version 1's [AppState] shape (Phase 2 through Phase 7.1), kept only for migration. */
@Serializable
data class LegacyAppStateV1(
    val sections: Map<LegacySectionType, SectionState>,
    val settings: Settings = Settings(),
    val notificationBookkeeping: NotificationBookkeeping = NotificationBookkeeping(),
)

/**
 * Migrates a persisted schema version 1 [AppState] into the current schema
 * (version [AppState.CURRENT_SCHEMA_VERSION]), so existing installs keep
 * their progress after Phase 7.2's data model change.
 */
object AppStateMigration {
    fun fromLegacyV1(legacy: LegacyAppStateV1): AppState {
        fun builtIn(
            type: LegacySectionType,
            id: SectionId,
            name: String,
            colorKey: SectionColorKey,
            iconKey: SectionIconKey,
        ): Section = Section.builtIn(id, name, colorKey, iconKey, legacy.sections.getValue(type))

        return AppState(
            sections =
                listOf(
                    builtIn(
                        LegacySectionType.STRENGTH,
                        Section.STRENGTH_ID,
                        "Strength",
                        SectionColorKey.STRENGTH,
                        SectionIconKey.HEART,
                    ),
                    builtIn(
                        LegacySectionType.CARDIO,
                        Section.CARDIO_ID,
                        "Cardio",
                        SectionColorKey.CARDIO,
                        SectionIconKey.BOLT,
                    ),
                    builtIn(
                        LegacySectionType.FOCUS,
                        Section.FOCUS_ID,
                        "Focus",
                        SectionColorKey.FOCUS,
                        SectionIconKey.EYE,
                    ),
                ),
            settings = legacy.settings,
            notificationBookkeeping = legacy.notificationBookkeeping,
        )
    }

    /** Decodes [jsonObject] as the version 1 shape and migrates it, using [json] for its serializers. */
    fun decodeLegacyV1(
        json: Json,
        jsonObject: JsonObject,
    ): AppState = fromLegacyV1(json.decodeFromJsonElement(LegacyAppStateV1.serializer(), jsonObject))
}
