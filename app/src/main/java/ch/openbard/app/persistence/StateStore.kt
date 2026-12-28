package ch.openbard.app.persistence

import android.util.Log
import ch.openbard.app.redux.AppState
import ch.openbard.app.redux.PersistedState
import ch.openbard.app.redux.toAppState
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.nio.file.StandardCopyOption

class StateStore(
    private val file: File,
) {
    fun load(): AppState {
        if (!file.exists()) return AppState()

        return try {
            json.decodeFromString<PersistedState>(file.readText()).toAppState()
        } catch (e: IllegalArgumentException) {
            Log.e(TAG, "Could not decode state file", e)
            quarantine()
        } catch (e: SerializationException) {
            Log.e(TAG, "Could not decode state file", e)
            quarantine()
        }
    }

    fun save(state: PersistedState): Boolean =
        try {
            val json = json.encodeToString(PersistedState.serializer(), state)
            val tempFile = File(file.parentFile, "${file.name}.tmp")
            tempFile.writeText(json)
            Files.move(
                tempFile.toPath(),
                file.toPath(),
                StandardCopyOption.ATOMIC_MOVE,
                StandardCopyOption.REPLACE_EXISTING,
            )
            true
        } catch (e: IOException) {
            Log.e(TAG, "Could not write state file", e)
            false
        } catch (e: SerializationException) {
            Log.e(TAG, "Could not serialize state", e)
            false
        }

    private fun quarantine(): AppState {
        val backup = File(file.parentFile, "${file.name}.corrupt.${System.currentTimeMillis()}")
        if (!file.renameTo(backup)) {
            Log.e(TAG, "Could not quarantine state file")
            file.delete()
        }
        return AppState()
    }

    companion object {
        private const val TAG = "StateStore"

        val json =
            Json {
                ignoreUnknownKeys = true
                encodeDefaults = true
            }
    }
}
