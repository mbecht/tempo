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
 * One section's "6 hours left" check behind rule 3.8.B, scheduled by [NotificationScheduler] for that
 * section's own mark. Rechecks every section when it runs, so marks due within the combine window get folded
 * into a single notification regardless of which section's work request actually fired.
 */
class ClosingSoonWorker(
    context: Context,
    params: WorkerParameters,
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val scheduler = NotificationScheduler(applicationContext)
        val repository = AppStateRepository(applicationContext.tempoDataStore, SystemClock(), scheduler)
        val today = LocalDate.now(ZoneId.systemDefault())

        val readySections = repository.processClosingSoonCheck(today)
        NotificationSender(applicationContext).sendClosingSoonNotification(readySections)

        return Result.success()
    }
}
