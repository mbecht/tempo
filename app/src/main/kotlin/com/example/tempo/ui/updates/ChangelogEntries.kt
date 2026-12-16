package com.example.tempo.ui.updates

/** One release note shown in the App Updates dialog (section 4.4). Add the newest entry first. */
data class ChangelogEntry(
    val version: String,
    val description: String,
)

val changelogEntries =
    listOf(
        ChangelogEntry(
            version = "1.0.0",
            description =
                "Welcome to Tempo! Track Strength, Cardio and Focus workouts, " +
                    "build streaks, and level up by keeping your tempo.",
        ),
    )
