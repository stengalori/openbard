package ch.openbard.app.ui.stats

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewDynamicColors
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import ch.openbard.app.R
import ch.openbard.app.stats.RankedItem
import ch.openbard.app.stats.RankedSong
import ch.openbard.app.ui.composables.AlbumArt
import ch.openbard.app.ui.theme.OpenBardTheme

private const val ARTWORK_SIZE_PX = 512
private const val BAR_SPRING_STIFFNESS = 380f
private const val PERCENT_MULTIPLIER = 100
private const val RANK_OFFSET = 3
private const val RANK_ONE = 1

private val RankWidth = 26.dp
private val RankSpacing = 10.dp
private val ArtSize = 44.dp
private val BarHeight = 6.dp
private val BarSpacing = 6.dp
private val SectionSpacing = 14.dp

@Composable
internal fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
internal fun ArtistRow(
    rank: Int,
    item: RankedItem,
    modifier: Modifier = Modifier,
) {
    val artwork = item.artwork
    val progress by
        animateFloatAsState(
            targetValue = item.share.coerceIn(0f, 1f),
            animationSpec =
                spring(
                    stiffness = BAR_SPRING_STIFFNESS,
                    dampingRatio = Spring.DampingRatioNoBouncy,
                ),
            label = "artistBar",
        )
    Row(
        modifier = modifier.fillMaxWidth().padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RankNumber(rank)
        AlbumArt(
            modifier = Modifier.size(ArtSize),
            uri = artwork?.sourceUrl,
            albumId = artwork?.albumId ?: 0L,
            requestSizePx = ARTWORK_SIZE_PX,
            shape = CircleShape,
            contentDescription = null,
        )
        Spacer(Modifier.width(RankSpacing))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = item.label.ifBlank { stringResource(R.string.unknown_artist) },
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(BarSpacing))
                Text(
                    text =
                        stringResource(
                            R.string.stats_plays_of,
                            item.plays,
                            (item.share * PERCENT_MULTIPLIER).toInt(),
                        ),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(BarSpacing))
            ShareBar(fraction = progress)
        }
    }
}

@Composable
internal fun SongRow(
    rank: Int,
    item: RankedSong,
    modifier: Modifier = Modifier,
) {
    val artwork = item.artwork
    val progress by
        animateFloatAsState(
            targetValue = item.share.coerceIn(0f, 1f),
            animationSpec =
                spring(
                    stiffness = BAR_SPRING_STIFFNESS,
                    dampingRatio = Spring.DampingRatioNoBouncy,
                ),
            label = "songBar",
        )
    Row(
        modifier = modifier.fillMaxWidth().padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RankNumber(rank)
        AlbumArt(
            modifier = Modifier.size(ArtSize),
            uri = artwork?.sourceUrl,
            albumId = artwork?.albumId ?: 0L,
            requestSizePx = ARTWORK_SIZE_PX,
            shape = MaterialTheme.shapes.small,
            contentDescription = null,
        )
        Spacer(Modifier.width(RankSpacing))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = item.artist,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.width(BarSpacing))
                Text(
                    text =
                        pluralStringResource(
                            R.plurals.stats_play_count,
                            item.plays,
                            item.plays,
                        ),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(BarSpacing))
            ShareBar(fraction = progress)
        }
    }
}

@Composable
internal fun ShareBar(fraction: Float) {
    Box(
        modifier =
            Modifier
                .fillMaxWidth()
                .height(BarHeight)
                .clip(RoundedCornerShape(BarHeight))
                .background(MaterialTheme.colorScheme.surfaceVariant),
    ) {
        Box(
            modifier =
                Modifier
                    .fillMaxWidth(fraction.coerceIn(0f, 1f))
                    .height(BarHeight)
                    .clip(RoundedCornerShape(BarHeight))
                    .background(MaterialTheme.colorScheme.primary),
        )
    }
}

@Composable
internal fun RankNumber(rank: Int) {
    val displayRank = rank + RANK_ONE
    Text(
        text = displayRank.toString(),
        style = MaterialTheme.typography.labelLarge,
        color =
            if (displayRank <= RANK_OFFSET) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
        modifier = Modifier.width(RankWidth),
    )
}

@Composable
internal fun DeleteYearSection(
    year: Int,
    onRequestDelete: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth().padding(top = SectionSpacing),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        DeleteYearButton(year = year, onClick = { onRequestDelete(year) })
    }
}

@Composable
internal fun DeleteYearButton(
    year: Int,
    onClick: () -> Unit,
) {
    OutlinedButton(
        onClick = onClick,
        colors =
            ButtonDefaults.outlinedButtonColors(
                contentColor = MaterialTheme.colorScheme.error,
            ),
    ) {
        Text(text = stringResource(R.string.stats_delete_year, year))
    }
}

private val PreviewItem =
    RankedItem(
        key = "artist",
        label = "Test Artist",
        plays = 42,
        totalMs = 12_000L,
        share = 0.42f,
        artwork = null,
    )

private val PreviewSong =
    RankedSong(
        sourceUrl = "content://media/external/audio/media/test",
        title = "Test Song",
        artist = "Test Artist",
        plays = 21,
        totalMs = 6_000L,
        share = 0.21f,
        artwork = null,
    )

@Composable
@Preview
@PreviewLightDark
@PreviewDynamicColors
private fun ArtistRowPreview() {
    OpenBardTheme {
        ArtistRow(rank = 0, item = PreviewItem)
    }
}

@Composable
@Preview
@PreviewLightDark
@PreviewDynamicColors
private fun SongRowPreview() {
    OpenBardTheme {
        SongRow(rank = 0, item = PreviewSong)
    }
}

@Composable
@Preview
@PreviewLightDark
@PreviewDynamicColors
private fun DeleteYearPreview() {
    OpenBardTheme {
        DeleteYearSection(year = 2025, onRequestDelete = {})
    }
}
