package ch.openbard.app.ui.preview

import ch.openbard.app.model.Song

private const val EXAMPLE_URI = "content://media/external/audio/media/"

internal val PreviewSongs: Map<String, Song> =
    listOf(
        Song(
            title = "First Song",
            artist = "Test Artist",
            sourceUrl = "${EXAMPLE_URI}1",
            album = "First Album",
            albumId = 1L,
            duration = 180_000L,
            trackNumber = 1,
        ),
        Song(
            title = "Second Song",
            artist = "Test Artist",
            sourceUrl = "${EXAMPLE_URI}2",
            album = "First Album",
            albumId = 1L,
            duration = 214_000L,
            trackNumber = 2,
        ),
        Song(
            title = "Third Song",
            artist = "Second Artist",
            sourceUrl = "${EXAMPLE_URI}3",
            album = "Second Album",
            albumId = 2L,
            duration = 195_000L,
            trackNumber = 1,
        ),
    ).associateBy { song -> song.sourceUrl }
