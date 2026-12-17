package com.example.tempo.domain

import kotlinx.serialization.Serializable

/** Whether a [Section] is one of the three fixed sections or the user's one allowed custom section (Phase 7.2). */
@Serializable
enum class SectionKind {
    BUILT_IN,
    CUSTOM,
}
