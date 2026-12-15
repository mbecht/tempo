package com.example.tempo.domain

import kotlinx.serialization.Serializable

@Serializable
enum class Phase {
    /** A workout is available; the window bar is emptying. */
    WINDOW,

    /** A workout was just completed; the section is recovering. */
    REST,
}
