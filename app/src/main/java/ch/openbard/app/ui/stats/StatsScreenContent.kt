package ch.openbard.app.ui.stats

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewDynamicColors
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewScreenSizes
import androidx.compose.ui.unit.dp
import ch.openbard.app.R
import ch.openbard.app.stats.RankedItem
import ch.openbard.app.stats.RankedSong
import ch.openbard.app.stats.StatsSummary
import ch.openbard.app.stats.allTimePeriod
import ch.openbard.app.stats.yearPeriod
import ch.openbard.app.ui.composables.EmptyStateShape
import ch.openbard.app.ui.composables.ExpressiveEmptyState
import ch.openbard.app.ui.theme.OpenBardTheme
import java.time.ZoneId

private const val PREVIEW_TOP_SONGS = 20
private const val PREVIEW_TOP_ARTISTS = 10
private const val PREVIEW_BASE_PLAYS = 40
private const val PREVIEW_PLAYS_STEP = 3
private const val PREVIEW_SONG_BASE_PLAYS = 25
private const val PREVIEW_TRACK_MS = 180_000L
private const val PREVIEW_TOTAL_PLAYS = 100
private const val PREVIEW_TOTAL_MS = 18_000_000L

private val ScreenPadding = 16.dp
private val HeroSpacing = 16.dp
private val TinySpacing = 4.dp
private val DeleteTopSpacing = 24.dp
private val MaxContentWidth = 960.dp
private val YearTitleSpacing = 4.dp
private val ScreenTopPadding = 8.dp

@Composable
fun StatsScreen(
    summary: StatsSummary,
    hasListens: Boolean,
    onBack: () -> Unit,
    onRequestDeleteYear: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val heroArtwork = summary.topSongs.firstOrNull()?.artwork
    Column(
        modifier =
            modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        StatsTopBar(onBack = onBack, year = summary.period.year)
        if (!hasListens || summary.totalPlays == 0) {
            ExpressiveEmptyState(
                title = stringResource(R.string.stats_empty_title),
                supporting = stringResource(R.string.stats_empty_supporting),
                iconRes = R.drawable.ic_stats,
                shape = EmptyStateShape.Sunny,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Column(
                modifier =
                    Modifier
                        .widthIn(max = MaxContentWidth)
                        .fillMaxWidth()
                        .padding(
                            start = ScreenPadding,
                            end = ScreenPadding,
                            top = ScreenTopPadding,
                        ),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                HeroArtwork(song = heroArtwork)
                Spacer(Modifier.height(HeroSpacing))
                HeroSummary(summary = summary, modifier = Modifier.fillMaxWidth())
            }
            Spacer(Modifier.height(HeroSpacing))
            AnimatedContent(
                targetState = summary,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "StatsSummary",
            ) { current ->
                StatsList(
                    summary = current,
                    onRequestDeleteYear = onRequestDeleteYear,
                )
            }
        }
    }
}

@Composable
private fun StatsTopBar(
    onBack: () -> Unit,
    year: Int?,
) {
    Row(
        modifier =
            Modifier
                .widthIn(max = MaxContentWidth)
                .fillMaxWidth()
                .padding(horizontal = TinySpacing, vertical = ScreenTopPadding),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack) {
            Icon(
                painter = painterResource(R.drawable.ic_arrow_back),
                contentDescription = stringResource(R.string.back),
            )
        }
        Column(modifier = Modifier.padding(start = YearTitleSpacing)) {
            Text(
                text = stringResource(R.string.stats_title),
                style = MaterialTheme.typography.titleLarge,
            )
            if (year != null) {
                Text(
                    text = year.toString(),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun StatsList(
    summary: StatsSummary,
    onRequestDeleteYear: (Int) -> Unit,
) {
    LazyColumn(
        modifier =
            Modifier
                .fillMaxSize()
                .widthIn(max = MaxContentWidth),
        contentPadding =
            PaddingValues(
                start = ScreenPadding,
                end = ScreenPadding,
                bottom = ScreenPadding,
            ),
        verticalArrangement = Arrangement.spacedBy(HeroSpacing),
    ) {
        statsSections(summary, onRequestDeleteYear)
    }
}

private fun LazyListScope.statsSections(
    summary: StatsSummary,
    onRequestDeleteYear: (Int) -> Unit,
) {
    item(key = "artists-title") {
        SectionTitle(stringResource(R.string.stats_top_artists))
    }
    itemsIndexed(
        items = summary.topArtists,
        key = { index, item -> "artist-$index-${item.key}" },
    ) { index, item ->
        ArtistRow(rank = index, item = item)
    }
    item(key = "songs-title") {
        SectionTitle(stringResource(R.string.stats_top_songs))
    }
    itemsIndexed(
        items = summary.topSongs,
        key = { index, item -> "song-$index-${item.sourceUrl}" },
    ) { index, item ->
        SongRow(rank = index, item = item)
    }
    val year = summary.period.year
    if (year != null) {
        item(key = "delete-year") {
            DeleteYearSection(
                year = year,
                onRequestDelete = onRequestDeleteYear,
                modifier = Modifier.padding(top = DeleteTopSpacing),
            )
        }
    }
}

@Suppress("MagicNumber")
internal fun previewSummary(): StatsSummary {
    val year = 2025
    val period = yearPeriod(year, ZoneId.of("UTC"))
    val artists =
        List(PREVIEW_TOP_ARTISTS) { index ->
            val plays = PREVIEW_BASE_PLAYS - index * PREVIEW_PLAYS_STEP
            RankedItem(
                key = "artist-$index",
                label = "Artist ${index + 1}",
                plays = plays,
                totalMs = plays * PREVIEW_TRACK_MS,
                share = plays.toFloat() / PREVIEW_TOTAL_PLAYS,
            )
        }
    val songs =
        List(PREVIEW_TOP_SONGS) { index ->
            val plays = PREVIEW_SONG_BASE_PLAYS - index
            RankedSong(
                sourceUrl = "content://media/external/audio/media/${index + 1}",
                title = "Song ${index + 1}",
                artist = "Artist ${index % PREVIEW_TOP_ARTISTS + 1}",
                plays = plays,
                totalMs = plays * PREVIEW_TRACK_MS,
                share = plays.toFloat() / PREVIEW_TOTAL_PLAYS,
                artwork = null,
            )
        }
    return StatsSummary(
        period = period,
        totalPlays = PREVIEW_TOTAL_PLAYS,
        totalMs = PREVIEW_TOTAL_MS,
        topArtists = artists,
        topSongs = songs,
    )
}

@Composable
@Preview(showBackground = true, showSystemUi = true)
@PreviewScreenSizes
@PreviewLightDark
@PreviewDynamicColors
private fun StatsPreview() {
    OpenBardTheme {
        StatsScreen(
            summary = previewSummary(),
            hasListens = true,
            onBack = {},
            onRequestDeleteYear = {},
        )
    }
}

@Composable
@Preview(showBackground = true, showSystemUi = true)
@PreviewLightDark
private fun StatsEmptyPreview() {
    OpenBardTheme {
        StatsScreen(
            summary =
                StatsSummary(
                    period = allTimePeriod(),
                    totalPlays = 0,
                    totalMs = 0,
                    topArtists = emptyList(),
                    topSongs = emptyList(),
                ),
            hasListens = false,
            onBack = {},
            onRequestDeleteYear = {},
        )
    }
}
