package com.example.tempo.domain

import kotlinx.serialization.Serializable

/**
 * Lookup key for a section's four-token color set (plan section "Section
 * palette"): the UI looks colors up by this key, never by a stored hex
 * value, so a theme switch recolors every section — built-in or custom —
 * in one place. The three built-in colors plus Phase 7.2's five custom
 * choices (distinct from salmon, mint and violet).
 */
@Serializable
enum class SectionColorKey {
    STRENGTH,
    CARDIO,
    FOCUS,
    AMBER,
    SKY,
    ORCHID,
    LIME,
    SLATE,
}
