package ch.openbard.app.stats

import ch.openbard.app.model.ListenRecord
import ch.openbard.app.model.Song
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime

data class StatsPeriod(
    val startUtcMillis: Long,
    val endUtcMillis: Long,
    val year: Int?,
)

data class RankedItem(
    val key: String,
    val label: String,
    val plays: Int,
    val totalMs: Long,
    val share: Float,
    val artwork: Song? = null,
)

data class RankedSong(
    val sourceUrl: String,
    val title: String,
    val artist: String,
    val plays: Int,
    val totalMs: Long,
    val share: Float,
    val artwork: Song?,
)

data class StatsSummary(
    val period: StatsPeriod,
    val totalPlays: Int,
    val totalMs: Long,
    val topArtists: List<RankedItem>,
    val topSongs: List<RankedSong>,
)

@Suppress("MaxLineLength")
fun allTimePeriod(): StatsPeriod = StatsPeriod(startUtcMillis = 0L, endUtcMillis = Long.MAX_VALUE, year = null)

fun yearPeriod(
    year: Int,
    zone: ZoneId,
): StatsPeriod {
    val start = ZonedDateTime.of(year, 1, 1, 0, 0, 0, 0, zone).toInstant().toEpochMilli()
    val end = ZonedDateTime.of(year + 1, 1, 1, 0, 0, 0, 0, zone).toInstant().toEpochMilli()
    return StatsPeriod(startUtcMillis = start, endUtcMillis = end, year = year)
}

fun availableYears(
    listens: List<ListenRecord>,
    zone: ZoneId,
): List<Int> =
    listens
        .asSequence()
        .map { it.listenedAt.toLocalYear(zone) }
        .distinct()
        .sortedDescending()
        .toList()

fun listensInPeriod(
    listens: List<ListenRecord>,
    period: StatsPeriod,
): List<ListenRecord> =
    if (period.year == null) {
        listens
    } else {
        listens.filter { it.listenedAt in period.startUtcMillis until period.endUtcMillis }
    }

private fun Long.toLocalYear(zone: ZoneId): Int = Instant.ofEpochMilli(this).atZone(zone).year
