package ch.openbard.app.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewDynamicColors
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewScreenSizes
import androidx.compose.ui.unit.dp
import ch.openbard.app.R
import ch.openbard.app.model.ListenRecord
import ch.openbard.app.stats.encodeStatsBackup
import ch.openbard.app.ui.theme.OpenBardTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val JSON_MIME_TYPE = "application/json"
private const val STATS_BACKUP_FILE_NAME = "openbard-statistics-backup.json"

private val ScreenPadding = 16.dp
private val MaxContentWidth = 720.dp
private val ActionSpacing = 8.dp

private enum class MusicAccessState {
    Granted,
    Requestable,
    Denied,
}

@Composable
fun Settings(
    listens: List<ListenRecord>,
    hasMusicAccess: Boolean,
    canRequestMusicAccess: Boolean,
    onRequestPermission: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val backupSuccess = stringResource(R.string.stats_backup_success)
    val backupFailed = stringResource(R.string.stats_backup_failed)
    val latestListens by rememberUpdatedState(listens)
    val launcher =
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.CreateDocument(JSON_MIME_TYPE),
        ) { uri ->
            if (uri == null) return@rememberLauncherForActivityResult
            scope.launch {
                val written =
                    withContext(Dispatchers.IO) {
                        runCatching {
                            val payload = encodeStatsBackup(latestListens).toByteArray()
                            context.contentResolver
                                .openOutputStream(uri)
                                ?.use { it.write(payload) }
                        }.isSuccess
                    }
                snackbarHostState.showSnackbar(if (written) backupSuccess else backupFailed)
            }
        }

    val musicAccess =
        when {
            hasMusicAccess -> MusicAccessState.Granted
            canRequestMusicAccess -> MusicAccessState.Requestable
            else -> MusicAccessState.Denied
        }

    SettingsContent(
        musicAccess = musicAccess,
        onRequestPermission = onRequestPermission,
        onOpenSettings = onOpenSettings,
        onBackup = { launcher.launch(STATS_BACKUP_FILE_NAME) },
        snackbarHostState = snackbarHostState,
        modifier = modifier,
    )
}

@Composable
private fun SettingsContent(
    musicAccess: MusicAccessState,
    onRequestPermission: () -> Unit,
    onOpenSettings: () -> Unit,
    onBackup: () -> Unit,
    snackbarHostState: SnackbarHostState,
    modifier: Modifier = Modifier,
) {
    val backupLabel = stringResource(R.string.stats_backup)
    Column(
        modifier =
            modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.surface)
                .windowInsetsPadding(WindowInsets.safeDrawing),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(R.string.settings_title),
            style = MaterialTheme.typography.headlineMedium,
            modifier =
                Modifier
                    .widthIn(max = MaxContentWidth)
                    .fillMaxWidth()
                    .padding(ScreenPadding),
        )
        MusicAccessRow(
            state = musicAccess,
            onRequestPermission = onRequestPermission,
            onOpenSettings = onOpenSettings,
        )
        ListItem(
            modifier =
                Modifier
                    .widthIn(max = MaxContentWidth)
                    .fillMaxWidth()
                    .padding(horizontal = ScreenPadding),
            shapes =
                ListItemDefaults.shapes(
                    shape = MaterialTheme.shapes.large,
                    pressedShape = MaterialTheme.shapes.medium,
                ),
            colors =
                ListItemDefaults.colors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                ),
            onClick = onBackup,
        ) {
            Text(backupLabel)
        }
        SnackbarHost(hostState = snackbarHostState)
    }
}

@Composable
private fun MusicAccessRow(
    state: MusicAccessState,
    onRequestPermission: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val supporting =
        stringResource(
            when (state) {
                MusicAccessState.Granted -> {
                    R.string.settings_music_access_granted
                }

                MusicAccessState.Requestable,
                MusicAccessState.Denied,
                -> {
                    R.string.settings_music_access_denied
                }
            },
        )
    val actionLabel: String? =
        when (state) {
            MusicAccessState.Granted -> null
            MusicAccessState.Requestable -> stringResource(R.string.allow_access)
            MusicAccessState.Denied -> stringResource(R.string.open_settings)
        }
    val click =
        when (state) {
            MusicAccessState.Granted -> null
            MusicAccessState.Requestable -> onRequestPermission
            MusicAccessState.Denied -> onOpenSettings
        }

    ListItem(
        modifier =
            Modifier
                .widthIn(max = MaxContentWidth)
                .fillMaxWidth()
                .padding(horizontal = ScreenPadding),
        shapes =
            ListItemDefaults.shapes(
                shape = MaterialTheme.shapes.large,
                pressedShape = MaterialTheme.shapes.medium,
            ),
        colors =
            ListItemDefaults.colors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            ),
        supportingContent = { Text(supporting) },
        onClick = click ?: {},
    ) {
        Text(
            text = stringResource(R.string.settings_music_access_title),
            style = MaterialTheme.typography.bodyLarge,
        )
        if (actionLabel != null) {
            Text(
                text = actionLabel,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(start = ActionSpacing),
            )
        }
    }
}

@Composable
@Preview(showBackground = true, showSystemUi = true)
@PreviewScreenSizes
@PreviewLightDark
@PreviewDynamicColors
private fun Preview() {
    OpenBardTheme {
        SettingsContent(
            musicAccess = MusicAccessState.Granted,
            onRequestPermission = {},
            onOpenSettings = {},
            onBackup = {},
            snackbarHostState = remember { SnackbarHostState() },
        )
    }
}

@Composable
@Preview(name = "Requestable")
@PreviewLightDark
@PreviewDynamicColors
private fun RequestablePreview() {
    OpenBardTheme {
        SettingsContent(
            musicAccess = MusicAccessState.Requestable,
            onRequestPermission = {},
            onOpenSettings = {},
            onBackup = {},
            snackbarHostState = remember { SnackbarHostState() },
        )
    }
}

@Composable
@Preview(name = "Denied")
@PreviewLightDark
@PreviewDynamicColors
private fun DeniedPreview() {
    OpenBardTheme {
        SettingsContent(
            musicAccess = MusicAccessState.Denied,
            onRequestPermission = {},
            onOpenSettings = {},
            onBackup = {},
            snackbarHostState = remember { SnackbarHostState() },
        )
    }
}
