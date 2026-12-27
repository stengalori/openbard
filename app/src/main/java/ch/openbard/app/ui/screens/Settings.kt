package ch.openbard.app.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewDynamicColors
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewScreenSizes
import ch.openbard.app.R
import ch.openbard.app.ui.composables.PlaceholderScreen
import ch.openbard.app.ui.theme.OpenBardTheme

@Composable
fun Settings() {
    PlaceholderScreen(
        iconRes = R.drawable.ic_settings,
        title = stringResource(R.string.settings_title),
        supporting = stringResource(R.string.settings_supporting),
    )
}

@Composable
@Preview(showBackground = true, showSystemUi = true)
@PreviewScreenSizes
@PreviewLightDark
@PreviewDynamicColors
private fun Preview() {
    OpenBardTheme {
        Settings()
    }
}
