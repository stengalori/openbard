package ch.openbard.app.redux.observers

import android.util.Log
import ch.openbard.app.redux.AppState
import ch.openbard.app.redux.Song
import ch.smoca.redux.stateobservers.StateObserver
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import java.io.File
import java.io.IOException

class StatePersistenceObserver(
    private val file: File,
) : StateObserver<AppState>() {
    override fun onStateChanged(state: AppState) {
        try {
            val json = Json.encodeToString(AppState.serializer(), state)
            val tempFile = File(file.parentFile, "${file.name}.tmp")
            tempFile.writeText(json)
            if (!tempFile.renameTo(file)) {
                tempFile.delete()
                file.writeText(json)
            }
        } catch (e: IOException) {
            Log.e("StatePersistence", "Could not write state file: ${e.message}")
        } catch (e: SerializationException) {
            Log.e("StatePersistence", "Could not serialize state: ${e.message}")
        }
    }

    override fun selectSubState(state: AppState): Any =
        PersistedState(
            songs = state.songs,
            favourites = state.favourites,
            lastScannedAt = state.lastScannedAt,
        )

    private data class PersistedState(
        val songs: Map<Long, Song>,
        val favourites: Set<Long>,
        val lastScannedAt: Long,
    )
}
