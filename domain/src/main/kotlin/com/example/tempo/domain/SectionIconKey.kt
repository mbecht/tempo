package com.example.tempo.domain

import kotlinx.serialization.Serializable

/** Which icon a section's radial dial shows (section 4.1, Phase 7.2's custom STAR). The UI maps this to an actual icon. */
@Serializable
enum class SectionIconKey {
    HEART,
    BOLT,
    EYE,
    STAR,
}
