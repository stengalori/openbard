package ch.openbard.app.ui.composables

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewDynamicColors
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewScreenSizes
import androidx.compose.ui.unit.dp
import ch.openbard.app.R
import ch.openbard.app.extensions.toHhMmSs
import ch.openbard.app.model.Song
import ch.openbard.app.ui.theme.OpenBardTheme
import kotlin.time.DurationUnit
import kotlin.time.toDuration

private const val ARTWORK_SIZE_PX = 384
private val CardPadding = 12.dp
private val CardSpacing = 12.dp
private val MetaSpacing = 4.dp

@Composable
fun SongGridCard(
    song: Song,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {},
) {
    Card(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors =
            CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(modifier = Modifier.padding(CardPadding)) {
            AlbumArt(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f),
                uri = song.sourceUrl,
                albumId = song.albumId,
                requestSizePx = ARTWORK_SIZE_PX,
                shape = MaterialTheme.shapes.large,
                contentDescription = stringResource(R.string.album_art, song.title),
            )

            Spacer(Modifier.height(CardSpacing))

            Text(
                text = song.title,
                style = MaterialTheme.typography.titleMediumEmphasized,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = song.artist,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            Spacer(Modifier.height(MetaSpacing))
            Text(
                text =
                    song.duration
                        ?.toDuration(DurationUnit.MILLISECONDS)
                        ?.toHhMmSs()
                        .orEmpty(),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private val PreviewSong =
    Song(
        title = "Test Song",
        artist = "Test Artist",
        sourceUrl = "http://example.com",
        duration = 180000,
    )

@Composable
@Preview
@PreviewLightDark
@PreviewDynamicColors
@PreviewScreenSizes
private fun Preview() {
    OpenBardTheme {
        SongGridCard(PreviewSong)
    }
}
