package ch.openbard.app.stats

import ch.openbard.app.model.ListenRecord
import ch.openbard.app.model.Song
import java.time.ZoneId

class StatsRepository(
    private val zone: ZoneId,
) {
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
        fun system(): StatsRepository = StatsRepository(ZoneId.systemDefault())
    }
}
