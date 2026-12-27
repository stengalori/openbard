package ch.openbard.app.redux.observers

import android.util.Log
import ch.openbard.app.redux.AppState
import ch.openbard.app.redux.ListenStats
import ch.openbard.app.redux.Song
import ch.smoca.redux.stateobservers.StateObserver
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.concurrent.Executors

class StatePersistenceObserver(
    private val file: File,
) : StateObserver<AppState>() {
    override fun onStateChanged(state: AppState) {
        executor.execute {
            try {
                val json = json.encodeToString(AppState.serializer(), state)
                val tempFile = File(file.parentFile, "${file.name}.tmp")
                tempFile.writeText(json)
                Files.move(
                    tempFile.toPath(),
                    file.toPath(),
                    StandardCopyOption.ATOMIC_MOVE,
                    StandardCopyOption.REPLACE_EXISTING,
                )
            } catch (e: IOException) {
                Log.e(TAG, "Could not write state file", e)
            } catch (e: SerializationException) {
                Log.e(TAG, "Could not serialize state", e)
            }
        }
    }

    override fun selectSubState(state: AppState): Any =
        PersistedState(
            songs = state.songs,
            favourites = state.favourites,
            lastScannedAt = state.lastScannedAt,
            stats = state.stats,
        )

    private data class PersistedState(
        val songs: Map<Long, Song>,
        val favourites: Set<String>,
        val lastScannedAt: Long,
        val stats: ListenStats,
    )

    private val executor = Executors.newSingleThreadExecutor()

    companion object {
        private const val TAG = "StatePersistence"
        val json =
            Json {
                ignoreUnknownKeys = true
                encodeDefaults = true
            }
    }
}
