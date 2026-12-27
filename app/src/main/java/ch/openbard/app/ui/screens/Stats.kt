package ch.openbard.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.ToggleButtonSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import ch.openbard.app.R
import ch.openbard.app.redux.AppState
import ch.openbard.app.redux.reducers.StatsReducer
import ch.openbard.app.stats.StatsSummary
import ch.openbard.app.stats.allTimePeriod
import ch.openbard.app.stats.availableYears
import ch.openbard.app.stats.computeStats
import ch.openbard.app.stats.yearPeriod
import ch.openbard.app.ui.stats.StatsScreen
import ch.openbard.app.ui.theme.ArtworkTheme
import ch.smoca.redux.Action
import java.time.ZoneId

private const val NO_YEAR_SELECTION = Int.MIN_VALUE
private val SelectorSpacing = 8.dp
private val SelectorPadding = 8.dp

@Composable
fun Stats(
    state: AppState,
    dispatch: (Action) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val zone = remember { ZoneId.systemDefault() }
    val listens = state.stats.listens
    val years = remember(listens, zone) { availableYears(listens, zone) }
    var selectedYear by rememberSaveable { mutableStateOf(NO_YEAR_SELECTION) }
    val effectiveYear =
        when {
            selectedYear == NO_YEAR_SELECTION -> null
            selectedYear in years -> selectedYear
            else -> years.firstOrNull()
        }
    val period = effectiveYear?.let { yearPeriod(it, zone) } ?: allTimePeriod()
    val summary: StatsSummary =
        remember(listens, period, state.songs) {
            computeStats(
                listens = listens,
                period = period,
                library = state.songs,
            )
        }
    val heroArtwork = summary.topSongs.firstOrNull()?.artwork
    ArtworkTheme(
        uri = heroArtwork?.sourceUrl,
        albumId = heroArtwork?.albumId ?: 0L,
    ) {
        Column(
            modifier =
                modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.surface)
                    .windowInsetsPadding(WindowInsets.safeDrawing),
        ) {
            PeriodSelector(
                years = years,
                selectedYear = effectiveYear,
                onSelectYear = { selectedYear = it ?: NO_YEAR_SELECTION },
            )
            StatsScreen(
                summary = summary,
                hasListens = listens.isNotEmpty(),
                onBack = onBack,
                onRequestDeleteYear = { year ->
                    val deletePeriod = yearPeriod(year, zone)
                    dispatch(
                        StatsReducer.StatsAction.DeleteYear(
                            fromUtcMillis = deletePeriod.startUtcMillis,
                            toUtcMillis = deletePeriod.endUtcMillis,
                        ),
                    )
                },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun PeriodSelector(
    years: List<Int>,
    selectedYear: Int?,
    onSelectYear: (Int?) -> Unit,
) {
    val options: List<Int?> = remember(years) { listOf<Int?>(null) + years }
    val listState = rememberLazyListState()
    val selectedIndex = options.indexOf(selectedYear).coerceAtLeast(0)
    LaunchedEffect(selectedIndex) {
        if (selectedIndex in options.indices) {
            listState.animateScrollToItem(selectedIndex)
        }
    }
    LazyRow(
        state = listState,
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = SelectorPadding, vertical = SelectorPadding),
        horizontalArrangement = Arrangement.spacedBy(SelectorSpacing),
    ) {
        items(options, key = { it ?: NO_YEAR_SELECTION }) { year ->
            PeriodOption(
                label = year?.toString() ?: stringResource(R.string.stats_all_time),
                selected = year == selectedYear,
                onClick = { onSelectYear(year) },
            )
        }
    }
}

@Composable
private fun PeriodOption(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    ToggleButton(
        checked = selected,
        onCheckedChange = { onClick() },
        shapes = ToggleButtonDefaults.shapesFor(ToggleButtonSize.Medium),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
        )
    }
}
