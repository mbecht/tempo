package com.example.tempo.data

import androidx.datastore.core.CorruptionException
import androidx.datastore.core.Serializer
import com.example.tempo.domain.AppState
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import java.io.InputStream
import java.io.OutputStream

/**
 * Reads/writes [AppState] as JSON for Jetpack DataStore. `null` represents
 * "nothing saved yet" (first launch), since DataStore needs a [defaultValue]
 * that doesn't depend on the current time.
 */
object AppStateSerializer : Serializer<AppState?> {
    override val defaultValue: AppState? = null

    override suspend fun readFrom(input: InputStream): AppState? {
        val bytes = input.readBytes()
        if (bytes.isEmpty()) return null
        return try {
            Json.decodeFromString(AppState.serializer(), bytes.decodeToString())
        } catch (exception: SerializationException) {
            throw CorruptionException("Could not deserialize AppState", exception)
        }
    }

    override suspend fun writeTo(
        t: AppState?,
        output: OutputStream,
    ) {
        if (t == null) return
        output.write(Json.encodeToString(AppState.serializer(), t).encodeToByteArray())
    }
}
