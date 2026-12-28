package ch.openbard.app.time

import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

class AppTime(
    private val clock: Clock = Clock.systemUTC(),
    val zone: ZoneId = ZoneId.systemDefault(),
) {
    fun now(): Instant = clock.instant()

    fun currentYear(): Int = LocalDate.now(clock.withZone(zone)).year
}
