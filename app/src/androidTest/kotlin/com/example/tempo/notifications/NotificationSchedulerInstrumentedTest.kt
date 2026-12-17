package com.example.tempo.notifications

import android.content.Context
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.work.Configuration
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.testing.SynchronousExecutor
import androidx.work.testing.WorkManagerTestInitHelper
import com.example.tempo.domain.AppState
import com.example.tempo.domain.FakeClock
import com.example.tempo.domain.Phase
import com.example.tempo.domain.Section
import com.example.tempo.domain.SectionColorKey
import com.example.tempo.domain.SectionIconKey
import com.example.tempo.domain.SectionState
import com.example.tempo.domain.Settings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Duration
import java.time.Instant

/**
 * Exercises [NotificationScheduler] against a real (test-mode) [WorkManager], proving section 5's enqueue and
 * cancel behavior: a daily open check always gets scheduled, a section's closing-soon work is only scheduled
 * while its mark is still in the future, and it's cancelled once the section is no longer eligible (completed,
 * or no longer in a window) — matching rule 3.8.B and the Phase 6 "Done when", extended by Phase 7.2's custom
 * section reminder.
 */
@RunWith(AndroidJUnit4::class)
class NotificationSchedulerInstrumentedTest {
    private lateinit var context: Context
    private lateinit var workManager: WorkManager

    private val now = Instant.parse("2026-01-01T00:00:00Z")
    private val restDefault =
        SectionState(
            level = 1,
            dialSegments = 0,
            streak = 0,
            phase = Phase.REST,
            phaseStart = now,
            phaseDuration = Duration.ofDays(1),
        )

    @Before
    fun setUp() {
        context = InstrumentationRegistry.getInstrumentation().targetContext
        val config = Configuration.Builder().setExecutor(SynchronousExecutor()).build()
        WorkManagerTestInitHelper.initializeTestWorkManager(context, config)
        workManager = WorkManager.getInstance(context)
    }

    private fun builtIn(
        id: String,
        name: String,
        colorKey: SectionColorKey,
        iconKey: SectionIconKey,
        state: SectionState,
    ) = Section.builtIn(id, name, colorKey, iconKey, state)

    private fun appStateWithStrength(
        strength: SectionState,
        custom: Section? = null,
    ): AppState =
        AppState(
            sections =
                listOfNotNull(custom) +
                    listOf(
                        builtIn(
                            Section.STRENGTH_ID,
                            "Strength",
                            SectionColorKey.STRENGTH,
                            SectionIconKey.HEART,
                            strength,
                        ),
                        builtIn(Section.CARDIO_ID, "Cardio", SectionColorKey.CARDIO, SectionIconKey.BOLT, restDefault),
                        builtIn(Section.FOCUS_ID, "Focus", SectionColorKey.FOCUS, SectionIconKey.EYE, restDefault),
                    ),
            settings = Settings(notifyWindowClosingSoon = true),
        )

    @Test
    fun reschedule_always_enqueues_the_daily_open_check() {
        val scheduler = NotificationScheduler(context, clock = FakeClock(now))

        scheduler.reschedule(AppState.initial(now))

        val infos = workManager.getWorkInfosForUniqueWork(NotificationScheduler.DAILY_OPEN_CHECK_WORK_NAME).get()
        assertEquals(1, infos.size)
        assertEquals(WorkInfo.State.ENQUEUED, infos.first().state)
    }

    @Test
    fun reschedule_enqueues_closing_soon_for_a_section_due_in_the_future() {
        val scheduler = NotificationScheduler(context, clock = FakeClock(now))
        val strength =
            SectionState(
                level = 1,
                dialSegments = 0,
                streak = 0,
                phase = Phase.WINDOW,
                phaseStart = now,
                phaseDuration = Duration.ofHours(7),
            )

        scheduler.reschedule(appStateWithStrength(strength))

        val infos =
            workManager.getWorkInfosForUniqueWork(NotificationScheduler.closingSoonWorkName(Section.STRENGTH_ID)).get()
        assertEquals(1, infos.size)
        assertEquals(WorkInfo.State.ENQUEUED, infos.first().state)
    }

    @Test
    fun reschedule_does_not_leave_closing_soon_enqueued_once_the_mark_has_passed() {
        val scheduler = NotificationScheduler(context, clock = FakeClock(now))
        val strength =
            SectionState(
                level = 1,
                dialSegments = 0,
                streak = 0,
                phase = Phase.WINDOW,
                phaseStart = now,
                phaseDuration = Duration.ofHours(5),
            )

        scheduler.reschedule(appStateWithStrength(strength))

        val infos =
            workManager.getWorkInfosForUniqueWork(NotificationScheduler.closingSoonWorkName(Section.STRENGTH_ID)).get()
        assertTrue(infos.all { it.state.isFinished })
    }

    @Test
    fun reschedule_cancels_closing_soon_once_the_section_is_completed() {
        val scheduler = NotificationScheduler(context, clock = FakeClock(now))
        val strengthDue =
            SectionState(
                level = 1,
                dialSegments = 0,
                streak = 0,
                phase = Phase.WINDOW,
                phaseStart = now,
                phaseDuration = Duration.ofHours(7),
            )
        scheduler.reschedule(appStateWithStrength(strengthDue))

        val strengthCompleted = restDefault
        scheduler.reschedule(appStateWithStrength(strengthCompleted))

        val infos =
            workManager.getWorkInfosForUniqueWork(NotificationScheduler.closingSoonWorkName(Section.STRENGTH_ID)).get()
        assertTrue(infos.all { it.state.isFinished })
    }

    @Test
    fun reschedule_enqueues_the_custom_sections_own_reminder_only_when_its_toggle_is_on() {
        val scheduler = NotificationScheduler(context, clock = FakeClock(now))
        val customWindow =
            SectionState(
                level = 1,
                dialSegments = 0,
                streak = 0,
                phase = Phase.WINDOW,
                phaseStart = now,
                phaseDuration = Duration.ofHours(1),
            )
        val toggleOff =
            Section.custom(
                name = "Yoga Flow",
                colorKey = SectionColorKey.AMBER,
                windowDuration = Duration.ofHours(1),
                restDuration = Duration.ofHours(1),
                closingReminderEnabled = false,
                state = customWindow,
            )

        scheduler.reschedule(appStateWithStrength(restDefault, custom = toggleOff))
        val withToggleOff =
            workManager.getWorkInfosForUniqueWork(
                NotificationScheduler.closingSoonWorkName(Section.CUSTOM_ID),
            ).get()
        assertTrue(withToggleOff.all { it.state.isFinished })

        val toggleOn = toggleOff.copy(closingReminderEnabled = true)
        scheduler.reschedule(appStateWithStrength(restDefault, custom = toggleOn))
        val withToggleOn =
            workManager.getWorkInfosForUniqueWork(
                NotificationScheduler.closingSoonWorkName(Section.CUSTOM_ID),
            ).get()
        assertEquals(1, withToggleOn.size)
        assertEquals(WorkInfo.State.ENQUEUED, withToggleOn.first().state)
    }

    @Test
    fun reschedule_cancels_the_custom_sections_reminder_once_it_is_deleted() {
        val scheduler = NotificationScheduler(context, clock = FakeClock(now))
        val customWindow =
            SectionState(
                level = 1,
                dialSegments = 0,
                streak = 0,
                phase = Phase.WINDOW,
                phaseStart = now,
                phaseDuration = Duration.ofHours(1),
            )
        val custom =
            Section.custom(
                name = "Yoga Flow",
                colorKey = SectionColorKey.AMBER,
                windowDuration = Duration.ofHours(1),
                restDuration = Duration.ofHours(1),
                closingReminderEnabled = true,
                state = customWindow,
            )
        scheduler.reschedule(appStateWithStrength(restDefault, custom = custom))

        scheduler.reschedule(appStateWithStrength(restDefault, custom = null))

        val infos =
            workManager.getWorkInfosForUniqueWork(
                NotificationScheduler.closingSoonWorkName(Section.CUSTOM_ID),
            ).get()
        assertTrue(infos.all { it.state.isFinished })
    }
}
