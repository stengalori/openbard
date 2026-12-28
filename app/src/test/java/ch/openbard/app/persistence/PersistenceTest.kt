package ch.openbard.app.persistence

import ch.openbard.app.model.ListenRecord
import ch.openbard.app.model.ListenStats
import ch.openbard.app.model.Song
import ch.openbard.app.redux.PersistedState
import ch.openbard.app.redux.STATE_SCHEMA_VERSION
import ch.openbard.app.redux.toPersisted
import org.junit.Assert.assertEquals
import org.junit.Test

class PersistenceTest {
    @Test
    fun `persisted state round-trips songs favourites and listens`() {
        val songs =
            mapOf(
                "content://media/1" to
                    Song(title = "One", artist = "A", sourceUrl = "content://media/1"),
            )
        val stats =
            ListenStats(
                listens =
                    listOf(
                        ListenRecord(
                            sourceUrl = "content://media/1",
                            title = "One",
                            artist = "A",
                            durationMs = 1_000L,
                            listenedAt = 42L,
                        ),
                    ),
            )
        val state =
            ch.openbard.app.redux.AppState(
                songs = songs,
                favourites = setOf("content://media/1"),
                lastScannedAt = 7L,
                stats = stats,
            )

        val json = StateStore.json.encodeToString(PersistedState.serializer(), state.toPersisted())
        val decoded = StateStore.json.decodeFromString<PersistedState>(json)

        assertEquals(STATE_SCHEMA_VERSION, decoded.schemaVersion)
        assertEquals(songs, decoded.songs)
        assertEquals(setOf("content://media/1"), decoded.favourites)
        assertEquals(7L, decoded.lastScannedAt)
        assertEquals(stats, decoded.stats)
    }

    @Test
    fun `unknown keys are ignored on decode`() {
        val json =
            """{"schemaVersion":1,"songs":{},"favourites":[],""" +
                """"lastScannedAt":0,"future":true}"""

        val decoded = StateStore.json.decodeFromString<PersistedState>(json)

        assertEquals(0, decoded.songs.size)
    }
}
