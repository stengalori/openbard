package ch.openbard.app.stats

import ch.openbard.app.model.ListenRecord
import ch.openbard.app.model.Song

const val TOP_ARTIST_LIMIT = 10

const val TOP_SONG_LIMIT = 20

fun computeStats(
    listens: List<ListenRecord>,
    period: StatsPeriod,
    library: Map<String, Song>,
): StatsSummary {
    val periodListens = listensInPeriod(listens, period)
    val totalPlays = periodListens.size
    return StatsSummary(
        period = period,
        totalPlays = totalPlays,
        totalMs = periodListens.sumOf { it.durationMs },
        topArtists = rankArtists(periodListens, totalPlays, library),
        topSongs = rankSongs(periodListens, totalPlays, library),
    )
}

private fun rankArtists(
    listens: List<ListenRecord>,
    totalPlays: Int,
    library: Map<String, Song>,
): List<RankedItem> =
    listens
        .groupBy { it.artist.trim() }
        .map { [key, records] ->
            val newest = records.last()
            RankedItem(
                key = key,
                label = newest.artist,
                plays = records.size,
                totalMs = records.sumOf { it.durationMs },
                share = share(records.size, totalPlays),
                artwork = library[newest.sourceUrl] ?: toArtworkSong(newest),
            )
        }.sortedWith(rankByPlays())
        .take(TOP_ARTIST_LIMIT)

private fun rankSongs(
    listens: List<ListenRecord>,
    totalPlays: Int,
    library: Map<String, Song>,
): List<RankedSong> =
    listens
        .asSequence()
        .filter { it.sourceUrl.isNotBlank() }
        .groupBy { it.sourceUrl }
        .map { [sourceUrl, records] ->
            val newest = records.last()
            RankedSong(
                sourceUrl = sourceUrl,
                title = newest.title,
                artist = newest.artist,
                plays = records.size,
                totalMs = records.sumOf { it.durationMs },
                share = share(records.size, totalPlays),
                artwork = library[sourceUrl] ?: toArtworkSong(newest),
            )
        }.sortedWith(compareByDescending<RankedSong> { it.plays }.thenByDescending { it.totalMs })
        .take(TOP_SONG_LIMIT)
        .toList()

private fun rankByPlays(): Comparator<RankedItem> =
    compareByDescending<RankedItem> { it.plays }
        .thenByDescending { it.totalMs }

private fun share(
    plays: Int,
    totalPlays: Int,
): Float = if (totalPlays == 0) 0f else plays.toFloat() / totalPlays

private fun toArtworkSong(record: ListenRecord): Song =
    Song(
        title = record.title,
        artist = record.artist,
        sourceUrl = record.sourceUrl,
        album = record.album,
        duration = record.durationMs,
    )
