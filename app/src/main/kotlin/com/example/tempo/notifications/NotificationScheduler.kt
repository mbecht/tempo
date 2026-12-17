package com.example.tempo.notifications

import android.content.Context
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.example.tempo.domain.AppState
import com.example.tempo.domain.Clock
import com.example.tempo.domain.NotificationRules
import com.example.tempo.domain.Section
import com.example.tempo.domain.SectionId
import com.example.tempo.domain.SectionKind
import com.example.tempo.domain.SystemClock
import java.time.Duration
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit

/**
 * WorkManager-backed [NotificationRescheduler] (Phase 6, extended by Phase 7.2's custom section).
 * [reschedule] is idempotent — it always recomputes every request from the current state and
 * [clock], so calling it again (from app start, a state change, or a worker finishing) just
 * re-derives the same schedule rather than drifting it, and a device time or timezone change
 * self-corrects the next time it runs. Renaming, deleting or editing the custom section's
 * durations or closing-reminder toggle all go through this same recompute, so there's no
 * separate "cancel the old schedule" path to keep in sync.
 */
class NotificationScheduler(
    context: Context,
    private val clock: Clock = SystemClock(),
    private val zoneId: ZoneId = ZoneId.systemDefault(),
) : NotificationRescheduler {
    private val workManager = WorkManager.getInstance(context)

    override fun reschedule(appState: AppState) {
        scheduleDailyOpenCheck()
        val scheduledCustomIds = mutableSetOf<SectionId>()
        for (section in appState.sections) {
            when (section.kind) {
                SectionKind.BUILT_IN -> scheduleClosingSoonCheck(section)
                SectionKind.CUSTOM -> {
                    scheduledCustomIds += section.id
                    scheduleCustomClosingSoonCheck(section)
                }
            }
        }
        if (Section.CUSTOM_ID !in scheduledCustomIds) {
            workManager.cancelUniqueWork(closingSoonWorkName(Section.CUSTOM_ID))
        }
    }

    private fun scheduleDailyOpenCheck() {
        val delay = durationUntilNextDailyCheck(clock.now(), zoneId)
        val request =
            OneTimeWorkRequestBuilder<WindowOpenCheckWorker>()
                .setInitialDelay(delay.toMillis(), TimeUnit.MILLISECONDS)
                .build()
        workManager.enqueueUniqueWork(DAILY_OPEN_CHECK_WORK_NAME, ExistingWorkPolicy.REPLACE, request)
    }

    private fun scheduleClosingSoonCheck(section: Section) {
        val now = clock.now()
        val workName = closingSoonWorkName(section.id)
        if (!NotificationRules.shouldScheduleClosingSoon(section.state, now)) {
            workManager.cancelUniqueWork(workName)
            return
        }
        val delay = Duration.between(now, NotificationRules.closingSoonTriggerAt(section.state))
        val request =
            OneTimeWorkRequestBuilder<ClosingSoonWorker>()
                .setInitialDelay(delay.toMillis(), TimeUnit.MILLISECONDS)
                .build()
        workManager.enqueueUniqueWork(workName, ExistingWorkPolicy.REPLACE, request)
    }

    /** Schedules the custom section's own 30-minute reminder, unless its toggle is off or the mark has passed. */
    private fun scheduleCustomClosingSoonCheck(section: Section) {
        val now = clock.now()
        val workName = closingSoonWorkName(section.id)
        val threshold = NotificationRules.CUSTOM_CLOSING_SOON_THRESHOLD
        val shouldSchedule = NotificationRules.shouldScheduleClosingSoon(section.state, now, threshold)
        if (!section.closingReminderEnabled || !shouldSchedule) {
            workManager.cancelUniqueWork(workName)
            return
        }
        val delay = Duration.between(now, NotificationRules.closingSoonTriggerAt(section.state, threshold))
        val request =
            OneTimeWorkRequestBuilder<CustomClosingSoonWorker>()
                .setInitialDelay(delay.toMillis(), TimeUnit.MILLISECONDS)
                .build()
        workManager.enqueueUniqueWork(workName, ExistingWorkPolicy.REPLACE, request)
    }

    companion object {
        const val DAILY_OPEN_CHECK_WORK_NAME = "daily_window_open_check"
        private val DAILY_CHECK_LOCAL_TIME: LocalTime = LocalTime.of(9, 0)

        fun closingSoonWorkName(sectionId: SectionId): String = "closing_soon_$sectionId"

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
