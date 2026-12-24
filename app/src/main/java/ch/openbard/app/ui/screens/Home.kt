package ch.openbard.app.ui.screens

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewDynamicColors
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewScreenSizes
import ch.openbard.app.redux.Song
import ch.openbard.app.ui.composables.SongList
import ch.openbard.app.ui.theme.OpenBardTheme

@Composable
fun Home(
    uiState: LibraryUiState,
    navigate: (Long) -> Unit = {},
    onRequestPermission: () -> Unit = {},
) {
    LibraryContent(
        uiState = uiState,
        onRequestPermission = onRequestPermission,
    ) { songs ->
        SongList(
            modifier = Modifier.fillMaxSize(),
            songs = songs,
            onItemClick = navigate,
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
