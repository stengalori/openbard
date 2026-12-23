package ch.openbard.app.ui.composables

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewDynamicColors
import androidx.compose.ui.tooling.preview.PreviewLightDark
import ch.openbard.app.ui.theme.OpenBardTheme

private const val TEXT_SLIDE_DIVISOR = 2

@Composable
fun SongInfo(
    title: String,
    artist: String,
    modifier: Modifier = Modifier,
    titleStyle: TextStyle = MaterialTheme.typography.headlineSmall,
    artistStyle: TextStyle = MaterialTheme.typography.bodyLarge,
) {
    val effectsSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()

    AnimatedContent(
        modifier = modifier.fillMaxWidth(),
        targetState = title to artist,
        transitionSpec = {
            val enter =
                slideInVertically { height -> height / TEXT_SLIDE_DIVISOR } +
                    fadeIn(animationSpec = effectsSpec)
            val exit =
                slideOutVertically { height -> -height / TEXT_SLIDE_DIVISOR } +
                    fadeOut(animationSpec = effectsSpec)
            enter togetherWith exit
        },
        contentAlignment = Alignment.Center,
        label = "SongInfo",
    ) { (songTitle, songArtist) ->
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = songTitle,
                style = titleStyle,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = songArtist,
                style = artistStyle,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
@Preview
@PreviewLightDark
@PreviewDynamicColors
private fun Preview() {
    OpenBardTheme {
        SongInfo(
            title = "Test Song",
            artist = "Test Artist",
        )
    }
}
