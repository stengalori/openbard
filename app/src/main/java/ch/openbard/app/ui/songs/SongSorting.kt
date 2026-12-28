package ch.openbard.app.ui.songs

import ch.openbard.app.model.Song

private val songEntryComparator =
    compareBy<Map.Entry<String, Song>, String>(String.CASE_INSENSITIVE_ORDER) { it.value.title }
        .thenBy(String.CASE_INSENSITIVE_ORDER) { it.value.artist }
        .thenBy { it.key }

internal fun Map<String, Song>.sortedByTitle(): Map<String, Song> =
    entries
        .sortedWith(songEntryComparator)
        .associateTo(LinkedHashMap()) { it.key to it.value }
