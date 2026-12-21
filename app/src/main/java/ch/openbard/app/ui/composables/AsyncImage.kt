package ch.openbard.app.ui.composables

import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import ch.openbard.app.R
import com.bumptech.glide.integration.compose.ExperimentalGlideComposeApi
import com.bumptech.glide.integration.compose.GlideImage
import com.bumptech.glide.integration.compose.placeholder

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
            loading = placeholder(R.drawable.ic_image),
            failure = placeholder(R.drawable.ic_image),
        )
    } else {
        Image(
            painter = painterResource(R.drawable.ic_image),
            contentDescription = contentDescription,
            modifier = modifier,
            contentScale = ContentScale.Crop,
        )
    }
}
