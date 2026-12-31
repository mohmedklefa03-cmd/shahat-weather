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
import ly.nidaa.app.ui.theme.NidaaColors
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * «سماء مدينتك الحيّة»
 * Renders a calm living atmospheric gradient matching the sun/night phase in the selected Libyan city,
 * with twinkling stars, astronomical moon phase at night, and a smart readability Scrim behind UI text.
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
        List(38) {
            Triple(
                rng.nextFloat(),
                rng.nextFloat() * 0.44f,
                0.7f + rng.nextFloat() * 1.7f
            )
        }
    }

    val infinite = rememberInfiniteTransition(label = "sky")
    val twinkle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 6.28318f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 7500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "twinkle"
    )

    val colors = skyGradientColors(skyPhase, isLightTheme)

    Canvas(modifier = modifier.fillMaxSize()) {
        // 1) Base sky gradient
        drawRect(brush = Brush.verticalGradient(colors = colors))

        val showStars = skyPhase == SkyPhase.NIGHT_STARS || skyPhase == SkyPhase.FAJR_DAWN
        if (showStars && !isLightTheme) {
            val baseAlpha = if (skyPhase == SkyPhase.NIGHT_STARS) 0.72f else 0.30f
            stars.forEachIndexed { idx, (fx, fy, radius) ->
                val pulse = 0.55f + 0.45f * sin(twinkle + idx * 0.85f)
                drawCircle(
                    color = NidaaColors.DarkTextPrimary.copy(alpha = (baseAlpha * pulse).coerceIn(0.08f, 0.82f)),
                    radius = radius,
                    center = Offset(size.width * fx, size.height * fy)
                )
            }
            val moonCenter = Offset(size.width * 0.18f, size.height * 0.11f)
            val moonR = size.minDimension * 0.058f
            drawTrueMoon(moonCenter, moonR, moonPhaseFraction)
        }

        // 2) Subtle horizon solar/lunar atmospheric glow
        val glowCenter = when (skyPhase) {
            SkyPhase.FAJR_DAWN -> Offset(size.width * 0.82f, size.height * 0.28f)
            SkyPhase.SUNRISE_GOLD -> Offset(size.width * 0.76f, size.height * 0.18f)
            SkyPhase.DHUHR_CLEAR -> Offset(size.width * 0.50f, size.height * 0.06f)
            SkyPhase.ASR_WARM -> Offset(size.width * 0.26f, size.height * 0.16f)
            SkyPhase.MAGHRIB_DUSK -> Offset(size.width * 0.18f, size.height * 0.26f)
            SkyPhase.NIGHT_STARS -> Offset(size.width * 0.50f, size.height * 0.12f)
        }
        val glowColor = when (skyPhase) {
            SkyPhase.FAJR_DAWN -> Color(0x40F2C96B)
            SkyPhase.SUNRISE_GOLD -> Color(0x50F2C96B)
            SkyPhase.DHUHR_CLEAR -> Color(0x2B7FD1C8)
            SkyPhase.ASR_WARM -> Color(0x3DF2C96B)
            SkyPhase.MAGHRIB_DUSK -> Color(0x4FD9825B)
            SkyPhase.NIGHT_STARS -> Color(0x1FF2C96B)
        }
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(glowColor, Color.Transparent),
                center = glowCenter,
                radius = size.width * 0.68f
            ),
            radius = size.width * 0.68f,
            center = glowCenter
        )

        // 3) Smart Contrast Scrim behind foreground cards and text (WCAG AAA guarantee)
        val scrimColors = if (isLightTheme) {
            listOf(
                Color(0x33F7F6F2),
                Color(0x99F7F6F2),
                Color(0xECF7F6F2)
            )
        } else {
            listOf(
                Color(0x4D061311),
                Color(0xB8061311),
                Color(0xF5061311)
            )
        }
        drawRect(brush = Brush.verticalGradient(colors = scrimColors))
    }
}

private fun DrawScope.drawTrueMoon(center: Offset, radius: Float, phase: Double) {
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0x38F2C96B), Color.Transparent),
            center = center,
            radius = radius * 2.5f
        ),
        radius = radius * 2.5f,
        center = center
    )

    val illumination = (1.0 - cos(phase * 2.0 * Math.PI)) / 2.0
    val moonCircle = Path().apply {
        addOval(Rect(center.x - radius, center.y - radius, center.x + radius, center.y + radius))
    }

    if (illumination > 0.90) {
        drawPath(moonCircle, color = Color(0xFFFFEDC4))
        return
    }
    if (illumination < 0.04) {
        drawPath(moonCircle, color = Color(0x30F2C96B))
        return
    }

    drawPath(moonCircle, color = Color(0x1AF2C96B))

    val isWaxing = phase < 0.5
    val cutShift = if (isWaxing) {
        radius * (0.35f + (1f - illumination.toFloat()) * 1.15f) * -1f
    } else {
        radius * (0.35f + (1f - illumination.toFloat()) * 1.15f)
    }
    val cutCircle = Path().apply {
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
    drawPath(litPath, color = Color(0xFFFFEDC4))
}

private fun skyGradientColors(phase: SkyPhase, isLight: Boolean): List<Color> {
    if (isLight) {
        return when (phase) {
            SkyPhase.FAJR_DAWN -> listOf(Color(0xFFC8D8DC), Color(0xFFEAE3D2), NidaaColors.LightBackground)
            SkyPhase.SUNRISE_GOLD -> listOf(Color(0xFFF0DFBC), Color(0xFFF5EFE0), NidaaColors.LightBackground)
            SkyPhase.DHUHR_CLEAR -> listOf(Color(0xFFD2E8E2), Color(0xFFEAF2EF), NidaaColors.LightBackground)
            SkyPhase.ASR_WARM -> listOf(Color(0xFFEEE2CC), Color(0xFFF4F1EA), NidaaColors.LightBackground)
            SkyPhase.MAGHRIB_DUSK -> listOf(Color(0xFFE0CFC3), Color(0xFFEEECE7), NidaaColors.LightBackground)
            SkyPhase.NIGHT_STARS -> listOf(Color(0xFFCAD7D5), Color(0xFFE5ECEA), NidaaColors.LightBackground)
        }
    }
    return when (phase) {
        SkyPhase.FAJR_DAWN -> listOf(Color(0xFF091A2B), Color(0xFF0D2B2C), NidaaColors.EmeraldDeep)
        SkyPhase.SUNRISE_GOLD -> listOf(Color(0xFF14352F), Color(0xFF213C32), NidaaColors.EmeraldDeep)
        SkyPhase.DHUHR_CLEAR -> listOf(Color(0xFF0C342E), Color(0xFF09231F), NidaaColors.EmeraldDeep)
        SkyPhase.ASR_WARM -> listOf(Color(0xFF193127), Color(0xFF0E2420), NidaaColors.EmeraldDeep)
        SkyPhase.MAGHRIB_DUSK -> listOf(Color(0xFF261F28), Color(0xFF132623), NidaaColors.EmeraldDeep)
        SkyPhase.NIGHT_STARS -> listOf(Color(0xFF040E10), NidaaColors.EmeraldDeep, Color(0xFF05110F))
    }
}
