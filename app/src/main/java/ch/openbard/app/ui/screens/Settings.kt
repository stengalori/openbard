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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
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
import ch.openbard.app.redux.AppState
import ch.openbard.app.stats.encodeStatsBackup
import ch.openbard.app.ui.theme.OpenBardTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val JSON_MIME_TYPE = "application/json"
private const val STATS_BACKUP_FILE_NAME = "openbard-statistics-backup.json"

private val ScreenPadding = 16.dp
private val MaxContentWidth = 720.dp

@Composable
fun Settings(
    state: AppState,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    var pendingBackup by remember { mutableStateOf<String?>(null) }
    val backupSuccess = stringResource(R.string.stats_backup_success)
    val backupFailed = stringResource(R.string.stats_backup_failed)
    val launcher =
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.CreateDocument(JSON_MIME_TYPE),
        ) { uri ->
            val payload = pendingBackup ?: return@rememberLauncherForActivityResult
            pendingBackup = null
            if (uri == null) return@rememberLauncherForActivityResult
            scope.launch {
                val written =
                    withContext(Dispatchers.IO) {
                        runCatching {
                            context.contentResolver
                                .openOutputStream(uri)
                                ?.use { it.write(payload.toByteArray()) }
                        }.isSuccess
                    }
                snackbarHostState.showSnackbar(if (written) backupSuccess else backupFailed)
            }
        }

    SettingsContent(
        onBackup = {
            pendingBackup = encodeStatsBackup(state.stats.listens)
            launcher.launch(STATS_BACKUP_FILE_NAME)
        },
        snackbarHostState = snackbarHostState,
        modifier = modifier,
    )
}

@Composable
private fun SettingsContent(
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
@Preview(showBackground = true, showSystemUi = true)
@PreviewScreenSizes
@PreviewLightDark
@PreviewDynamicColors
private fun Preview() {
    OpenBardTheme {
        SettingsContent(
            onBackup = {},
            snackbarHostState = remember { SnackbarHostState() },
        )
    }
}
