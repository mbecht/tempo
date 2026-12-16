package com.example.tempo.notifications

import android.content.Context
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.example.tempo.domain.AppState
import com.example.tempo.domain.Clock
import com.example.tempo.domain.NotificationRules
import com.example.tempo.domain.SectionType
import com.example.tempo.domain.SystemClock
import java.time.Duration
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit

/**
 * WorkManager-backed [NotificationRescheduler] (Phase 6). [reschedule] is idempotent — it always recomputes
 * every request from the current state and [clock], so calling it again (from app start, a state change, or a
 * worker finishing) just re-derives the same schedule rather than drifting it, and a device time or timezone
 * change self-corrects the next time it runs.
 */
class NotificationScheduler(
    context: Context,
    private val clock: Clock = SystemClock(),
    private val zoneId: ZoneId = ZoneId.systemDefault(),
) : NotificationRescheduler {
    private val workManager = WorkManager.getInstance(context)

    override fun reschedule(appState: AppState) {
        scheduleDailyOpenCheck()
        SectionType.entries.forEach { type -> scheduleClosingSoonCheck(type, appState) }
    }

    private fun scheduleDailyOpenCheck() {
        val delay = durationUntilNextDailyCheck(clock.now(), zoneId)
        val request =
            OneTimeWorkRequestBuilder<WindowOpenCheckWorker>()
                .setInitialDelay(delay.toMillis(), TimeUnit.MILLISECONDS)
                .build()
        workManager.enqueueUniqueWork(DAILY_OPEN_CHECK_WORK_NAME, ExistingWorkPolicy.REPLACE, request)
    }

    private fun scheduleClosingSoonCheck(
        type: SectionType,
        appState: AppState,
    ) {
        val state = appState.sections.getValue(type)
        val now = clock.now()
        val workName = closingSoonWorkName(type)
        if (!NotificationRules.shouldScheduleClosingSoon(state, now)) {
            workManager.cancelUniqueWork(workName)
            return
        }
        val delay = Duration.between(now, NotificationRules.closingSoonTriggerAt(state))
        val request =
            OneTimeWorkRequestBuilder<ClosingSoonWorker>()
                .setInitialDelay(delay.toMillis(), TimeUnit.MILLISECONDS)
                .build()
        workManager.enqueueUniqueWork(workName, ExistingWorkPolicy.REPLACE, request)
    }

    companion object {
        const val DAILY_OPEN_CHECK_WORK_NAME = "daily_window_open_check"
        private val DAILY_CHECK_LOCAL_TIME: LocalTime = LocalTime.of(9, 0)

        fun closingSoonWorkName(type: SectionType): String = "closing_soon_$type"

        /** The delay from [now] to the next 9:00 AM in [zone] — today's, if it hasn't passed yet. */
        fun durationUntilNextDailyCheck(
            now: Instant,
            zone: ZoneId,
        ): Duration {
            val nowZoned = ZonedDateTime.ofInstant(now, zone)
            var next = nowZoned.toLocalDate().atTime(DAILY_CHECK_LOCAL_TIME).atZone(zone)
            if (!next.toInstant().isAfter(now)) {
                next = next.plusDays(1)
            }
            return Duration.between(now, next.toInstant())
        }
    }
}
