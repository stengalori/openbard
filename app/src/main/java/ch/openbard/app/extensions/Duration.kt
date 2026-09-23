package ch.openbard.app.extensions

import kotlin.time.Duration

private fun Number.twoDigits(): String = toString().padStart(2, '0')

fun Duration.toHhMmSs(): String =
    toComponents { hours, minutes, seconds, _ ->
        "${hours.twoDigits()}:${minutes.twoDigits()}:${seconds.twoDigits()}"
    }
