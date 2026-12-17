package com.example.tempo.notifications

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.tempo.data.AppStateRepository
import com.example.tempo.data.tempoDataStore
import com.example.tempo.domain.SystemClock
import java.time.LocalDate
import java.time.ZoneId

/**
 * Phase 7.2's custom section's own "30 minutes left" check, scheduled by [NotificationScheduler]
 * for that section's own mark. Re-checks before sending: still in a window, not completed,
 * toggle on, daily cap not reached. Always its own notification — never combined with the
 * built-in 6-hour warnings handled by [ClosingSoonWorker].
 */
class CustomClosingSoonWorker(
    context: Context,
    params: WorkerParameters,
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val scheduler = NotificationScheduler(applicationContext)
        val repository = AppStateRepository(applicationContext.tempoDataStore, SystemClock(), scheduler)
        val today = LocalDate.now(ZoneId.systemDefault())

        val readySection = repository.processCustomClosingSoonCheck(today)
        readySection?.let { NotificationSender(applicationContext).sendCustomClosingSoonNotification(it) }

        return Result.success()
    }
}
