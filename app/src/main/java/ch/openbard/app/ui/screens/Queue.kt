package ch.openbard.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewDynamicColors
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewScreenSizes
import androidx.compose.ui.unit.dp
import ch.openbard.app.R
import ch.openbard.app.model.Song
import ch.openbard.app.ui.LocalMediaPlayer
import ch.openbard.app.ui.composables.EmptyStateShape
import ch.openbard.app.ui.composables.ExpressiveEmptyState
import ch.openbard.app.ui.composables.QueueSongRow
import ch.openbard.app.ui.composables.QueueSwipeBackground
import ch.openbard.app.ui.preview.PreviewSongs
import ch.openbard.app.ui.theme.OpenBardTheme
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.ReorderableLazyListState
import sh.calvin.reorderable.rememberReorderableLazyListState

private const val SWIPE_THRESHOLD_FRACTION = 0.65f
private val ScreenPadding = 16.dp
private val RowSpacing = 8.dp
private val HeaderPadding = 8.dp
private val ListBottomPadding = 88.dp

@Stable
private class QueueDragState {
    var dragPreview by mutableStateOf<List<QueueEntry>?>(null)
        private set

    var draggedId by mutableStateOf<String?>(null)
        private set

    val isDragging: Boolean get() = draggedId != null

    fun start(
        entry: QueueEntry,
        entries: List<QueueEntry>,
    ) {
        dragPreview = entries
        draggedId = entry.id
    }

    fun move(
        targetIndex: Int,
        currentEntryId: String?,
        listState: LazyListState,
    ): Boolean {
        val entries = dragPreview
        val draggedId = draggedId
        val validTarget = visibleTargetIndex(targetIndex, listState)
        val moved =
            if (entries != null && draggedId != null && validTarget != null) {
                entries.moveEntry(draggedId, validTarget, currentEntryId)
            } else {
                null
            }
        if (moved != null) {
            dragPreview = moved
        }
        return moved != null
    }

    private fun visibleTargetIndex(
        targetIndex: Int,
        listState: LazyListState,
    ): Int? {
        val visible = listState.layoutInfo.visibleItemsInfo
        val firstVisible = visible.firstOrNull()?.index
        val lastVisible = visible.lastOrNull()?.index
        val hasWindow = firstVisible != null && lastVisible != null
        val inWindow = hasWindow && targetIndex in firstVisible!!..lastVisible!!
        return if (inWindow) targetIndex else null
    }

    fun finish(
        snapshot: QueueSnapshot,
        onReorder: (fromIndex: Int, toIndex: Int) -> Unit,
    ) {
        val draggedId = draggedId
        val entries = dragPreview
        this.draggedId = null
        if (draggedId == null || entries == null) return
        val fromIndex = snapshot.entries.indexOfFirst { it.id == draggedId }
        val toIndex = entries.indexOfFirst { it.id == draggedId }
        if (fromIndex >= 0 && toIndex >= 0 && fromIndex != toIndex) {
            onReorder(fromIndex, toIndex)
        } else {
            dragPreview = null
        }
    }

    fun sync() {
        if (draggedId == null) {
            dragPreview = null
        }
    }
}

@Suppress("LongParameterList")
@Stable
private class QueueActions(
    private val snapshot: State<QueueSnapshot>,
    private val entries: State<List<QueueEntry>>,
    private val dragState: QueueDragState,
    private val haptics: State<HapticFeedback>,
    private val onPlay: State<(Int) -> Unit>,
    private val onRemove: State<(Int) -> Unit>,
    private val onReorder: State<(Int, Int) -> Unit>,
) {
    fun play(id: String) {
        val entry = snapshot.value.entries.firstOrNull { it.id == id } ?: return
        onPlay.value(entry.playlistIndex)
    }

    fun remove(id: String) {
        val entry = entries.value.firstOrNull { it.id == id } ?: return
        onRemove.value(entry.playlistIndex)
    }

    fun startDrag(id: String) {
        val currentEntries = entries.value
        val entry = currentEntries.firstOrNull { it.id == id } ?: return
        haptics.value.performHapticFeedback(HapticFeedbackType.LongPress)
        dragState.start(entry, currentEntries)
    }

    fun finishDrag(id: String) {
        if (dragState.draggedId == id) {
            dragState.finish(snapshot.value, onReorder.value)
        }
    }
}

@Stable
private class QueueItemState(
    val id: String,
    private val snapshot: State<QueueSnapshot>,
    private val entries: State<List<QueueEntry>>,
    private val songs: State<Map<String, Song>>,
) {
    val model: QueueRowModel? by derivedStateOf {
        val currentSnapshot = snapshot.value
        val currentEntries = entries.value
        val entry = currentSnapshot.entries.firstOrNull { it.id == id }
        if (entry == null) {
            null
        } else {
            val currentEntryId =
                currentSnapshot.entries
                    .firstOrNull { it.playlistIndex == currentSnapshot.currentPlaylistIndex }
                    ?.id
            val currentIndex = currentEntries.indexOfFirst { it.id == currentEntryId }
            val index = currentEntries.indexOfFirst { it.id == id }
            val song = songs.value[entry.mediaId]
            QueueRowModel(
                id = id,
                title = song?.title ?: entry.title,
                artist = song?.artist ?: entry.artist,
                song = song,
                isCurrent = id == currentEntryId,
                isPast = currentIndex >= 0 && index in 0 until currentIndex,
            )
        }
    }
}

@Composable
fun QueueScreen(
    songs: Map<String, Song>,
    onBack: () -> Unit,
    onReorder: (fromIndex: Int, toIndex: Int) -> Unit,
    onRemoveItem: (playlistIndex: Int) -> Unit,
    onPlayItem: (playlistIndex: Int) -> Unit,
    onDragStateChange: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)

    val player = LocalMediaPlayer.current
    val snapshot = rememberQueueSnapshot(player, songs)
    QueueContent(
        snapshot = snapshot,
        songs = songs,
        onBack = onBack,
        onReorder = onReorder,
        onRemoveItem = onRemoveItem,
        onPlayItem = onPlayItem,
        onDragStateChange = onDragStateChange,
        modifier = modifier,
    )
}

@Composable
private fun QueueContent(
    snapshot: QueueSnapshot,
    songs: Map<String, Song>,
    onBack: () -> Unit,
    onReorder: (fromIndex: Int, toIndex: Int) -> Unit,
    onRemoveItem: (playlistIndex: Int) -> Unit,
    onPlayItem: (playlistIndex: Int) -> Unit,
    onDragStateChange: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val dragState = remember { QueueDragState() }
    val lazyListState = rememberLazyListState()
    var didScrollToCurrent by rememberSaveable { mutableStateOf(false) }
    val haptics = LocalHapticFeedback.current

    val latestOnDragStateChange = rememberUpdatedState(onDragStateChange)
    LaunchedEffect(dragState.isDragging) {
        latestOnDragStateChange.value(dragState.isDragging)
    }
    DisposableEffect(Unit) {
        onDispose { latestOnDragStateChange.value(false) }
    }

    LaunchedEffect(snapshot.entries) {
        dragState.sync()
    }

    val entries = dragState.dragPreview ?: snapshot.entries
    val currentEntryId =
        snapshot.entries.firstOrNull { it.playlistIndex == snapshot.currentPlaylistIndex }?.id
    val currentIndex = entries.indexOfFirst { it.id == currentEntryId }
    LaunchedEffect(currentIndex, entries.size) {
        if (!didScrollToCurrent && currentIndex >= 0 && entries.isNotEmpty()) {
            lazyListState.scrollToItem(index = (currentIndex - 1).coerceAtLeast(0))
            didScrollToCurrent = true
        }
    }

    val reorderState =
        rememberReorderableLazyListState(
            lazyListState = lazyListState,
            scrollThresholdPadding = PaddingValues(bottom = ListBottomPadding),
        ) { _, to ->
            if (dragState.move(to.index, currentEntryId, lazyListState)) {
                haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
            }
        }

    val latestSnapshot = rememberUpdatedState(snapshot)
    val latestEntries = rememberUpdatedState(entries)
    val latestSongs = rememberUpdatedState(songs)
    val latestHaptics = rememberUpdatedState(haptics)
    val latestOnPlay = rememberUpdatedState(onPlayItem)
    val latestOnRemove = rememberUpdatedState(onRemoveItem)
    val latestOnReorder = rememberUpdatedState(onReorder)
    val actions =
        remember(dragState) {
            QueueActions(
                snapshot = latestSnapshot,
                entries = latestEntries,
                dragState = dragState,
                haptics = latestHaptics,
                onPlay = latestOnPlay,
                onRemove = latestOnRemove,
                onReorder = latestOnReorder,
            )
        }

    val entryIds = entries.map { it.id }

    Box(
        modifier =
            modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            QueueHeader(onBack)

            if (entries.isEmpty()) {
                ExpressiveEmptyState(
                    title = stringResource(R.string.queue_empty_title),
                    supporting = stringResource(R.string.queue_empty_supporting),
                    iconRes = R.drawable.ic_queue_music,
                    shape = EmptyStateShape.Cookie,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                LazyColumn(
                    state = lazyListState,
                    modifier =
                        Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                    contentPadding =
                        PaddingValues(
                            start = ScreenPadding,
                            top = HeaderPadding,
                            end = ScreenPadding,
                            bottom = ListBottomPadding,
                        ),
                    verticalArrangement = Arrangement.spacedBy(RowSpacing),
                ) {
                    items(
                        items = entryIds,
                        key = { id -> id },
                    ) { id ->
                        val holder =
                            remember(id) {
                                QueueItemState(
                                    id = id,
                                    snapshot = latestSnapshot,
                                    entries = latestEntries,
                                    songs = latestSongs,
                                )
                            }
                        QueueItem(
                            holder = holder,
                            actions = actions,
                            dragState = dragState,
                            reorderState = reorderState,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LazyItemScope.QueueItem(
    holder: QueueItemState,
    actions: QueueActions,
    dragState: QueueDragState,
    reorderState: ReorderableLazyListState,
) {
    val model = holder.model ?: return

    ReorderableItem(
        state = reorderState,
        key = holder.id,
    ) { isDraggingItem ->
        val handleModifier =
            Modifier.longPressDraggableHandle(
                enabled = !model.isCurrent,
                onDragStarted = { actions.startDrag(model.id) },
                onDragStopped = { actions.finishDrag(model.id) },
            )

        QueueSwipeRow(
            row = model,
            isDragging = isDraggingItem,
            gesturesEnabled = !model.isCurrent && !dragState.isDragging,
            handleModifier = handleModifier,
            onClick = { actions.play(model.id) },
            onRemove = { actions.remove(model.id) },
        )
    }
}

@Composable
private fun QueueHeader(onBack: () -> Unit) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(HeaderPadding),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack) {
            Icon(
                painter = painterResource(R.drawable.ic_arrow_back),
                contentDescription = stringResource(R.string.back),
            )
        }
        Text(
            text = stringResource(R.string.queue),
            style = MaterialTheme.typography.titleLargeEmphasized,
        )
    }
}

@Composable
private fun QueueSwipeRow(
    row: QueueRowModel,
    isDragging: Boolean,
    gesturesEnabled: Boolean,
    handleModifier: Modifier,
    onClick: () -> Unit,
    onRemove: () -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    val swipeState =
        rememberSwipeToDismissBoxState(
            positionalThreshold = { totalDistance -> totalDistance * SWIPE_THRESHOLD_FRACTION },
        )

    LaunchedEffect(swipeState.targetValue) {
        if (swipeState.targetValue == SwipeToDismissBoxValue.EndToStart) {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }

    SwipeToDismissBox(
        state = swipeState,
        backgroundContent = { QueueSwipeBackground() },
        modifier = Modifier.fillMaxWidth(),
        enableDismissFromStartToEnd = false,
        enableDismissFromEndToStart = !row.isCurrent,
        gesturesEnabled = gesturesEnabled && !isDragging,
        onDismiss = { direction ->
            if (direction == SwipeToDismissBoxValue.EndToStart) {
                onRemove()
            }
        },
    ) {
        QueueSongRow(
            row = row,
            isDragging = isDragging,
            onClick = onClick,
            handleModifier = handleModifier,
        )
    }
}

private val PreviewSnapshot: QueueSnapshot =
    QueueSnapshot(
        entries =
            PreviewSongs.values.mapIndexed { index, song ->
                QueueEntry(
                    id = song.sourceUrl,
                    playlistIndex = index,
                    mediaId = song.sourceUrl,
                    title = song.title,
                    artist = song.artist,
                    song = song,
                )
            },
        currentPlaylistIndex = 1,
    )

@Composable
@Preview
@PreviewScreenSizes
@PreviewLightDark
@PreviewDynamicColors
private fun Preview() {
    OpenBardTheme {
        QueueContent(
            snapshot = PreviewSnapshot,
            songs = PreviewSongs,
            onBack = {},
            onReorder = { _, _ -> },
            onRemoveItem = {},
            onPlayItem = {},
        )
    }
}
