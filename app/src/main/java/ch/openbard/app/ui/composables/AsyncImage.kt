package ch.openbard.app.ui.composables

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import ch.openbard.app.R
import com.bumptech.glide.integration.compose.ExperimentalGlideComposeApi
import com.bumptech.glide.integration.compose.GlideImage
import com.bumptech.glide.integration.compose.placeholder

private const val FALLBACK_ICON_FRACTION = 0.42f

private val MaxFallbackIconSize = 96.dp

@OptIn(ExperimentalGlideComposeApi::class)
@Composable
fun AsyncImage(
    modifier: Modifier = Modifier,
    uri: String? = null,
    contentDescription: String? = null,
) {
    if (uri != null) {
        GlideImage(
            model = uri,
            contentDescription = contentDescription,
            modifier = modifier,
            contentScale = ContentScale.Crop,
            loading = placeholder { ArtworkLoading() },
            failure = placeholder { ArtworkUnavailable() },
        )
    } else {
        ArtworkUnavailable(modifier = modifier)
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ArtworkLoading() {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        ContainedLoadingIndicator(modifier = Modifier.clearAndSetSemantics {})
    }
}

@Composable
private fun ArtworkUnavailable(modifier: Modifier = Modifier) {
    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        val iconSize = minOf(maxWidth * FALLBACK_ICON_FRACTION, MaxFallbackIconSize)
        Icon(
            painter = painterResource(R.drawable.ic_image),
            contentDescription = null,
            modifier = Modifier.size(iconSize),
            tint = MaterialTheme.colorScheme.onSecondaryContainer,
        )
    }
}
