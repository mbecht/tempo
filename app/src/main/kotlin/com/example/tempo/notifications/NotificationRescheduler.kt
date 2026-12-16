package com.example.tempo.notifications

import com.example.tempo.domain.AppState

/**
 * Decouples [com.example.tempo.data.AppStateRepository] from WorkManager: it calls [reschedule] after every
 * state change (section 5, Phase 6) without needing to know how notifications are actually scheduled, so plain
 * JUnit repository tests can use a no-op or recording fake instead of a real [androidx.work.WorkManager].
 */
fun interface NotificationRescheduler {
    fun reschedule(appState: AppState)
}
