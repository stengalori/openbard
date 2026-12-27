package ch.openbard.app.extensions

import kotlin.time.Duration

private fun Int.twoDigits(): String = toString().padStart(2, '0')

@Suppress("MagicNumber")
fun Duration.toHoursMinutes(): String =
    toComponents { hours, minutes, _, _ ->
        if (hours > 0) {
            "${hours}h ${minutes}m"
        } else {
            "${minutes}m"
        }
    }

fun Duration.toHhMmSs(): String =
    toComponents { hours, minutes, seconds, _ ->
        if (hours > 0) {
            "$hours:${minutes.twoDigits()}:${seconds.twoDigits()}"
        } else {
            "$minutes:${seconds.twoDigits()}"
        }
    }
