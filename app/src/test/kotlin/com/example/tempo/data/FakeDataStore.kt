package com.example.tempo.data

import androidx.datastore.core.DataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** In-memory [DataStore] test double, so repository tests run as plain, fast JVM unit tests. */
class FakeDataStore<T>(initial: T) : DataStore<T> {
    private val state = MutableStateFlow(initial)
    private val mutex = Mutex()

    override val data: Flow<T> = state

    /** Test-only escape hatch to inspect what's actually been persisted. */
    val current: T get() = state.value

    override suspend fun updateData(transform: suspend (t: T) -> T): T =
        mutex.withLock {
            val updated = transform(state.value)
            state.value = updated
            updated
        }
}
