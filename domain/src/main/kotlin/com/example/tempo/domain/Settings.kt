package com.example.tempo.domain

import kotlinx.serialization.Serializable

@Serializable
enum class ThemeOption {
    DARK,
    LIGHT,
    SYSTEM,
}

@Serializable
data class Settings(
    val recoveryDays: Int = DEFAULT_RECOVERY_DAYS,
    val windowDays: Int = DEFAULT_WINDOW_DAYS,
    val notifyWindowOpen: Boolean = false,
    val notifyWindowClosingSoon: Boolean = false,
    val theme: ThemeOption = ThemeOption.DARK,
) {
    init {
        require(recoveryDays in MIN_DAYS..MAX_DAYS) {
            "recoveryDays must be in $MIN_DAYS..$MAX_DAYS, was $recoveryDays"
        }
        require(windowDays in MIN_DAYS..MAX_DAYS) {
            "windowDays must be in $MIN_DAYS..$MAX_DAYS, was $windowDays"
        }
    }

    companion object {
        const val MIN_DAYS = 1
        const val MAX_DAYS = 7
        const val DEFAULT_RECOVERY_DAYS = 1
        const val DEFAULT_WINDOW_DAYS = 3
    }
}
