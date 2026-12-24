package ch.openbard.app.ui.theme

import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.ColorUtils
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

internal data class ArtworkSeed(
    val hue: Float,
    val saturation: Float,
)

private const val HUE_BUCKETS = 24
private const val MAX_SAMPLES_PER_AXIS = 32
private const val MIN_ALPHA = 0.5f
private const val MIN_SATURATION = 0.12f
private const val MIN_LIGHTNESS = 0.1f
private const val MAX_LIGHTNESS = 0.9f
private const val MID_LIGHTNESS = 0.5f
private const val LIGHTNESS_WEIGHT = 1.4f
private const val MIN_CENTER_BIAS = 0.1f
private const val MIN_BUCKET_COUNT = 6
private const val MIN_BUCKET_WEIGHT = 4f
private const val FULL_CIRCLE_DEGREES = 360f
private const val DEGREES_TO_RADIANS = (PI / 180.0).toFloat()

internal fun extractArtworkSeed(pixels: PixelMap): ArtworkSeed? {
    val hsl = FloatArray(3)
    val weights = FloatArray(HUE_BUCKETS)
    val sinSums = DoubleArray(HUE_BUCKETS)
    val cosSums = DoubleArray(HUE_BUCKETS)
    val saturationSums = FloatArray(HUE_BUCKETS)
    val counts = IntArray(HUE_BUCKETS)
    val step = maxOf(1, minOf(pixels.width, pixels.height) / MAX_SAMPLES_PER_AXIS)

    for (y in 0 until pixels.height step step) {
        for (x in 0 until pixels.width step step) {
            val color = pixels[x, y]
            val weight =
                if (color.alpha < MIN_ALPHA) {
                    0f
                } else {
                    sampleWeight(color.toArgb(), hsl)
                }
            if (weight <= 0f) continue

            val hue = hsl[0]
            val radians = hue * DEGREES_TO_RADIANS
            val bucket =
                ((hue / FULL_CIRCLE_DEGREES) * HUE_BUCKETS)
                    .toInt()
                    .coerceIn(0, HUE_BUCKETS - 1)
            weights[bucket] += weight
            sinSums[bucket] += sin(radians) * weight
            cosSums[bucket] += cos(radians) * weight
            saturationSums[bucket] += hsl[1] * weight
            counts[bucket]++
        }
    }

    var bestBucket = -1
    var bestWeight = 0f
    for (bucket in weights.indices) {
        if (weights[bucket] > bestWeight) {
            bestWeight = weights[bucket]
            bestBucket = bucket
        }
    }
    val hasSeed =
        bestBucket >= 0 &&
            counts[bestBucket] >= MIN_BUCKET_COUNT &&
            bestWeight >= MIN_BUCKET_WEIGHT
    if (!hasSeed) return null

    val meanHue = Math.toDegrees(atan2(sinSums[bestBucket], cosSums[bestBucket])).toFloat()
    val hue = if (meanHue < 0f) meanHue + FULL_CIRCLE_DEGREES else meanHue
    val saturation = (saturationSums[bestBucket] / bestWeight).coerceIn(0f, 1f)
    return ArtworkSeed(hue = hue, saturation = saturation)
}

private fun sampleWeight(
    argb: Int,
    outHsl: FloatArray,
): Float {
    ColorUtils.colorToHSL(argb, outHsl)
    val saturation = outHsl[1]
    val lightness = outHsl[2]
    val hasColor = saturation >= MIN_SATURATION && lightness in MIN_LIGHTNESS..MAX_LIGHTNESS
    if (!hasColor) return 0f

    val centerBias =
        (1f - abs(lightness - MID_LIGHTNESS) * LIGHTNESS_WEIGHT).coerceAtLeast(MIN_CENTER_BIAS)
    return saturation * centerBias
}
