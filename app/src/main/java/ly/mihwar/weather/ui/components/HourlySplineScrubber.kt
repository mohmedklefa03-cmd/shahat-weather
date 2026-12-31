package ly.mihwar.weather.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import ly.mihwar.weather.data.model.HourlyWeatherPoint
import ly.mihwar.weather.data.model.WeatherMood
import ly.mihwar.weather.ui.theme.LocalMoodPalette
import ly.mihwar.weather.ui.theme.MihwarColors
import kotlin.math.roundToInt

/**
 * 2027 Interactive Glowing Temperature Spline Curve Scrubber (replaces raw Material Slider):
 * - Smooth cubic Bézier spline curve with soft ambient glow + under-curve gradient fill
 * - Luminous draggable thumb + vertical crosshair guide
 * - Crisp hourly icons, timestamps, and tabular temps above the spline
 * - RTL-native drag & tap gestures with subtle haptic ticks on snapped hours
 */
@Composable
fun HourlySplineScrubber(
    points: List<HourlyWeatherPoint>,
    selectedIndex: Int,
    onSelectIndex: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    if (points.size < 2) return

    val moodPalette = LocalMoodPalette.current
    val haptics = LocalHapticFeedback.current
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val currentSelected by rememberUpdatedState(selectedIndex)
    val currentCallback by rememberUpdatedState(onSelectIndex)
    var lastHapticIdx by remember { mutableIntStateOf(selectedIndex) }

    val safeIndex = selectedIndex.coerceIn(0, points.lastIndex)
    val active = points[safeIndex]

    fun indexFromX(xPx: Float, widthPx: Float): Int {
        val pad = 18f
        val usable = (widthPx - pad * 2f).coerceAtLeast(1f)
        val rawFrac = ((xPx - pad) / usable).coerceIn(0f, 1f)
        val logicalFrac = if (isRtl) 1f - rawFrac else rawFrac
        return (logicalFrac * points.lastIndex).roundToInt().coerceIn(0, points.lastIndex)
    }

    fun emitIndex(idx: Int) {
        if (idx != lastHapticIdx) {
            lastHapticIdx = idx
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
        if (idx != currentSelected) {
            currentCallback(idx)
        }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        // Editorial section header + live scrubbed readout
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "المسار الساعي",
                style = MaterialTheme.typography.titleLarge,
                color = MihwarColors.TextPrimary
            )
            Text(
                text = "${active.hourLabel} • هطول ${active.precipProbPct}% • رياح ${active.windSpeedKmh} كم/س",
                style = MaterialTheme.typography.labelMedium,
                color = moodPalette.accent
            )
        }

        Spacer(Modifier.height(14.dp))

        // Crisp hourly icons + labels + temps sitting directly above spline nodes
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            points.forEachIndexed { idx, pt ->
                val isSelected = idx == safeIndex
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clickable { emitIndex(idx) }
                        .padding(horizontal = 2.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = pt.hourLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isSelected) moodPalette.accent else MihwarColors.TextMuted
                    )
                    Spacer(Modifier.height(5.dp))
                    Icon(
                        imageVector = moodIconFor(pt.mood),
                        contentDescription = null,
                        tint = if (isSelected) moodPalette.accent else MihwarColors.TextSecondary.copy(alpha = 0.78f),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "${pt.tempC}°",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) MihwarColors.TextPrimary else MihwarColors.TextSecondary
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        // Interactive Glowing Spline Canvas
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(94.dp)
                .pointerInput(points.size, isRtl) {
                    detectTapGestures { offset ->
                        emitIndex(indexFromX(offset.x, size.width.toFloat()))
                    }
                }
                .pointerInput(points.size, isRtl) {
                    detectHorizontalDragGestures(
                        onDragStart = { offset ->
                            emitIndex(indexFromX(offset.x, size.width.toFloat()))
                        },
                        onHorizontalDrag = { change, _ ->
                            change.consume()
                            emitIndex(indexFromX(change.position.x, size.width.toFloat()))
                        }
                    )
                }
        ) {
            val padX = 18.dp.toPx()
            val topPad = 18.dp.toPx()
            val bottomPad = 16.dp.toPx()
            val usableW = (size.width - padX * 2f).coerceAtLeast(1f)
            val usableH = (size.height - topPad - bottomPad).coerceAtLeast(1f)

            val minT = points.minOf { it.tempC }.toFloat()
            val maxT = points.maxOf { it.tempC }.toFloat()
            val spanT = (maxT - minT).coerceAtLeast(3f)

            val coords = points.mapIndexed { idx, pt ->
                val fracX = idx.toFloat() / points.lastIndex.toFloat()
                val x = if (isRtl) size.width - padX - fracX * usableW else padX + fracX * usableW
                val normY = (pt.tempC - minT) / spanT
                val y = topPad + (1f - normY) * usableH
                Offset(x, y)
            }

            // Build smooth cubic spline through all points
            val splinePath = Path().apply {
                moveTo(coords.first().x, coords.first().y)
                for (i in 0 until coords.lastIndex) {
                    val p0 = coords[i]
                    val p1 = coords[i + 1]
                    val midX = (p0.x + p1.x) / 2f
                    cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
                }
            }

            // Soft luminous gradient fill beneath the spline
            val fillPath = Path().apply {
                addPath(splinePath)
                lineTo(coords.last().x, size.height - 4.dp.toPx())
                lineTo(coords.first().x, size.height - 4.dp.toPx())
                close()
            }
            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        moodPalette.accent.copy(alpha = 0.24f),
                        moodPalette.accent.copy(alpha = 0.04f),
                        Color.Transparent
                    ),
                    startY = topPad,
                    endY = size.height
                )
            )

            // Subtle baseline hair
            drawLine(
                color = Color(0x18FFFFFF),
                start = Offset(padX, size.height - 4.dp.toPx()),
                end = Offset(size.width - padX, size.height - 4.dp.toPx()),
                strokeWidth = 1f
            )

            // Outer glowing spline halo
            drawPath(
                path = splinePath,
                color = moodPalette.accent.copy(alpha = 0.30f),
                style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round)
            )

            // Crisp luminous primary spline stroke
            drawPath(
                path = splinePath,
                brush = Brush.horizontalGradient(
                    listOf(MihwarColors.SeafoamMint, moodPalette.accent, MihwarColors.ShahatGold)
                ),
                style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round)
            )

            // Inactive subtle node ticks
            coords.forEachIndexed { idx, pt ->
                if (idx != safeIndex) {
                    drawCircle(
                        color = MihwarColors.TextSecondary.copy(alpha = 0.45f),
                        radius = 2.4.dp.toPx(),
                        center = pt
                    )
                }
            }

            // Active node: vertical crosshair guide + luminous draggable thumb
            val activeCoord = coords[safeIndex]
            drawLine(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        moodPalette.accent.copy(alpha = 0.0f),
                        moodPalette.accent.copy(alpha = 0.65f),
                        moodPalette.accent.copy(alpha = 0.12f)
                    ),
                    startY = 0f,
                    endY = size.height
                ),
                start = Offset(activeCoord.x, 2.dp.toPx()),
                end = Offset(activeCoord.x, size.height - 4.dp.toPx()),
                strokeWidth = 1.4.dp.toPx()
            )

            // Luminous thumb outer bloom
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(moodPalette.accent.copy(alpha = 0.55f), Color.Transparent),
                    center = activeCoord,
                    radius = 18.dp.toPx()
                ),
                radius = 18.dp.toPx(),
                center = activeCoord
            )
            // Accent ring
            drawCircle(
                color = moodPalette.accent,
                radius = 8.dp.toPx(),
                center = activeCoord
            )
            // Crisp white center
            drawCircle(
                color = Color.White,
                radius = 4.2.dp.toPx(),
                center = activeCoord
            )
        }
    }
}

fun moodIconFor(mood: WeatherMood): ImageVector = when (mood) {
    WeatherMood.SNOW_FROST -> Icons.Rounded.AcUnit
    WeatherMood.RAIN_STORM -> Icons.Rounded.WaterDrop
    WeatherMood.FOG_MIST -> Icons.Rounded.Cloud
    WeatherMood.DUST_GHIBLI -> Icons.Rounded.Air
    WeatherMood.CLEAR_SUNNY -> Icons.Rounded.WbSunny
}
