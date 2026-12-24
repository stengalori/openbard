package ch.openbard.app.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.lerp

internal fun lerpColorScheme(
    start: ColorScheme,
    stop: ColorScheme,
    fraction: Float,
): ColorScheme {
    val progress = fraction.coerceIn(0f, 1f)
    return start
        .lerpAccentRoles(stop, progress)
        .lerpSurfaceRoles(stop, progress)
        .lerpRemainingRoles(stop, progress)
}

private fun ColorScheme.lerpAccentRoles(
    stop: ColorScheme,
    progress: Float,
): ColorScheme =
    copy(
        primary = lerp(primary, stop.primary, progress),
        onPrimary = lerp(onPrimary, stop.onPrimary, progress),
        primaryContainer = lerp(primaryContainer, stop.primaryContainer, progress),
        onPrimaryContainer = lerp(onPrimaryContainer, stop.onPrimaryContainer, progress),
        inversePrimary = lerp(inversePrimary, stop.inversePrimary, progress),
        secondary = lerp(secondary, stop.secondary, progress),
        onSecondary = lerp(onSecondary, stop.onSecondary, progress),
        secondaryContainer = lerp(secondaryContainer, stop.secondaryContainer, progress),
        onSecondaryContainer = lerp(onSecondaryContainer, stop.onSecondaryContainer, progress),
        tertiary = lerp(tertiary, stop.tertiary, progress),
        onTertiary = lerp(onTertiary, stop.onTertiary, progress),
        tertiaryContainer = lerp(tertiaryContainer, stop.tertiaryContainer, progress),
        onTertiaryContainer = lerp(onTertiaryContainer, stop.onTertiaryContainer, progress),
    )

private fun ColorScheme.lerpSurfaceRoles(
    stop: ColorScheme,
    progress: Float,
): ColorScheme =
    copy(
        background = lerp(background, stop.background, progress),
        onBackground = lerp(onBackground, stop.onBackground, progress),
        surface = lerp(surface, stop.surface, progress),
        onSurface = lerp(onSurface, stop.onSurface, progress),
        surfaceVariant = lerp(surfaceVariant, stop.surfaceVariant, progress),
        onSurfaceVariant = lerp(onSurfaceVariant, stop.onSurfaceVariant, progress),
        surfaceTint = lerp(surfaceTint, stop.surfaceTint, progress),
        inverseSurface = lerp(inverseSurface, stop.inverseSurface, progress),
        inverseOnSurface = lerp(inverseOnSurface, stop.inverseOnSurface, progress),
        outline = lerp(outline, stop.outline, progress),
        outlineVariant = lerp(outlineVariant, stop.outlineVariant, progress),
        scrim = lerp(scrim, stop.scrim, progress),
        surfaceBright = lerp(surfaceBright, stop.surfaceBright, progress),
        surfaceDim = lerp(surfaceDim, stop.surfaceDim, progress),
        surfaceContainer = lerp(surfaceContainer, stop.surfaceContainer, progress),
        surfaceContainerHigh = lerp(surfaceContainerHigh, stop.surfaceContainerHigh, progress),
        surfaceContainerHighest =
            lerp(surfaceContainerHighest, stop.surfaceContainerHighest, progress),
        surfaceContainerLow = lerp(surfaceContainerLow, stop.surfaceContainerLow, progress),
        surfaceContainerLowest =
            lerp(surfaceContainerLowest, stop.surfaceContainerLowest, progress),
    )

private fun ColorScheme.lerpRemainingRoles(
    stop: ColorScheme,
    progress: Float,
): ColorScheme =
    copy(
        error = lerp(error, stop.error, progress),
        onError = lerp(onError, stop.onError, progress),
        errorContainer = lerp(errorContainer, stop.errorContainer, progress),
        onErrorContainer = lerp(onErrorContainer, stop.onErrorContainer, progress),
        primaryFixed = lerp(primaryFixed, stop.primaryFixed, progress),
        primaryFixedDim = lerp(primaryFixedDim, stop.primaryFixedDim, progress),
        onPrimaryFixed = lerp(onPrimaryFixed, stop.onPrimaryFixed, progress),
        onPrimaryFixedVariant = lerp(onPrimaryFixedVariant, stop.onPrimaryFixedVariant, progress),
        secondaryFixed = lerp(secondaryFixed, stop.secondaryFixed, progress),
        secondaryFixedDim = lerp(secondaryFixedDim, stop.secondaryFixedDim, progress),
        onSecondaryFixed = lerp(onSecondaryFixed, stop.onSecondaryFixed, progress),
        onSecondaryFixedVariant =
            lerp(onSecondaryFixedVariant, stop.onSecondaryFixedVariant, progress),
        tertiaryFixed = lerp(tertiaryFixed, stop.tertiaryFixed, progress),
        tertiaryFixedDim = lerp(tertiaryFixedDim, stop.tertiaryFixedDim, progress),
        onTertiaryFixed = lerp(onTertiaryFixed, stop.onTertiaryFixed, progress),
        onTertiaryFixedVariant =
            lerp(onTertiaryFixedVariant, stop.onTertiaryFixedVariant, progress),
    )
