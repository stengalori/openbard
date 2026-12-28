package ch.openbard.app.ui.composables

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewDynamicColors
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import ch.openbard.app.R
import ch.openbard.app.model.Song
import ch.openbard.app.ui.screens.QueueRowModel
import ch.openbard.app.ui.theme.OpenBardTheme

private const val ARTWORK_SIZE_PX = 128
private val RowPaddingHorizontal = 12.dp
private val RowPaddingVertical = 8.dp
private val ArtworkSize = 48.dp
private val ContentSpacing = 12.dp
private val DragElevation = 8.dp
private val HandleTouchSize = 48.dp
private val SwipeIconPadding = 20.dp
private val PreviewSpacing = 8.dp
private const val PAST_CONTENT_ALPHA = 0.45f
private const val SWIPE_BACKGROUND_ALPHA = 0.45f
private const val SWIPE_ICON_ALPHA = 0.75f

@Composable
internal fun QueueSongRow(
    row: QueueRowModel,
    isDragging: Boolean,
    onClick: () -> Unit = {},
    handleModifier: Modifier = Modifier,
    modifier: Modifier = Modifier,
) {
    val title = row.title
    val artist = row.artist
    val song = row.song
    val isCurrent = row.isCurrent
    val isPast = row.isPast

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color =
            if (isCurrent) {
                MaterialTheme.colorScheme.secondaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceContainerLow
            },
        shadowElevation = if (isDragging) DragElevation else 0.dp,
    ) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(
                        horizontal = RowPaddingHorizontal,
                        vertical = RowPaddingVertical,
                    ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            QueueRowContent(
                title = title,
                artist = artist,
                song = song,
                isCurrent = isCurrent,
                isPast = isPast,
                onClick = onClick,
            )

            if (!isCurrent) {
                QueueDragHandle(handleModifier)
            }
        }
    }
}

@Composable
private fun RowScope.QueueRowContent(
    title: String,
    artist: String,
    song: Song?,
    isCurrent: Boolean,
    isPast: Boolean,
    onClick: () -> Unit,
) {
    val contentColor =
        when {
            isCurrent -> MaterialTheme.colorScheme.onSecondaryContainer
            isPast -> MaterialTheme.colorScheme.onSurface.copy(alpha = PAST_CONTENT_ALPHA)
            else -> MaterialTheme.colorScheme.onSurface
        }
    val supportingColor =
        when {
            isCurrent -> MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.75f)
            isPast -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = PAST_CONTENT_ALPHA)
            else -> MaterialTheme.colorScheme.onSurfaceVariant
        }

    Row(
        modifier =
            Modifier
                .weight(1f)
                .clip(MaterialTheme.shapes.medium)
                .clickable(
                    role = Role.Button,
                    onClick = onClick,
                ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AlbumArt(
            modifier =
                Modifier
                    .size(ArtworkSize)
                    .alpha(if (isPast) PAST_CONTENT_ALPHA else 1f),
            uri = song?.sourceUrl,
            albumId = song?.albumId ?: 0L,
            requestSizePx = ARTWORK_SIZE_PX,
            shape = MaterialTheme.shapes.medium,
            contentDescription = stringResource(R.string.album_art, title),
        )

        Spacer(Modifier.width(ContentSpacing))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMediumEmphasized,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = artist,
                style = MaterialTheme.typography.bodyMedium,
                color = supportingColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        if (isCurrent) {
            Icon(
                modifier = Modifier.padding(start = ContentSpacing),
                painter = painterResource(R.drawable.ic_play),
                contentDescription = stringResource(R.string.now_playing),
                tint = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
private fun QueueDragHandle(modifier: Modifier = Modifier) {
    Box(
        modifier = Modifier.size(HandleTouchSize).then(modifier),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_drag_indicator),
            contentDescription = stringResource(R.string.queue_drag_to_reorder),
        )
    }
}

@Composable
internal fun QueueSwipeBackground(modifier: Modifier = Modifier) {
    Row(
        modifier =
            modifier
                .fillMaxSize()
                .clip(MaterialTheme.shapes.large)
                .background(
                    MaterialTheme.colorScheme.errorContainer.copy(alpha = SWIPE_BACKGROUND_ALPHA),
                ),
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_delete),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = SWIPE_ICON_ALPHA),
            modifier = Modifier.padding(end = SwipeIconPadding),
        )
    }
}

private val PreviewSong =
    Song(
        title = "Test Song",
        artist = "Test Artist",
        sourceUrl = "http://example.com",
        album = "Test Album",
        albumId = 1L,
    )

private val PreviewRow =
    QueueRowModel(
        id = "1",
        title = PreviewSong.title,
        artist = PreviewSong.artist,
        song = PreviewSong,
        isCurrent = true,
        isPast = false,
    )

@Composable
@Preview
@PreviewLightDark
@PreviewDynamicColors
private fun Preview() {
    OpenBardTheme {
        Column(verticalArrangement = Arrangement.spacedBy(PreviewSpacing)) {
            QueueSongRow(
                row = PreviewRow,
                isDragging = false,
            )
            QueueSongRow(
                row = PreviewRow.copy(isCurrent = false),
                isDragging = false,
            )
            QueueSongRow(
                row = PreviewRow.copy(isCurrent = false, isPast = true),
                isDragging = false,
            )
            QueueSwipeBackground(modifier = Modifier.size(width = 320.dp, height = 64.dp))
        }
    }
}
