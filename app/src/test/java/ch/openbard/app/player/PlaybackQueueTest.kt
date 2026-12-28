package ch.openbard.app.player

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test

class PlaybackQueueTest {
    @Test
    fun `moves an entry forward`() {
        assertEquals(listOf(1, 2, 0), listOf(0, 1, 2).moveEntry(0, 2))
    }

    @Test
    fun `moves an entry backward`() {
        assertEquals(listOf(2, 0, 1), listOf(0, 1, 2).moveEntry(2, 0))
    }

    @Test
    fun `unchanged indices return the same list`() {
        val order = listOf(0, 1, 2)
        assertSame(order, order.moveEntry(1, 1))
    }

    @Test
    fun `out of range indices are rejected`() {
        assertNull(listOf(0, 1, 2).moveEntry(-1, 1))
        assertNull(listOf(0, 1, 2).moveEntry(0, 3))
    }
}
