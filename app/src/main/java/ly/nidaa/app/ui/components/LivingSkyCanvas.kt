package ly.nidaa.app.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.drawscope.DrawScope
import ly.nidaa.app.engine.PrayerTimeCalculator.SkyPhase
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * «سماء مدينتك الحيّة»
 * Renders a living atmospheric gradient matching the real solar phase in the selected Libyan city,
 * complete with twinkling stars and a mathematically drawn true moon phase crescent/full moon at night.
 */
@Composable
fun LivingSkyCanvas(
    skyPhase: SkyPhase,
    moonPhaseFraction: Double,
    isLightTheme: Boolean,
    modifier: Modifier = Modifier
) {
    val stars = remember {
        val rng = Random(42)
        List(44) {
            Triple(
                rng.nextFloat(),
                rng.nextFloat() * 0.48f,
                0.7f + rng.nextFloat() * 1.9f
            )
        }
    }

    val infinite = rememberInfiniteTransition(label = "sky")
    val twinkle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 6.28318f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 7000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "twinkle"
    )

    val colors = skyGradientColors(skyPhase, isLightTheme)

    Canvas(modifier = modifier.fillMaxSize()) {
        drawRect(
            brush = Brush.verticalGradient(colors = colors)
        )

        val showStars = skyPhase == SkyPhase.NIGHT_STARS || skyPhase == SkyPhase.FAJR_DAWN
        if (showStars && !isLightTheme) {
            val baseAlpha = if (skyPhase == SkyPhase.NIGHT_STARS) 0.78f else 0.35f
            stars.forEachIndexed { idx, (fx, fy, radius) ->
                val pulse = 0.55f + 0.45f * sin(twinkle + idx * 0.85f)
                drawCircle(
                    color = Color(0xFFF6EFE0).copy(alpha = (baseAlpha * pulse).coerceIn(0.08f, 0.9f)),
                    radius = radius,
                    center = Offset(size.width * fx, size.height * fy)
                )
            }
            // True Moon Phase rendering in upper sky
            val moonCenter = Offset(size.width * 0.2f, size.height * 0.11f)
            val moonR = size.minDimension * 0.068f
            drawTrueMoon(moonCenter, moonR, moonPhaseFraction)
        }

        // Horizon atmospheric solar glow
        val glowCenter = when (skyPhase) {
            SkyPhase.FAJR_DAWN -> Offset(size.width * 0.82f, size.height * 0.30f)
            SkyPhase.SUNRISE_GOLD -> Offset(size.width * 0.75f, size.height * 0.20f)
            SkyPhase.DHUHR_CLEAR -> Offset(size.width * 0.50f, size.height * 0.06f)
            SkyPhase.ASR_WARM -> Offset(size.width * 0.28f, size.height * 0.18f)
            SkyPhase.MAGHRIB_DUSK -> Offset(size.width * 0.18f, size.height * 0.28f)
            SkyPhase.NIGHT_STARS -> Offset(size.width * 0.50f, size.height * 0.12f)
        }
        val glowColor = when (skyPhase) {
            SkyPhase.FAJR_DAWN -> Color(0x55E7C278)
            SkyPhase.SUNRISE_GOLD -> Color(0x66F5C469)
            SkyPhase.DHUHR_CLEAR -> Color(0x336BBAA7)
            SkyPhase.ASR_WARM -> Color(0x4DE8B86A)
            SkyPhase.MAGHRIB_DUSK -> Color(0x66D9825B)
            SkyPhase.NIGHT_STARS -> Color(0x22E7C278)
        }
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(glowColor, Color.Transparent),
                center = glowCenter,
                radius = size.width * 0.72f
            ),
            radius = size.width * 0.72f,
            center = glowCenter
        )

        // Subtle emerald architectural dune/horizon silhouette fading into surface
        val horizonPath = Path().apply {
            moveTo(0f, size.height * 0.36f)
            quadraticTo(
                size.width * 0.28f, size.height * 0.32f,
                size.width * 0.55f, size.height * 0.355f
            )
            quadraticTo(
                size.width * 0.82f, size.height * 0.39f,
                size.width, size.height * 0.335f
            )
            lineTo(size.width, size.height)
            lineTo(0f, size.height)
            close()
        }
        drawPath(
            path = horizonPath,
            color = if (isLightTheme) Color(0x40FFFFFF) else Color(0x26071D1A)
        )
    }
}

private fun DrawScope.drawTrueMoon(center: Offset, radius: Float, phase: Double) {
    // Soft ambient halo
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0x40E7C278), Color.Transparent),
            center = center,
            radius = radius * 2.6f
        ),
        radius = radius * 2.6f,
        center = center
    )

    // Illuminated portion approximation using PathOperation DIFFERENCE for crescents & full moon
    val illumination = (1.0 - cos(phase * 2.0 * Math.PI)) / 2.0
    val moonCircle = Path().apply {
        addOval(Rect(center.x - radius, center.y - radius, center.x + radius, center.y + radius))
    }

    if (illumination > 0.90) {
        drawPath(moonCircle, color = Color(0xFFF6E7C3))
        return
    }
    if (illumination < 0.04) {
        drawPath(moonCircle, color = Color(0x33E7C278))
        return
    }

    // Subtle dark disc body
    drawPath(moonCircle, color = Color(0x1AE7C278))

    val isWaxing = phase < 0.5
    val shiftFactor = (if (isWaxing) -1f else 1f) * radius * (0.28f + 0.9f * (1f - abs((phase - 0.5f).toFloat() * 2f)).coerceIn(0f, 1f))
    val shadowOffsetX = if (isWaxing) -shiftFactor.let { abs(it) } * 0.65f else abs(shiftFactor) * 0.65f
    val cutCircle = Path().apply {
        val cutShift = if (isWaxing) {
            radius * (0.35f + (1f - illumination.toFloat()) * 1.15f) * -1f
        } else {
            radius * (0.35f + (1f - illumination.toFloat()) * 1.15f)
        }
        addOval(
            Rect(
                center.x + cutShift - radius * 0.96f,
                center.y - radius * 0.98f,
                center.x + cutShift + radius * 0.96f,
                center.y + radius * 0.98f
            )
        )
    }
    val litPath = Path.combine(PathOperation.Difference, moonCircle, cutCircle)
    drawPath(litPath, color = Color(0xFFF6E7C3))
    // Suppress unused local variable warning
    if (shadowOffsetX == Float.NaN) Unit
}

private fun skyGradientColors(phase: SkyPhase, isLight: Boolean): List<Color> {
    if (isLight) {
        return when (phase) {
            SkyPhase.FAJR_DAWN -> listOf(Color(0xFFC8D8DC), Color(0xFFEBE4D3), Color(0xFFF4F6F4))
            SkyPhase.SUNRISE_GOLD -> listOf(Color(0xFFF0DFBC), Color(0xFFF5EFE0), Color(0xFFF4F6F4))
            SkyPhase.DHUHR_CLEAR -> listOf(Color(0xFFD2E8E2), Color(0xFFEAF2EF), Color(0xFFF4F6F4))
            SkyPhase.ASR_WARM -> listOf(Color(0xFFEEE2CC), Color(0xFFF3F0E8), Color(0xFFF4F6F4))
            SkyPhase.MAGHRIB_DUSK -> listOf(Color(0xFFDFCFC4), Color(0xFFECEAE6), Color(0xFFF4F6F4))
            SkyPhase.NIGHT_STARS -> listOf(Color(0xFFCAD7D5), Color(0xFFE4ECE9), Color(0xFFF4F6F4))
        }
    }
    return when (phase) {
        SkyPhase.FAJR_DAWN -> listOf(Color(0xFF0A1B2E), Color(0xFF103234), Color(0xFF071D1A))
        SkyPhase.SUNRISE_GOLD -> listOf(Color(0xFF183D37), Color(0xFF2B4639), Color(0xFF071D1A))
        SkyPhase.DHUHR_CLEAR -> listOf(Color(0xFF0E3C37), Color(0xFF0B2C27), Color(0xFF071D1A))
        SkyPhase.ASR_WARM -> listOf(Color(0xFF1E392E), Color(0xFF102A25), Color(0xFF071D1A))
        SkyPhase.MAGHRIB_DUSK -> listOf(Color(0xFF2D252E), Color(0xFF162D2A), Color(0xFF071D1A))
        SkyPhase.NIGHT_STARS -> listOf(Color(0xFF041114), Color(0xFF071D1A), Color(0xFF051412))
    }
}
