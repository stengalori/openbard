package ch.openbard.app.stats

import ch.openbard.app.model.ListenRecord
import ch.openbard.app.model.Song
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.ZoneOffset

class StatsCalculatorTest {
    private val utc = ZoneOffset.UTC

    private fun record(
        sourceUrl: String,
        artist: String,
        listenedAt: Long,
        durationMs: Long = 1_000L,
    ) = ListenRecord(
        sourceUrl = sourceUrl,
        title = "Song $sourceUrl",
        artist = artist,
        durationMs = durationMs,
        listenedAt = listenedAt,
    )

    private fun song(
        sourceUrl: String,
        artist: String,
    ) = Song(
        title = "Song $sourceUrl",
        artist = artist,
        sourceUrl = sourceUrl,
    )

    @Test
    fun `counts plays and ranks songs by plays then duration`() {
        val listens =
            listOf(
                record("a", "Artist A", 1_000L, durationMs = 100L),
                record("b", "Artist B", 2_000L, durationMs = 500L),
                record("a", "Artist A", 3_000L, durationMs = 100L),
            )

        val summary = computeStats(listens, allTimePeriod(), emptyMap())

        assertEquals(3, summary.totalPlays)
        assertEquals(700L, summary.totalMs)
        assertEquals(listOf("a", "b"), summary.topSongs.map { it.sourceUrl })
        assertEquals(2, summary.topSongs.first().plays)
        assertEquals(2f / 3f, summary.topSongs.first().share, 0.0001f)
    }

    @Test
    fun `filters listens to the selected year`() {
        val inYear = Instant.parse("2025-06-01T00:00:00Z").toEpochMilli()
        val nextYear = Instant.parse("2026-01-01T00:00:00Z").toEpochMilli()
        val listens = listOf(record("a", "Artist", inYear), record("b", "Artist", nextYear))

        val summary = computeStats(listens, yearPeriod(2025, utc), emptyMap())

        assertEquals(1, summary.totalPlays)
        assertEquals("a", summary.topSongs.single().sourceUrl)
    }

    @Test
    fun `resolves artwork from the library by source url`() {
        val listens = listOf(record("a", "Artist", 1_000L))
        val library = mapOf("a" to song("a", "Artist"))

        val summary = computeStats(listens, allTimePeriod(), library)

        assertEquals(library["a"], summary.topSongs.single().artwork)
    }

    @Test
    fun `falls back to the listen record when the song left the library`() {
        val listens = listOf(record("a", "Artist", 1_000L))

        val summary = computeStats(listens, allTimePeriod(), emptyMap())

        val artwork = summary.topSongs.single().artwork
        assertEquals("a", artwork?.sourceUrl)
        assertEquals("Song a", artwork?.title)
    }

    @Test
    fun `empty listens produce an empty summary`() {
        val summary = computeStats(emptyList(), allTimePeriod(), emptyMap())

        assertEquals(0, summary.totalPlays)
        assertTrue(summary.topSongs.isEmpty())
        assertTrue(summary.topArtists.isEmpty())
    }

    @Test
    fun `repository summarizes the requested year in its zone`() {
        val repository = StatsRepository(utc)
        val listenedAt = Instant.parse("2025-03-01T00:00:00Z").toEpochMilli()
        val listens = listOf(record("a", "Artist", listenedAt))

        val summary = repository.summary(listens, emptyMap(), year = 2025)

        assertEquals(2025, summary.period.year)
        assertEquals(1, summary.totalPlays)
    }

    @Test
    fun `repository year summary is empty when that year has no plays`() {
        val repository = StatsRepository(utc)
        val lastYear = Instant.parse("2024-01-01T00:00:00Z").toEpochMilli()
        val listens = listOf(record("a", "Artist", lastYear))

        val summary = repository.summary(listens, emptyMap(), year = 2025)

        assertEquals(0, summary.totalPlays)
    }

    @Test
    fun `repository without a year summarizes all time`() {
        val repository = StatsRepository(utc)
        val lastYear = Instant.parse("2024-01-01T00:00:00Z").toEpochMilli()
        val listens = listOf(record("a", "Artist", lastYear))

        val summary = repository.summary(listens, emptyMap(), year = null)

        assertEquals(1, summary.totalPlays)
        assertTrue(summary.period.year == null)
    }
}
