package ch.openbard.app.ui.composables

import android.app.ActivityManager
import android.content.Context
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

private const val BACKDROP_IMAGE_SIZE_PX = 96
private const val BACKDROP_OVERSCAN = 1.15f
private const val SCRIM_TOP_ALPHA = 0.45f
private const val SCRIM_BOTTOM_ALPHA = 0.9f

private val BackdropSourceSize = 64.dp
private val BackdropBlurRadius = 12.dp

@Composable
fun rememberBackdropBlurEnabled(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        return@remember !activityManager.isLowRamDevice
    }
}

@Composable
fun BlurredArtworkBackdrop(
    uri: String?,
    albumId: Long,
    modifier: Modifier = Modifier,
) {
    val blurEnabled = rememberBackdropBlurEnabled()
    val effectsSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
    val surface = MaterialTheme.colorScheme.surface
    val artwork = rememberArtwork(uri, albumId, BACKDROP_IMAGE_SIZE_PX)
    val image = (artwork as? ArtworkState.Success)?.image

    Box(
        modifier =
            modifier
                .clipToBounds()
                .background(MaterialTheme.colorScheme.surfaceContainer),
    ) {
        if (image != null && blurEnabled) {
            AnimatedContent(
                modifier = Modifier.fillMaxSize(),
                targetState = image,
                transitionSpec = {
                    fadeIn(animationSpec = effectsSpec) togetherWith
                        fadeOut(animationSpec = effectsSpec)
                },
                label = "BlurredBackdrop",
            ) { bitmap ->
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val scale =
                        maxOf(maxWidth / BackdropSourceSize, maxHeight / BackdropSourceSize) *
                            BACKDROP_OVERSCAN
                    Image(
                        bitmap = bitmap,
                        contentDescription = null,
                        modifier =
                            Modifier
                                .align(Alignment.Center)
                                .size(BackdropSourceSize)
                                .graphicsLayer {
                                    scaleX = scale
                                    scaleY = scale
                                }.blur(BackdropBlurRadius),
                        contentScale = ContentScale.Crop,
                    )
                }
            }
        }
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                surface.copy(alpha = SCRIM_TOP_ALPHA),
                                surface.copy(alpha = SCRIM_BOTTOM_ALPHA),
                            ),
                        ),
                    ),
        )
    }
}
