package ch.openbard.app.extensions

import kotlin.time.Duration

private fun Int.twoDigits(): String = toString().padStart(2, '0')

fun Duration.toHhMmSs(): String =
    toComponents { hours, minutes, seconds, _ ->
        if (hours > 0) {
            "$hours:${minutes.twoDigits()}:${seconds.twoDigits()}"
        } else {
            "$minutes:${seconds.twoDigits()}"
        }
    }
