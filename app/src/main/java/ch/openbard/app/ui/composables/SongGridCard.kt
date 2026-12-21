package ch.openbard.app.ui.composables

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewDynamicColors
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewScreenSizes
import androidx.compose.ui.unit.dp
import ch.openbard.app.R
import ch.openbard.app.extensions.toHhMmSs
import ch.openbard.app.redux.Song
import ch.openbard.app.ui.theme.OpenBardTheme
import kotlin.time.DurationUnit
import kotlin.time.toDuration

@Composable
fun SongGridCard(
    song: Song,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {},
) {
    val shape = MaterialTheme.shapes.large

    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .clip(shape)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = ripple(focusRingShape = shape),
                    onClickLabel = stringResource(R.string.play_song, song.title),
                    role = Role.Button,
                    onClick = onClick,
                ).animateContentSize(
                    animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
                ).padding(8.dp),
    ) {
        AlbumArt(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f),
            uri = song.artworkUrl,
            shape = shape,
            contentDescription = stringResource(R.string.album_art, song.title),
        )

        Spacer(Modifier.height(8.dp))

        Text(
            text = song.title,
            style = MaterialTheme.typography.titleMedium,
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

        song.duration?.let { duration ->
            Spacer(Modifier.height(4.dp))
            Text(
                text = duration.toDuration(DurationUnit.MILLISECONDS).toHhMmSs(),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
@Preview
@PreviewLightDark
@PreviewDynamicColors
@PreviewScreenSizes
private fun Preview() {
    OpenBardTheme {
        SongGridCard(
            Song(
                title = "Test Song",
                artist = "Test Artist",
                sourceUrl = "http://example.com",
                duration = 180000,
            ),
        )
    }
}
