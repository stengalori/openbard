package ch.openbard.app.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.core.graphics.ColorUtils
import kotlin.math.max
import kotlin.math.min

private const val ACCENT_SATURATION_FLOOR = 0.45f
private const val ACCENT_SATURATION_RANGE = 0.45f
private const val ACCENT_SATURATION_CEILING = 0.9f
private const val SECONDARY_SATURATION_RATIO = 0.42f
private const val TERTIARY_SATURATION_RATIO = 0.85f
private const val NEUTRAL_SATURATION = 0.07f
private const val NEUTRAL_VARIANT_SATURATION = 0.14f
private const val TERTIARY_HUE_SHIFT = 60f
private const val FULL_CIRCLE_DEGREES = 360f
private const val LIGHT_ACCENT_TONE = 0.4f
private const val DARK_ACCENT_TONE = 0.8f
private const val LIGHT_CONTAINER_TONE = 0.9f
private const val DARK_CONTAINER_TONE = 0.3f
private const val LIGHT_INVERSE_TONE = 0.8f
private const val DARK_INVERSE_TONE = 0.4f
private const val FIXED_TONE = 0.9f
private const val FIXED_DIM_TONE = 0.8f
private const val DARK_ON_TONE = 0.08f
private const val LIGHT_ON_TONE = 0.98f
private const val CONTRAST_OFFSET = 0.05f

internal fun artworkColorScheme(
    seed: ArtworkSeed,
    isDark: Boolean,
    base: ColorScheme,
): ColorScheme {
    val tones = ArtworkTones(seed)
    return base
        .withAccentRoles(tones, isDark)
        .withSurfaceRoles(tones, isDark)
        .withFixedRoles(tones)
}

private fun ColorScheme.withAccentRoles(
    tones: ArtworkTones,
    isDark: Boolean,
): ColorScheme {
    val accentTone = if (isDark) DARK_ACCENT_TONE else LIGHT_ACCENT_TONE
    val containerTone = if (isDark) DARK_CONTAINER_TONE else LIGHT_CONTAINER_TONE
    val inverseTone = if (isDark) DARK_INVERSE_TONE else LIGHT_INVERSE_TONE
    val primary = tones.primary(accentTone)
    val primaryContainer = tones.primary(containerTone)
    val secondary = tones.secondary(accentTone)
    val secondaryContainer = tones.secondary(containerTone)
    val tertiary = tones.tertiary(accentTone)
    val tertiaryContainer = tones.tertiary(containerTone)
    return copy(
        primary = primary,
        onPrimary = readableOn(primary, tones),
        primaryContainer = primaryContainer,
        onPrimaryContainer = readableOn(primaryContainer, tones),
        inversePrimary = tones.primary(inverseTone),
        secondary = secondary,
        onSecondary = readableOn(secondary, tones),
        secondaryContainer = secondaryContainer,
        onSecondaryContainer = readableOn(secondaryContainer, tones),
        tertiary = tertiary,
        onTertiary = readableOn(tertiary, tones),
        tertiaryContainer = tertiaryContainer,
        onTertiaryContainer = readableOn(tertiaryContainer, tones),
        surfaceTint = primary,
    )
}

private fun ColorScheme.withFixedRoles(tones: ArtworkTones): ColorScheme {
    val primaryFixed = tones.primary(FIXED_TONE)
    val primaryFixedDim = tones.primary(FIXED_DIM_TONE)
    val secondaryFixed = tones.secondary(FIXED_TONE)
    val secondaryFixedDim = tones.secondary(FIXED_DIM_TONE)
    val tertiaryFixed = tones.tertiary(FIXED_TONE)
    val tertiaryFixedDim = tones.tertiary(FIXED_DIM_TONE)
    return copy(
        primaryFixed = primaryFixed,
        primaryFixedDim = primaryFixedDim,
        onPrimaryFixed = readableOn(primaryFixed, tones),
        onPrimaryFixedVariant = readableOn(primaryFixedDim, tones),
        secondaryFixed = secondaryFixed,
        secondaryFixedDim = secondaryFixedDim,
        onSecondaryFixed = readableOn(secondaryFixed, tones),
        onSecondaryFixedVariant = readableOn(secondaryFixedDim, tones),
        tertiaryFixed = tertiaryFixed,
        tertiaryFixedDim = tertiaryFixedDim,
        onTertiaryFixed = readableOn(tertiaryFixed, tones),
        onTertiaryFixedVariant = readableOn(tertiaryFixedDim, tones),
    )
}

private fun readableOn(
    background: Color,
    tones: ArtworkTones,
): Color {
    val dark = tones.neutral(DARK_ON_TONE)
    val light = tones.neutral(LIGHT_ON_TONE)
    val backgroundLuminance = background.luminance()
    val darkLuminance = dark.luminance()
    val lightLuminance = light.luminance()
    val darkContrast =
        (max(backgroundLuminance, darkLuminance) + CONTRAST_OFFSET) /
            (min(backgroundLuminance, darkLuminance) + CONTRAST_OFFSET)
    val lightContrast =
        (max(backgroundLuminance, lightLuminance) + CONTRAST_OFFSET) /
            (min(backgroundLuminance, lightLuminance) + CONTRAST_OFFSET)
    return if (darkContrast >= lightContrast) dark else light
}

private fun toneColor(
    hue: Float,
    saturation: Float,
    tone: Float,
): Color =
    Color(
        ColorUtils.HSLToColor(
            floatArrayOf(
                hue,
                saturation.coerceIn(0f, 1f),
                tone.coerceIn(0f, 1f),
            ),
        ),
    )

internal class ArtworkTones(
    seed: ArtworkSeed,
) {
    private val hue = seed.hue
    private val accentSaturation =
        (ACCENT_SATURATION_FLOOR + seed.saturation * ACCENT_SATURATION_RANGE)
            .coerceAtMost(ACCENT_SATURATION_CEILING)
    private val secondarySaturation = accentSaturation * SECONDARY_SATURATION_RATIO
    private val tertiaryHue = (hue + TERTIARY_HUE_SHIFT) % FULL_CIRCLE_DEGREES
    private val tertiarySaturation = accentSaturation * TERTIARY_SATURATION_RATIO

    fun primary(tone: Float): Color = toneColor(hue, accentSaturation, tone)

    fun secondary(tone: Float): Color = toneColor(hue, secondarySaturation, tone)

    fun tertiary(tone: Float): Color = toneColor(tertiaryHue, tertiarySaturation, tone)

    fun neutral(tone: Float): Color = toneColor(hue, NEUTRAL_SATURATION, tone)

    fun neutralVariant(tone: Float): Color = toneColor(hue, NEUTRAL_VARIANT_SATURATION, tone)
}
