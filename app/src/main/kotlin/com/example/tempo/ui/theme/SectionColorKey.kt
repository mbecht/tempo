package com.example.tempo.ui.theme

import com.example.tempo.domain.SectionType

/**
 * Lookup key for a section's four-token color set (plan section "Section
 * palette"). Colors are always looked up by key, never read from a stored
 * hex value, so a theme switch recolors every section — built-in now, and
 * custom sections from Phase 7.2 — in one place.
 */
enum class SectionColorKey {
    STRENGTH,
    CARDIO,
    FOCUS,
}

fun SectionType.toColorKey(): SectionColorKey =
    when (this) {
        SectionType.STRENGTH -> SectionColorKey.STRENGTH
        SectionType.CARDIO -> SectionColorKey.CARDIO
        SectionType.FOCUS -> SectionColorKey.FOCUS
    }
