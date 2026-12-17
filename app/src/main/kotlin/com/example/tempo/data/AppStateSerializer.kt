package com.example.tempo.data

import androidx.datastore.core.CorruptionException
import androidx.datastore.core.Serializer
import com.example.tempo.domain.AppState
import com.example.tempo.domain.AppStateMigration
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonObject
import java.io.InputStream
import java.io.OutputStream

/**
 * Reads/writes [AppState] as JSON for Jetpack DataStore. `null` represents
 * "nothing saved yet" (first launch), since DataStore needs a [defaultValue]
 * that doesn't depend on the current time. A saved file older than
 * [AppState.CURRENT_SCHEMA_VERSION] (no `schemaVersion` field at all, from
 * before Phase 7.2) is migrated via [AppStateMigration] instead of decoded
 * directly, so existing installs keep their progress.
 */
object AppStateSerializer : Serializer<AppState?> {
    // encodeDefaults = true: otherwise schemaVersion (and any other field at its default) is
    // omitted from the written JSON, so readFrom's version check below sees no "schemaVersion"
    // key, falls back to 1, and misroutes every current-format save through the legacy migrator.
    private val json =
        Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
        }

    override val defaultValue: AppState? = null

    override suspend fun readFrom(input: InputStream): AppState? {
        val bytes = input.readBytes()
        if (bytes.isEmpty()) return null
        return try {
            val jsonObject = json.parseToJsonElement(bytes.decodeToString()).jsonObject
            val version = (jsonObject["schemaVersion"] as? JsonPrimitive)?.int ?: 1
            if (version < AppState.CURRENT_SCHEMA_VERSION) {
                AppStateMigration.decodeLegacyV1(json, jsonObject)
            } else {
                json.decodeFromJsonElement(AppState.serializer(), jsonObject)
            }
        } catch (exception: SerializationException) {
            throw CorruptionException("Could not deserialize AppState", exception)
        } catch (exception: IllegalArgumentException) {
            throw CorruptionException("Could not deserialize AppState", exception)
        }
    }

    override suspend fun writeTo(
        t: AppState?,
        output: OutputStream,
    ) {
        if (t == null) return
        output.write(json.encodeToString(AppState.serializer(), t).encodeToByteArray())
    }
}
