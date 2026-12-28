package ch.openbard.app.ui.navigation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.material3.adaptive.layout.ListDetailPaneScaffoldDefaults
import androidx.compose.material3.adaptive.layout.calculatePaneScaffoldDirective
import androidx.compose.material3.adaptive.navigation.BackNavigationBehavior
import androidx.compose.material3.adaptive.navigation3.ListDetailSceneStrategy
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteItem
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.scene.SceneStrategy
import androidx.navigation3.ui.NavDisplay
import ch.openbard.app.R
import ch.openbard.app.model.Song
import ch.openbard.app.redux.AppState
import ch.openbard.app.redux.reducers.NavigationReducer
import ch.openbard.app.redux.sagas.PlayerSaga
import ch.openbard.app.ui.adaptive.currentWindowSizeClass
import ch.openbard.app.ui.adaptive.isExpandedWidth
import ch.openbard.app.ui.artists.toArtists
import ch.openbard.app.ui.composables.MiniPlayer
import ch.openbard.app.ui.rememberCurrentSong
import ch.openbard.app.ui.screens.ArtistDetail
import ch.openbard.app.ui.screens.Artists
import ch.openbard.app.ui.screens.ArtistsPlaceholder
import ch.openbard.app.ui.screens.Home
import ch.openbard.app.ui.screens.MusicPlayer
import ch.openbard.app.ui.screens.QueueScreen
import ch.openbard.app.ui.screens.Settings
import ch.openbard.app.ui.screens.Songs
import ch.openbard.app.ui.screens.Stats
import ch.openbard.app.ui.screens.toLibraryUiState
import ch.openbard.app.ui.search.rememberLibrarySearchIndex
import ch.openbard.app.ui.theme.ArtworkTheme
import ch.openbard.app.ui.theme.prefetchArtworkSeed
import ch.smoca.redux.Action

private const val PARALLAX_DIVISOR = 3
private const val ENTER_SCALE = 0.94f
private const val EXIT_SCALE = 0.98f

@OptIn(ExperimentalMaterial3AdaptiveApi::class)
@Composable
fun AppNavigation(
    state: AppState,
    dispatch: (Action) -> Unit,
    onRequestPermission: () -> Unit,
    onOpenSettings: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val song = rememberCurrentSong(state)
    var showPlayerSheet by rememberSaveable { mutableStateOf(false) }
    var showQueue by rememberSaveable { mutableStateOf(false) }
    val isTwoPane = currentWindowSizeClass().isExpandedWidth
    val isImeVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    val selectedDestination = state.navigation.backStack.lastOrNull { it.isTopLevel }
    val effectsSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
    val sizeSpec = MaterialTheme.motionScheme.defaultSpatialSpec<IntSize>()
    val adaptiveInfo = currentWindowAdaptiveInfoV2()
    val sceneStrategy =
        remember(adaptiveInfo) {
            ListDetailSceneStrategy<BackStackEntry>(
                shouldHandleSinglePaneLayout = false,
                backNavigationBehavior = BackNavigationBehavior.PopLatest,
                directive = calculatePaneScaffoldDirective(adaptiveInfo),
                adaptStrategies = ListDetailPaneScaffoldDefaults.adaptStrategies(),
                paneExpansionDragHandle = null,
                paneExpansionState = null,
            )
        }

    LaunchedEffect(song) {
        if (song == null) {
            showPlayerSheet = false
            showQueue = false
        }
    }

    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    LaunchedEffect(state.navigation.currentBackStackEntry, showPlayerSheet) {
        focusManager.clearFocus()
        keyboardController?.hide()
    }

    val appContext = LocalContext.current.applicationContext
    LaunchedEffect(song?.sourceUrl, song?.albumId) {
        val currentSong = song ?: return@LaunchedEffect
        prefetchArtworkSeed(appContext, currentSong.sourceUrl, currentSong.albumId)
    }

    Box(modifier = modifier.fillMaxSize()) {
        NavigationSuiteScaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.surface,
            navigationItems = {
                NavigationSuiteItems.entries.forEach { suiteItem ->
                    NavigationSuiteItem(
                        selected = suiteItem.backStackEntry == selectedDestination,
                        onClick = {
                            dispatch(
                                NavigationReducer.NavigationAction.SelectDestination(
                                    destination = suiteItem.backStackEntry,
                                ),
                            )
                        },
                        icon = {
                            Icon(
                                painter = painterResource(suiteItem.icon),
                                contentDescription = null,
                            )
                        },
                        label = { Text(stringResource(suiteItem.labelRes)) },
                    )
                }
            },
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Screens(
                    modifier =
                        Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                    state = state,
                    dispatch = dispatch,
                    isTwoPane = isTwoPane,
                    showQueue = showQueue,
                    onOpenQueue = { showQueue = true },
                    onCloseQueue = { showQueue = false },
                    sceneStrategy = sceneStrategy,
                    onPopBackStack = {
                        dispatch(NavigationReducer.NavigationAction.PopBackStack)
                    },
                    onRequestPermission = onRequestPermission,
                    onOpenSettings = onOpenSettings,
                )

                AnimatedVisibility(
                    visible = song != null && !isTwoPane && !isImeVisible,
                    enter =
                        fadeIn(effectsSpec) +
                            expandVertically(
                                animationSpec = sizeSpec,
                                expandFrom = Alignment.Bottom,
                            ),
                    exit =
                        fadeOut(effectsSpec) +
                            shrinkVertically(
                                animationSpec = sizeSpec,
                                shrinkTowards = Alignment.Bottom,
                            ),
                ) {
                    if (song != null) {
                        MiniPlayer(
                            song = song,
                            onPlayPause = {
                                dispatch(PlayerSaga.PlayerAction.TogglePlayPause)
                            },
                            onClick = {
                                showQueue = false
                                showPlayerSheet = true
                            },
                            onDismiss = {
                                dispatch(PlayerSaga.PlayerAction.Stop)
                            },
                        )
                    }
                }
            }
        }

        if (showPlayerSheet && !isTwoPane && song != null) {
            PlayerSheet(
                song = song,
                state = state,
                dispatch = dispatch,
                showQueue = showQueue,
                onOpenQueue = { showQueue = true },
                onCloseQueue = { showQueue = false },
                onDismiss = {
                    showQueue = false
                    showPlayerSheet = false
                },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3AdaptiveApi::class)
@Composable
private fun Screens(
    modifier: Modifier = Modifier,
    state: AppState,
    dispatch: (Action) -> Unit,
    isTwoPane: Boolean,
    showQueue: Boolean,
    onOpenQueue: () -> Unit,
    onCloseQueue: () -> Unit,
    sceneStrategy: SceneStrategy<BackStackEntry>,
    onPopBackStack: () -> Unit,
    onRequestPermission: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val offsetSpec = MaterialTheme.motionScheme.defaultSpatialSpec<IntOffset>()
    val scaleSpec = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
    val libraryUiState = state.toLibraryUiState()
    val artists = remember(state.songs) { state.songs.toArtists() }
    val unknownArtistLabel = stringResource(R.string.unknown_artist)
    val searchIndex =
        rememberLibrarySearchIndex(
            songs = state.songs,
            unknownArtistLabel = unknownArtistLabel,
        )

    NavDisplay(
        modifier = modifier,
        backStack = state.navigation.backStack,
        onBack = onPopBackStack,
        sceneStrategies = listOf(sceneStrategy),
        transitionSpec = {
            (
                slideInHorizontally(animationSpec = offsetSpec) { it } +
                    scaleIn(initialScale = ENTER_SCALE, animationSpec = scaleSpec)
            ).togetherWith(
                slideOutHorizontally(animationSpec = offsetSpec) { -it / PARALLAX_DIVISOR } +
                    scaleOut(targetScale = EXIT_SCALE, animationSpec = scaleSpec),
            )
        },
        popTransitionSpec = {
            (
                slideInHorizontally(animationSpec = offsetSpec) { -it / PARALLAX_DIVISOR } +
                    scaleIn(initialScale = EXIT_SCALE, animationSpec = scaleSpec)
            ).togetherWith(
                slideOutHorizontally(animationSpec = offsetSpec) { it } +
                    scaleOut(targetScale = ENTER_SCALE, animationSpec = scaleSpec),
            )
        },
        entryProvider =
            entryProvider {
                entry<BackStackEntry.Home> {
                    Home(
                        listens = state.stats.listens,
                        songs = state.songs,
                        onOpenStats = {
                            dispatch(
                                NavigationReducer.NavigationAction.SelectDestination(
                                    destination = BackStackEntry.Stats,
                                ),
                            )
                        },
                    )
                }
                entry<BackStackEntry.Songs>(
                    metadata =
                        ListDetailSceneStrategy.listPane(
                            sceneKey = BackStackEntry.Songs,
                            detailPlaceholder = {
                                PlayerPane(
                                    state = state,
                                    dispatch = dispatch,
                                    showQueue = showQueue,
                                    onOpenQueue = onOpenQueue,
                                    onCloseQueue = onCloseQueue,
                                )
                            },
                        ),
                ) {
                    Songs(
                        uiState = libraryUiState,
                        songSearchIndex = searchIndex?.songs,
                        onPlaySong = { songUrl, queueSongUrls ->
                            dispatch(
                                PlayerSaga.PlayerAction.PlaySongs(
                                    songUrls = queueSongUrls,
                                    startSongUrl = songUrl,
                                ),
                            )
                        },
                        onRequestPermission = onRequestPermission,
                        onOpenSettings = onOpenSettings,
                    )
                }
                entry<BackStackEntry.Artists>(
                    metadata =
                        ListDetailSceneStrategy.listPane(
                            sceneKey = BackStackEntry.Artists,
                            detailPlaceholder = { ArtistsPlaceholder() },
                        ),
                ) {
                    Artists(
                        uiState = libraryUiState,
                        artists = artists,
                        artistSearchIndex = searchIndex?.artists,
                        onArtistClick = { artist ->
                            dispatch(NavigationReducer.NavigationAction.OpenArtist(artist))
                        },
                        onRequestPermission = onRequestPermission,
                        onOpenSettings = onOpenSettings,
                    )
                }
                entry<BackStackEntry.ArtistDetail>(
                    metadata =
                        ListDetailSceneStrategy.detailPane(
                            sceneKey = BackStackEntry.Artists,
                        ),
                ) { entry ->
                    val artist = artists.firstOrNull { it.key == entry.artist }
                    if (artist == null) {
                        LaunchedEffect(entry.artist) {
                            onPopBackStack()
                        }
                        ArtistsPlaceholder()
                    } else {
                        ArtistDetail(
                            artist = artist,
                            onBack = onPopBackStack,
                            onPlayAll = {
                                dispatch(
                                    PlayerSaga.PlayerAction.PlayAllSongs(
                                        songUrls = artist.ownSongUrls,
                                    ),
                                )
                            },
                            onPlayAlbum = { songUrls, startSongUrl ->
                                dispatch(
                                    PlayerSaga.PlayerAction.PlaySongs(
                                        songUrls = songUrls,
                                        startSongUrl = startSongUrl,
                                    ),
                                )
                            },
                            showBackButton = !isTwoPane,
                        )
                    }
                }
                entry<BackStackEntry.Settings> {
                    Settings(
                        listens = state.stats.listens,
                        hasMusicAccess = state.permissions.canReadMediaAudio,
                        canRequestMusicAccess = state.permissions.canRequestReadMediaAudio,
                        onRequestPermission = onRequestPermission,
                        onOpenSettings = onOpenSettings,
                    )
                }
                entry<BackStackEntry.Stats> {
                    Stats(
                        listens = state.stats.listens,
                        songs = state.songs,
                        dispatch = dispatch,
                        onBack = onPopBackStack,
                    )
                }
            },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PlayerSheet(
    song: Song,
    state: AppState,
    dispatch: (Action) -> Unit,
    showQueue: Boolean,
    onOpenQueue: () -> Unit,
    onCloseQueue: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState =
        rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
        )
    var queueDragging by remember { mutableStateOf(false) }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        sheetMaxWidth = Dp.Infinity,
        sheetGesturesEnabled = !queueDragging,
        dragHandle = null,
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
    ) {
        ArtworkTheme(uri = song.sourceUrl, albumId = song.albumId) {
            if (showQueue) {
                QueueSurface(
                    state = state,
                    dispatch = dispatch,
                    onBack = onCloseQueue,
                    onDragStateChange = { queueDragging = it },
                )
            } else {
                PlayerSurface(state, dispatch, onOpenQueue)
            }
        }
    }
}

@Composable
private fun PlayerPane(
    state: AppState,
    dispatch: (Action) -> Unit,
    showQueue: Boolean,
    onOpenQueue: () -> Unit,
    onCloseQueue: () -> Unit,
) {
    val song = rememberCurrentSong(state)
    ArtworkTheme(
        uri = song?.sourceUrl,
        albumId = song?.albumId ?: 0L,
    ) {
        if (showQueue) {
            QueueSurface(state, dispatch, onBack = onCloseQueue)
        } else {
            PlayerSurface(state, dispatch, onOpenQueue)
        }
    }
}

@Composable
private fun PlayerSurface(
    state: AppState,
    dispatch: (Action) -> Unit,
    onOpenQueue: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        MusicPlayer(
            state = state,
            dispatch = dispatch,
            onOpenQueue = onOpenQueue,
        )
    }
}

@Composable
private fun QueueSurface(
    state: AppState,
    dispatch: (Action) -> Unit,
    onBack: () -> Unit,
    onDragStateChange: (Boolean) -> Unit = {},
) {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        QueueScreen(
            songs = state.songs,
            onBack = onBack,
            onReorder = { fromIndex, toIndex ->
                dispatch(
                    PlayerSaga.PlayerAction.ReorderQueue(
                        fromPosition = fromIndex,
                        toPosition = toIndex,
                    ),
                )
            },
            onRemoveItem = { playlistIndex ->
                dispatch(PlayerSaga.PlayerAction.RemoveQueueItem(playlistIndex))
            },
            onPlayItem = { playlistIndex ->
                dispatch(PlayerSaga.PlayerAction.PlayQueueItem(playlistIndex))
            },
            onDragStateChange = onDragStateChange,
        )
    }
}
