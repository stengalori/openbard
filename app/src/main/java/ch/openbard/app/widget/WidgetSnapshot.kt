package ch.openbard.app.widget

internal data class WidgetSnapshot(
    val title: String,
    val artist: String,
    val isPlaying: Boolean,
    val hasSong: Boolean,
)

internal enum class WidgetCommand(
    val action: String,
) {
    Previous("previous"),
    Toggle("toggle"),
    Next("next"),
}

internal fun widgetSnapshotOf(
    title: String?,
    artist: String?,
    isPlaying: Boolean,
    hasSong: Boolean,
    emptyTitle: String,
): WidgetSnapshot =
    if (hasSong) {
        WidgetSnapshot(
            title = title.orEmpty(),
            artist = artist.orEmpty(),
            isPlaying = isPlaying,
            hasSong = true,
        )
    } else {
        WidgetSnapshot(
            title = emptyTitle,
            artist = "",
            isPlaying = false,
            hasSong = false,
        )
    }
