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
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import ch.openbard.app.R
import ch.openbard.app.model.Song
import ch.openbard.app.ui.composables.EmptyStateShape
import ch.openbard.app.ui.composables.ExpressiveEmptyState

private const val STATE_SCALE_FROM = 0.96f

private val LoadingPadding = 24.dp
private val LoadingLabelSpacing = 20.dp

@Composable
fun LibraryContent(
    uiState: LibraryUiState,
    onRequestPermission: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenSettings: () -> Unit = {},
    ready: @Composable (Map<String, Song>) -> Unit,
) {
    val effectsSpec = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
    val spatialSpec = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
    val sizeSpec = MaterialTheme.motionScheme.defaultSpatialSpec<IntSize>()

    Box(
        modifier =
            modifier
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
                LibraryUiState.Loading -> {
                    LibraryLoading(Modifier.fillMaxSize())
                }

                is LibraryUiState.PermissionRequired -> {
                    ExpressiveEmptyState(
                        title = stringResource(R.string.permission_required_title),
                        supporting =
                            stringResource(
                                if (state.canRequestPermission) {
                                    R.string.permission_required_supporting
                                } else {
                                    R.string.permission_required_settings_supporting
                                },
                            ),
                        iconRes = R.drawable.ic_queue_music,
                        shape = EmptyStateShape.Sunny,
                        modifier = Modifier.fillMaxSize(),
                        action = {
                            Button(
                                onClick =
                                    if (state.canRequestPermission) {
                                        onRequestPermission
                                    } else {
                                        onOpenSettings
                                    },
                            ) {
                                Text(
                                    stringResource(
                                        if (state.canRequestPermission) {
                                            R.string.allow_access
                                        } else {
                                            R.string.open_settings
                                        },
                                    ),
                                )
                            }
                        },
                    )
                }

                LibraryUiState.Empty -> {
                    ExpressiveEmptyState(
                        title = stringResource(R.string.no_songs_title),
                        supporting = stringResource(R.string.no_songs_supporting),
                        iconRes = R.drawable.ic_queue_music,
                        shape = EmptyStateShape.Cookie,
                        modifier = Modifier.fillMaxSize(),
                    )
                }

                is LibraryUiState.Ready -> {
                    ready(state.songs)
                }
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
