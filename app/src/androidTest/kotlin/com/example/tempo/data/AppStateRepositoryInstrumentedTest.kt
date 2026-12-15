package com.example.tempo.data

import androidx.datastore.core.DataStoreFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.tempo.domain.AppState
import com.example.tempo.domain.FakeClock
import com.example.tempo.domain.Phase
import com.example.tempo.domain.SectionType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.time.Duration
import java.time.Instant
import java.util.UUID

/**
 * Exercises the real file-backed DataStore (not the in-memory [FakeDataStore]
 * used by the plain unit tests), to prove Phase 2's "Done when" guarantee:
 * state survives an app restart, and catch-up is correct after a simulated
 * time jump across that restart.
 *
 * A fresh [CoroutineScope] + [DataStoreFactory.create] pointed at the same
 * file stands in for "the process restarted": DataStore refuses two live
 * instances on the same file at once, so the first scope is cancelled and
 * joined (waiting for its cleanup) before the second is created.
 */
@RunWith(AndroidJUnit4::class)
class AppStateRepositoryInstrumentedTest {
    @Test
    fun state_survives_a_simulated_restart_with_catch_up() =
        runTest {
            val context = InstrumentationRegistry.getInstrumentation().targetContext
            val file = File(context.filesDir, "test_tempo_state_${UUID.randomUUID()}.json")
            val t0 = Instant.parse("2026-01-01T00:00:00Z")

            try {
                val scope1 = CoroutineScope(SupervisorJob())
                val dataStore1 = DataStoreFactory.create(serializer = AppStateSerializer, scope = scope1) { file }
                val repo1 = AppStateRepository(dataStore1, FakeClock(t0))

                val initial = repo1.appState.first()
                assertEquals(1, initial.sections.getValue(SectionType.STRENGTH).level)

                repo1.complete(SectionType.STRENGTH)
                scope1.coroutineContext[Job]!!.cancelAndJoin()

                // Simulate the app being closed for 30 days before relaunch.
                val clock2 = FakeClock(t0.plus(Duration.ofDays(30)))
                val scope2 = CoroutineScope(SupervisorJob())
                val dataStore2 = DataStoreFactory.create(serializer = AppStateSerializer, scope = scope2) { file }
                val repo2 = AppStateRepository(dataStore2, clock2)

                val restarted = repo2.appState.first()
                val strength = restarted.sections.getValue(SectionType.STRENGTH)

                // 1 day of rest (default recovery) then 29 days of missed 3-day
                // windows: the completion's progress gets wiped out by misses.
                assertEquals(Phase.WINDOW, strength.phase)
                assertEquals(0, strength.streak)

                // A second instrumented-process read must see the same persisted data, unchanged.
                val rereadFromDisk = repo2.appState.first()
                assertEquals(restarted, rereadFromDisk)

                scope2.coroutineContext[Job]!!.cancelAndJoin()
            } finally {
                file.delete()
            }
        }

    @Test
    fun appState_round_trips_through_a_real_datastore_file() =
        runTest {
            val context = InstrumentationRegistry.getInstrumentation().targetContext
            val file = File(context.filesDir, "test_tempo_state_${UUID.randomUUID()}.json")

            try {
                val scope = CoroutineScope(SupervisorJob())
                val dataStore = DataStoreFactory.create(serializer = AppStateSerializer, scope = scope) { file }
                val written = AppState.initial(Instant.parse("2026-03-01T00:00:00Z"))

                dataStore.updateData { written }
                val readBack = dataStore.data.first()

                assertEquals(written, readBack)
                scope.coroutineContext[Job]!!.cancelAndJoin()
            } finally {
                file.delete()
            }
        }
}
