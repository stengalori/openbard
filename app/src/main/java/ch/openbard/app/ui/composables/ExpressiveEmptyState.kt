package ch.openbard.app.ui.composables

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

private val BadgeSize = 96.dp
private val BadgeIconSize = 40.dp
private val StatePadding = 24.dp
private val BadgeSpacing = 20.dp
private val TitleSpacing = 8.dp
private val ActionSpacing = 24.dp
private val MaxSupportingWidth = 360.dp

internal enum class EmptyStateShape {
    Cookie,
    Sunny,
}

@Composable
internal fun ExpressiveEmptyState(
    title: String,
    supporting: String,
    @DrawableRes iconRes: Int,
    shape: EmptyStateShape,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null,
) {
    Box(
        modifier = modifier.verticalScroll(rememberScrollState()),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier.padding(StatePadding),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            ExpressiveBadge(shape = shape, iconRes = iconRes)
            Spacer(Modifier.height(BadgeSpacing))
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmallEmphasized,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(TitleSpacing))
            Text(
                text = supporting,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(max = MaxSupportingWidth),
            )
            if (action != null) {
                Spacer(Modifier.height(ActionSpacing))
                action()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ExpressiveBadge(
    shape: EmptyStateShape,
    @DrawableRes iconRes: Int,
) {
    val polygon =
        when (shape) {
            EmptyStateShape.Cookie -> MaterialShapes.Cookie9Sided
            EmptyStateShape.Sunny -> MaterialShapes.Sunny
        }

    Box(
        modifier =
            Modifier
                .size(BadgeSize)
                .clip(polygon.toShape())
                .background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            modifier = Modifier.size(BadgeIconSize),
            tint = MaterialTheme.colorScheme.onPrimaryContainer,
        )
    }
}
