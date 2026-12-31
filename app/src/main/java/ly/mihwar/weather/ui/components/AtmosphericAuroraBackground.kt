package ly.mihwar.weather.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import ly.mihwar.weather.data.model.WeatherMood
import ly.mihwar.weather.ui.theme.MihwarColors
import ly.mihwar.weather.ui.theme.toPalette
import kotlin.math.sin
import kotlin.random.Random

/**
 * Adaptive Atmospheric Aurora background featuring:
 * - Mood-driven aurora glow (native RenderEffect blur ONLY on Android 12+, fast radial fallback on Android 8–11).
 * - Ultra-subtle slow-breathing asymmetric isobar contour lines in the upper hero echoing the Mihwar app icon.
 * - Minimal falling snow particles exclusively on SNOW_FROST mood.
 */
@Composable
fun AtmosphericAuroraBackground(
    mood: WeatherMood,
    reducedMotion: Boolean = false,
    modifier: Modifier = Modifier
) {
    val palette = mood.toPalette()

    val topColor by animateColorAsState(
        targetValue = palette.auroraTop,
        animationSpec = tween(if (reducedMotion) 180 else 750),
        label = "auroraTop"
    )
    val midColor by animateColorAsState(
        targetValue = palette.auroraMid,
        animationSpec = tween(if (reducedMotion) 180 else 750),
        label = "auroraMid"
    )
    val accentColor by animateColorAsState(
        targetValue = palette.accent,
        animationSpec = tween(if (reducedMotion) 180 else 750),
        label = "auroraAccent"
    )

    val drift: Float
    val snowPhase: Float
    if (reducedMotion) {
        drift = 0f
        snowPhase = 0f
    } else {
        val infinite = rememberInfiniteTransition(label = "auroraMotion")
        val animDrift by infinite.animateFloat(
            initialValue = 0f,
            targetValue = 6.28318f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 16000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "drift"
        )
        val animSnow by infinite.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 9500, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "snowFall"
        )
        drift = animDrift
        snowPhase = animSnow
    }

    val snowFlakes = remember {
        val rng = Random(2027)
        List(28) {
            Triple(
                rng.nextFloat(),
                rng.nextFloat(),
                1.3f + rng.nextFloat() * 2.1f
            )
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        // Layer 1: Base dark gradient + atmospheric aurora lobes (native blur on Android 12+ only)
        val auroraModifier = if (MihwarColors.supportsNativeBlur) {
            Modifier.fillMaxSize().blur(28.dp)
        } else {
            Modifier.fillMaxSize()
        }

        Canvas(modifier = auroraModifier) {
            drawRect(
                brush = Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.00f to topColor,
                        0.34f to midColor,
                        0.68f to MihwarColors.BaseBackground,
                        1.00f to MihwarColors.BaseBackground
                    )
                )
            )

            val dx = sin(drift) * size.width * 0.055f
            val dy = sin(drift * 0.7f) * size.height * 0.025f

            val primaryCenter = Offset(size.width * 0.74f + dx, size.height * 0.13f + dy)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(accentColor.copy(alpha = 0.24f), Color.Transparent),
                    center = primaryCenter,
                    radius = size.width * 0.76f
                ),
                radius = size.width * 0.76f,
                center = primaryCenter
            )

            val secondaryCenter = Offset(size.width * 0.20f - dx * 0.65f, size.height * 0.28f - dy)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(midColor.copy(alpha = 0.38f), Color.Transparent),
                    center = secondaryCenter,
                    radius = size.width * 0.62f
                ),
                radius = size.width * 0.62f,
                center = secondaryCenter
            )
        }

        // Layer 2: Ultra-subtle slow-breathing asymmetric topographic isobar lines in hero sky
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val breath = sin(drift) * 8f
            val ridgeColor = MihwarColors.SeafoamMint

            val ridges = listOf(
                Triple(0.11f, 0.055f, 1.1f),
                Triple(0.165f, 0.085f, 1.3f),
                Triple(0.225f, 0.11f, 1.5f),
                Triple(0.29f, 0.065f, 1.1f)
            )

            ridges.forEachIndexed { idx, (yFrac, alpha, strokeW) ->
                val yBase = h * yFrac + breath * (1f + idx * 0.22f)
                val p = Path().apply {
                    moveTo(-w * 0.08f, yBase + 46f)
                    cubicTo(
                        w * 0.22f, yBase + 28f,
                        w * 0.42f, yBase - 42f,
                        w * 0.64f, yBase - 32f
                    )
                    cubicTo(
                        w * 0.84f, yBase - 22f,
                        w * 0.94f, yBase + 24f,
                        w * 1.08f, yBase + 6f
                    )
                }
                drawPath(
                    path = p,
                    color = ridgeColor.copy(alpha = alpha),
                    style = Stroke(width = strokeW, cap = StrokeCap.Round)
                )
            }
        }

        // Layer 3: Gentle minimal falling snow particles on SNOW_FROST mood
        if (palette.hasSnowParticles && !reducedMotion) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                snowFlakes.forEachIndexed { idx, (fx, startY, radius) ->
                    val speed = 0.62f + (idx % 4) * 0.16f
                    val yFrac = (startY + snowPhase * speed) % 1f
                    val sway = sin(drift + idx * 0.85f) * 12f
                    val x = (size.width * fx + sway).coerceIn(0f, size.width)
                    val y = size.height * 0.54f * yFrac
                    val fade = (1f - yFrac).coerceIn(0f, 1f) * 0.48f
                    drawCircle(
                        color = Color(0xFFE0F2FE).copy(alpha = fade),
                        radius = radius,
                        center = Offset(x, y)
                    )
                }
            }
        }
    }
}
