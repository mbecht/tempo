package com.example.tempo.notifications

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.tempo.data.AppStateRepository
import com.example.tempo.data.tempoDataStore
import com.example.tempo.domain.SystemClock
import java.time.LocalDate
import java.time.ZoneId

/** The daily 9am check behind rule 3.8.A. Scheduled and rescheduled by [NotificationScheduler]. */
class WindowOpenCheckWorker(
    context: Context,
    params: WorkerParameters,
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val scheduler = NotificationScheduler(applicationContext)
        val repository = AppStateRepository(applicationContext.tempoDataStore, SystemClock(), scheduler)
        val today = LocalDate.now(ZoneId.systemDefault())

        val readySections = repository.processWindowOpenCheck(today)
        NotificationSender(applicationContext).sendWindowOpenNotification(readySections)

        return Result.success()
    }
}
