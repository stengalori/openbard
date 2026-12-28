package ch.openbard.app.player

import ch.openbard.app.model.Song
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class QueueLoaderTest {
    private val songs =
        mapOf(
            "u1" to Song(title = "One", artist = "A", sourceUrl = "u1"),
            "u2" to Song(title = "Two", artist = "A", sourceUrl = "u2"),
            "u3" to Song(title = "Three", artist = "B", sourceUrl = "u3"),
        )

    private val loader = QueueLoader()

    @Test
    fun `resolves songs in the requested order`() {
        val resolved = loader.resolveQueue(listOf("u3", "u1", "u2"), songs)

        assertEquals(listOf("u3", "u1", "u2"), resolved.map { it.sourceUrl })
    }

    @Test
    fun `skips unknown source urls`() {
        val resolved = loader.resolveQueue(listOf("u1", "missing", "u2"), songs)

        assertEquals(listOf("u1", "u2"), resolved.map { it.sourceUrl })
    }

    @Test
    fun `returns nothing when no song matches`() {
        assertTrue(loader.resolveQueue(listOf("missing"), songs).isEmpty())
    }
}
