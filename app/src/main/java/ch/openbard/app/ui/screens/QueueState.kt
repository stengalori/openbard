package ch.openbard.app.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import ch.openbard.app.player.activeQueueOrder
import ch.openbard.app.redux.Song

@Immutable
internal data class QueueEntry(
    val id: String,
    val playlistIndex: Int,
    val mediaId: String,
    val title: String,
    val artist: String,
    val sourceUrl: String,
    val song: Song?,
)

@Immutable
internal data class QueueRowModel(
    val id: String,
    val title: String,
    val artist: String,
    val song: Song?,
    val isCurrent: Boolean,
    val isPast: Boolean,
)

internal data class QueueSnapshot(
    val entries: List<QueueEntry>,
    val currentPlaylistIndex: Int,
) {
    companion object {
        val Empty = QueueSnapshot(emptyList(), C.INDEX_UNSET)
    }
}

@Composable
internal fun rememberQueueSnapshot(
    player: Player?,
    songs: Map<Long, Song>,
): QueueSnapshot {
    val revision = remember(player) { mutableIntStateOf(0) }

    DisposableEffect(player) {
        if (player == null) {
            onDispose {}
        } else {
            val listener =
                object : Player.Listener {
                    override fun onEvents(
                        player: Player,
                        events: Player.Events,
                    ) {
                        val relevant =
                            events.containsAny(
                                Player.EVENT_TIMELINE_CHANGED,
                                Player.EVENT_MEDIA_ITEM_TRANSITION,
                                Player.EVENT_SHUFFLE_MODE_ENABLED_CHANGED,
                                Player.EVENT_REPEAT_MODE_CHANGED,
                                Player.EVENT_AVAILABLE_COMMANDS_CHANGED,
                            )
                        if (relevant) {
                            revision.intValue += 1
                        }
                    }
                }
            player.addListener(listener)
            revision.intValue += 1
            onDispose {
                player.removeListener(listener)
            }
        }
    }

    val snapshot by remember(player, songs) {
        derivedStateOf {
            revision.intValue
            player.toQueueSnapshot(songs)
        }
    }
    return snapshot
}

private fun Player?.toQueueSnapshot(songs: Map<Long, Song>): QueueSnapshot {
    if (this == null) return QueueSnapshot.Empty

    val order = activeQueueOrder()
    val mediaItems = List(mediaItemCount) { getMediaItemAt(it) }
    val entryIds = buildEntryIds(mediaItems)
    val songsByUrl = songs.values.associateBy { it.sourceUrl }
    val entries =
        order.mapNotNull { index ->
            val mediaItem = mediaItems.getOrNull(index) ?: return@mapNotNull null
            mediaItem.toQueueEntry(index, entryIds[index], songsByUrl)
        }
    return QueueSnapshot(
        entries = entries,
        currentPlaylistIndex = currentMediaItemIndex,
    )
}

private fun buildEntryIds(mediaItems: List<MediaItem>): List<String> {
    val occurrences = mutableMapOf<String, Int>()
    return mediaItems.map { mediaItem ->
        val mediaId = mediaItem.mediaId
        val occurrence = occurrences.getOrDefault(mediaId, 0)
        occurrences[mediaId] = occurrence + 1
        if (occurrence == 0) mediaId else "$mediaId#$occurrence"
    }
}

private fun MediaItem.toQueueEntry(
    playlistIndex: Int,
    id: String,
    songsByUrl: Map<String, Song>,
): QueueEntry =
    QueueEntry(
        id = id,
        playlistIndex = playlistIndex,
        mediaId = mediaId,
        title = mediaMetadata.title?.toString().orEmpty(),
        artist = mediaMetadata.artist?.toString().orEmpty(),
        sourceUrl = mediaId,
        song = songsByUrl[mediaId],
    )
