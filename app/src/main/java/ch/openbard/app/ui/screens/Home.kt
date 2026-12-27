package ch.openbard.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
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
import ch.openbard.app.extensions.toHoursMinutes
import ch.openbard.app.redux.AppState
import ch.openbard.app.stats.StatsSummary
import ch.openbard.app.stats.computeStats
import ch.openbard.app.stats.yearPeriod
import ch.openbard.app.ui.theme.OpenBardTheme
import java.time.LocalDate
import java.time.ZoneId
import kotlin.time.DurationUnit
import kotlin.time.toDuration

private val ScreenPadding = 16.dp
private val SectionSpacing = 16.dp
private val CardPadding = 20.dp
private val CardTitleSpacing = 8.dp
private val CardDetailSpacing = 4.dp
private val StatsIconSize = 28.dp
private val MaxContentWidth = 960.dp

@Composable
fun Home(
    state: AppState,
    onOpenStats: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val zone = remember { ZoneId.systemDefault() }
    val summary =
        remember(state.stats, state.songs, zone) { state.toCurrentYearSummary(zone) }
    HomeContent(
        summary = summary,
        onOpenStats = onOpenStats,
        modifier = modifier,
    )
}

@Composable
private fun HomeContent(
    summary: StatsSummary?,
    onOpenStats: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier =
            modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(ScreenPadding),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier.widthIn(max = MaxContentWidth).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(SectionSpacing),
        ) {
            Text(
                text = stringResource(R.string.home_title),
                style = MaterialTheme.typography.headlineMedium,
            )
            StatsCard(summary = summary, onClick = onOpenStats)
            Text(
                text = stringResource(R.string.home_supporting),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun StatsCard(
    summary: StatsSummary?,
    onClick: () -> Unit,
) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        colors =
            CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer,
            ),
    ) {
        Column(modifier = Modifier.padding(CardPadding)) {
            Icon(
                painter = painterResource(R.drawable.ic_stats),
                contentDescription = null,
                modifier = Modifier.size(StatsIconSize),
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
            )
            Spacer(Modifier.height(CardTitleSpacing))
            Text(
                text = stringResource(R.string.home_stats_card_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
            val year = summary?.period?.year
            if (summary != null && year != null && summary.totalPlays > 0) {
                Spacer(Modifier.height(CardDetailSpacing))
                Text(
                    text =
                        stringResource(
                            R.string.stats_year_summary,
                            year,
                            summary.totalMs.toDuration(DurationUnit.MILLISECONDS).toHoursMinutes(),
                        ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
            Spacer(Modifier.height(CardDetailSpacing))
            Text(
                text = stringResource(R.string.stats_open),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

private fun AppState.toCurrentYearSummary(zone: ZoneId): StatsSummary? {
    val year = LocalDate.now(zone).year
    val summary =
        computeStats(
            listens = stats.listens,
            period = yearPeriod(year, zone),
            library = songs,
        )
    return summary.takeIf { it.totalPlays > 0 }
}

@Composable
@Preview(showBackground = true, showSystemUi = true)
@PreviewScreenSizes
@PreviewLightDark
@PreviewDynamicColors
private fun Preview() {
    OpenBardTheme {
        HomeContent(summary = null, onOpenStats = {})
    }
}
