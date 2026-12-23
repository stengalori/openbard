package ch.openbard.app.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Button
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewDynamicColors
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewScreenSizes
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import ch.openbard.app.R
import ch.openbard.app.redux.Song
import ch.openbard.app.ui.composables.EmptyStateShape
import ch.openbard.app.ui.composables.ExpressiveEmptyState
import ch.openbard.app.ui.composables.SongList
import ch.openbard.app.ui.theme.OpenBardTheme

private const val STATE_SCALE_FROM = 0.96f

private val LoadingPadding = 24.dp
private val LoadingLabelSpacing = 20.dp

@Composable
fun Home(
    uiState: LibraryUiState,
    navigate: (Long) -> Unit = {},
    onRequestPermission: () -> Unit = {},
) {
    val effectsSpec = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
    val spatialSpec = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
    val sizeSpec = MaterialTheme.motionScheme.defaultSpatialSpec<IntSize>()

    Box(
        modifier =
            Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.surface)
                .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        AnimatedContent(
            modifier = Modifier.fillMaxSize(),
            targetState = uiState,
            contentKey = { it::class },
            transitionSpec = {
                (
                    fadeIn(effectsSpec) +
                        scaleIn(initialScale = STATE_SCALE_FROM, animationSpec = spatialSpec)
                ).togetherWith(fadeOut(effectsSpec))
                    .using(SizeTransform(clip = false) { _, _ -> sizeSpec })
            },
            label = "LibraryState",
        ) { state ->
            when (state) {
                LibraryUiState.Loading -> LibraryLoading(Modifier.fillMaxSize())
                LibraryUiState.PermissionRequired ->
                    ExpressiveEmptyState(
                        title = stringResource(R.string.permission_required_title),
                        supporting = stringResource(R.string.permission_required_supporting),
                        iconRes = R.drawable.ic_queue_music,
                        shape = EmptyStateShape.Sunny,
                        modifier = Modifier.fillMaxSize(),
                        action = {
                            Button(onClick = onRequestPermission) {
                                Text(stringResource(R.string.allow_access))
                            }
                        },
                    )
                LibraryUiState.Empty ->
                    ExpressiveEmptyState(
                        title = stringResource(R.string.no_songs_title),
                        supporting = stringResource(R.string.no_songs_supporting),
                        iconRes = R.drawable.ic_queue_music,
                        shape = EmptyStateShape.Cookie,
                        modifier = Modifier.fillMaxSize(),
                    )
                is LibraryUiState.Ready ->
                    SongList(
                        modifier = Modifier.fillMaxSize(),
                        songs = state.songs,
                        onItemClick = { navigate(it) },
                    )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun LibraryLoading(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.padding(LoadingPadding),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        ContainedLoadingIndicator()
        Spacer(Modifier.height(LoadingLabelSpacing))
        Text(
            text = stringResource(R.string.library_scanning),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
    }
}

private val PreviewSongs =
    mapOf(
        1L to
            Song(
                title = "Test Song",
                artist = "Test Artist",
                sourceUrl = "http://example.com",
            ),
    )

@Composable
@Preview
@PreviewScreenSizes
@PreviewLightDark
@PreviewDynamicColors
private fun Preview() {
    OpenBardTheme {
        Home(uiState = LibraryUiState.Ready(PreviewSongs))
    }
}

@Composable
@Preview(name = "Empty")
@PreviewLightDark
@PreviewDynamicColors
private fun EmptyPreview() {
    OpenBardTheme {
        Home(uiState = LibraryUiState.Empty)
    }
}

@Composable
@Preview(name = "Loading")
private fun LoadingPreview() {
    OpenBardTheme {
        Home(uiState = LibraryUiState.Loading)
    }
}

@Composable
@Preview(name = "Permission")
@PreviewLightDark
@PreviewDynamicColors
private fun PermissionPreview() {
    OpenBardTheme {
        Home(uiState = LibraryUiState.PermissionRequired)
    }
}
