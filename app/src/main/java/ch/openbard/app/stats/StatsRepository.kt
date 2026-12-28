package ch.openbard.app.stats

import ch.openbard.app.model.ListenRecord
import ch.openbard.app.model.Song
import java.time.Clock
import java.time.LocalDate
import java.time.ZoneId

class StatsRepository(
    private val clock: Clock,
    private val zone: ZoneId,
) {
    val timeZone: ZoneId get() = zone

    fun currentYear(): Int = LocalDate.now(clock.withZone(zone)).year

    fun currentYearSummary(
        listens: List<ListenRecord>,
        library: Map<String, Song>,
    ): StatsSummary? {
        val summary = summary(listens, library, year = currentYear())
        return summary.takeIf { it.totalPlays > 0 }
    }

    fun summary(
        listens: List<ListenRecord>,
        library: Map<String, Song>,
        year: Int?,
    ): StatsSummary =
        computeStats(
            listens = listens,
            period = year?.let { yearPeriod(it, zone) } ?: allTimePeriod(),
            library = library,
        )

    fun availableYears(listens: List<ListenRecord>): List<Int> = availableYears(listens, zone)

    fun yearPeriod(year: Int): StatsPeriod = yearPeriod(year, zone)

    companion object {
        fun system(): StatsRepository = StatsRepository(Clock.systemUTC(), ZoneId.systemDefault())
    }
}
