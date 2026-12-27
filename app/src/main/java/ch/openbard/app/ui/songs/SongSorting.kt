package ch.openbard.app.ui.songs

import ch.openbard.app.redux.Song

private val songEntryComparator =
    compareBy<Map.Entry<Long, Song>, String>(String.CASE_INSENSITIVE_ORDER) { it.value.title }
        .thenBy(String.CASE_INSENSITIVE_ORDER) { it.value.artist }
        .thenBy { it.key }

internal fun Map<Long, Song>.sortedByTitle(): Map<Long, Song> =
    entries
        .sortedWith(songEntryComparator)
        .associateTo(LinkedHashMap()) { it.key to it.value }
