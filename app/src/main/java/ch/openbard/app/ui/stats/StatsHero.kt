package ch.openbard.app.ui.stats

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewDynamicColors
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import ch.openbard.app.R
import ch.openbard.app.extensions.toHoursMinutes
import ch.openbard.app.model.Song
import ch.openbard.app.stats.StatsSummary
import ch.openbard.app.stats.allTimePeriod
import ch.openbard.app.ui.composables.AlbumArt
import ch.openbard.app.ui.theme.OpenBardTheme
import kotlin.time.DurationUnit
import kotlin.time.toDuration

private const val PLAYER_ARTWORK_SIZE_PX = 512
private const val HERO_COUNT_DURATION_MS = 900
private val CountGap = 4.dp
private val HeroArtMaxSize = 280.dp
private val HeroSpacing = 16.dp

@Composable
internal fun Hero(
    summary: StatsSummary,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        HeroArtwork(song = summary.topArtists.maxByOrNull { it.plays }?.artwork)
        Spacer(Modifier.height(HeroSpacing))
        HeroSummary(summary = summary)
    }
}

@Composable
private fun HeroArtwork(
    song: Song?,
    modifier: Modifier = Modifier,
) {
    val artwork = song ?: return
    AlbumArt(
        modifier =
            modifier
                .widthIn(max = HeroArtMaxSize)
                .fillMaxWidth()
                .aspectRatio(1f),
        uri = artwork.sourceUrl,
        albumId = artwork.albumId,
        requestSizePx = PLAYER_ARTWORK_SIZE_PX,
        shape = MaterialTheme.shapes.extraLarge,
        contentDescription = stringResource(R.string.album_art, artwork.title),
    )
}

@Composable
private fun HeroSummary(
    summary: StatsSummary,
    modifier: Modifier = Modifier,
) {
    val fraction = remember(summary.totalMs) { Animatable(0f) }
    LaunchedEffect(summary.totalMs) {
        fraction.snapTo(0f)
        fraction.animateTo(1f, tween(HERO_COUNT_DURATION_MS))
    }
    val totalMs = summary.totalMs
    val displayMs = (totalMs * fraction.value).toLong()
    val shown =
        remember(displayMs) {
            displayMs.toDuration(DurationUnit.MILLISECONDS).toHoursMinutes()
        }
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = stringResource(R.string.stats_title),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Text(
            text = shown,
            style = MaterialTheme.typography.displaySmall,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(CountGap))
        Text(
            text =
                pluralStringResource(
                    R.plurals.stats_play_count,
                    summary.totalPlays,
                    summary.totalPlays,
                ),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
@Preview
@PreviewLightDark
@PreviewDynamicColors
private fun HeroPreview() {
    OpenBardTheme {
        Hero(
            summary =
                StatsSummary(
                    period = allTimePeriod(),
                    totalPlays = 123,
                    totalMs = 12_345_000L,
                    topArtists = emptyList(),
                    topSongs = emptyList(),
                ),
        )
    }
}
