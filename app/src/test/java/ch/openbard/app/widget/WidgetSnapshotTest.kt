package ch.openbard.app.widget

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WidgetSnapshotTest {
    @Test
    fun `empty title is shown when no song is playing`() {
        val snapshot =
            widgetSnapshotOf(
                title = null,
                artist = null,
                isPlaying = false,
                hasSong = false,
                emptyTitle = "Nothing is playing",
            )

        assertEquals("Nothing is playing", snapshot.title)
        assertEquals("", snapshot.artist)
        assertFalse(snapshot.hasSong)
        assertFalse(snapshot.isPlaying)
    }

    @Test
    fun `playing song exposes title and artist`() {
        val snapshot =
            widgetSnapshotOf(
                title = "Song",
                artist = "Artist",
                isPlaying = true,
                hasSong = true,
                emptyTitle = "Nothing is playing",
            )

        assertEquals("Song", snapshot.title)
        assertEquals("Artist", snapshot.artist)
        assertTrue(snapshot.hasSong)
        assertTrue(snapshot.isPlaying)
    }

    @Test
    fun `paused song keeps controls enabled`() {
        val snapshot =
            widgetSnapshotOf(
                title = "Song",
                artist = "Artist",
                isPlaying = false,
                hasSong = true,
                emptyTitle = "Nothing is playing",
            )

        assertTrue(snapshot.hasSong)
        assertFalse(snapshot.isPlaying)
    }
}
