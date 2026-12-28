package ch.openbard.app.time

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneId

class AppTimeTest {
    private fun timeAt(
        instant: String,
        zone: ZoneId,
    ): AppTime = AppTime(Clock.fixed(Instant.parse(instant), zone), zone)

    @Test
    fun `current year is the local year in the configured zone`() {
        val zurich = ZoneId.of("Europe/Zurich")

        assertEquals(2025, timeAt("2025-12-31T22:59:00Z", zurich).currentYear())
        assertEquals(2026, timeAt("2025-12-31T23:00:00Z", zurich).currentYear())
    }

    @Test
    fun `current year depends on the zone around the boundary`() {
        val utc = ZoneId.of("UTC")
        val losAngeles = ZoneId.of("America/Los_Angeles")

        assertEquals(2026, timeAt("2026-01-01T00:30:00Z", utc).currentYear())
        assertEquals(2025, timeAt("2026-01-01T00:30:00Z", losAngeles).currentYear())
    }

    @Test
    fun `now returns the instant from the configured clock`() {
        val zone = ZoneId.of("UTC")
        val instant = "2026-06-15T12:00:00Z"

        assertEquals(Instant.parse(instant), timeAt(instant, zone).now())
    }

    @Test
    fun `zone is the configured zone`() {
        val zone = ZoneId.of("Europe/Zurich")

        assertEquals(zone, timeAt("2026-01-01T00:00:00Z", zone).zone)
    }
}
