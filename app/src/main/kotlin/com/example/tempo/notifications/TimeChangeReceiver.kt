package com.example.tempo.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.tempo.data.AppStateRepository
import com.example.tempo.data.tempoDataStore
import com.example.tempo.domain.SystemClock
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * The system clock or timezone changed, so every section's "9am local" and "6 hours left" targets may now be
 * wrong. Re-running [AppStateRepository.advanceIfNeeded] re-evaluates state from the corrected current time and
 * reschedules everything through it (section 5, Phase 6: "handle ... timezone changes and time changes").
 * `TIME_SET` and `TIMEZONE_CHANGED` are both exempt from Android's implicit-broadcast restrictions, so a
 * manifest-registered receiver still works on every supported API level.
 */
class TimeChangeReceiver : BroadcastReceiver() {
    override fun onReceive(
        context: Context,
        intent: Intent,
    ) {
        val pendingResult = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val scheduler = NotificationScheduler(appContext)
                val repository = AppStateRepository(appContext.tempoDataStore, SystemClock(), scheduler)
                repository.advanceIfNeeded()
            } finally {
                pendingResult.finish()
            }
        }
    }
}
