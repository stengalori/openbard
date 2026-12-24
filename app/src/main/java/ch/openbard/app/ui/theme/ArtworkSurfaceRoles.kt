package ch.openbard.app.ui.theme

import androidx.compose.material3.ColorScheme

internal fun ColorScheme.withSurfaceRoles(
    tones: ArtworkTones,
    isDark: Boolean,
): ColorScheme = if (isDark) withDarkSurfaceRoles(tones) else withLightSurfaceRoles(tones)

private fun ColorScheme.withLightSurfaceRoles(tones: ArtworkTones): ColorScheme {
    val surface = tones.neutral(0.98f)
    val onSurface = tones.neutral(0.1f)
    return copy(
        background = surface,
        onBackground = onSurface,
        surface = surface,
        onSurface = onSurface,
        surfaceVariant = tones.neutralVariant(0.9f),
        onSurfaceVariant = tones.neutralVariant(0.3f),
        inverseSurface = tones.neutral(0.2f),
        inverseOnSurface = tones.neutral(0.95f),
        outline = tones.neutralVariant(0.5f),
        outlineVariant = tones.neutralVariant(0.8f),
        surfaceBright = tones.neutral(0.98f),
        surfaceDim = tones.neutral(0.87f),
        surfaceContainerLowest = tones.neutral(1f),
        surfaceContainerLow = tones.neutral(0.96f),
        surfaceContainer = tones.neutral(0.94f),
        surfaceContainerHigh = tones.neutral(0.92f),
        surfaceContainerHighest = tones.neutral(0.9f),
    )
}

private fun ColorScheme.withDarkSurfaceRoles(tones: ArtworkTones): ColorScheme {
    val surface = tones.neutral(0.06f)
    val onSurface = tones.neutral(0.9f)
    return copy(
        background = surface,
        onBackground = onSurface,
        surface = surface,
        onSurface = onSurface,
        surfaceVariant = tones.neutralVariant(0.3f),
        onSurfaceVariant = tones.neutralVariant(0.8f),
        inverseSurface = tones.neutral(0.9f),
        inverseOnSurface = tones.neutral(0.2f),
        outline = tones.neutralVariant(0.6f),
        outlineVariant = tones.neutralVariant(0.3f),
        surfaceBright = tones.neutral(0.24f),
        surfaceDim = tones.neutral(0.06f),
        surfaceContainerLowest = tones.neutral(0.04f),
        surfaceContainerLow = tones.neutral(0.1f),
        surfaceContainer = tones.neutral(0.12f),
        surfaceContainerHigh = tones.neutral(0.17f),
        surfaceContainerHighest = tones.neutral(0.22f),
    )
}
