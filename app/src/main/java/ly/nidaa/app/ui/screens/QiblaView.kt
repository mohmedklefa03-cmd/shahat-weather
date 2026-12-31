package ly.nidaa.app.ui.screens

import android.hardware.SensorManager
import android.view.HapticFeedbackConstants
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import ly.nidaa.app.data.model.LibyanCity
import ly.nidaa.app.sensor.QiblaReading
import ly.nidaa.app.sensor.QiblaSensorManager
import ly.nidaa.app.ui.components.GlassCard
import ly.nidaa.app.ui.theme.NidaaColors
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun QiblaScreen(
    city: LibyanCity,
    contentPadding: PaddingValues
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            top = contentPadding.calculateTopPadding() + 12.dp,
            bottom = contentPadding.calculateBottomPadding() + 104.dp,
            start = 16.dp,
            end = 16.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "بوصلة القبلة",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "${city.nameAr} (${city.region.arabicName}) • تعمل بدون إنترنت",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        item {
            QiblaView(city)
        }
    }
}

@Composable
fun QiblaView(city: LibyanCity) {
    val context = LocalContext.current
    val view = LocalView.current

    var reading by remember(city) {
        mutableStateOf(
            QiblaReading(
                qiblaBearingDeg = QiblaSensorManager.calculateQiblaBearing(city.latitude, city.longitude)
            )
        )
    }
    var wasAligned by remember { mutableStateOf(false) }

    DisposableEffect(city.id) {
        val manager = QiblaSensorManager(context, city.latitude, city.longitude) { next ->
            reading = next
        }
        manager.start()
        onDispose { manager.stop() }
    }

    LaunchedEffect(reading.isAligned) {
        if (reading.isAligned && !wasAligned) {
            view.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
        }
        wasAligned = reading.isAligned
    }

    val ringColor by animateColorAsState(
        targetValue = if (reading.isAligned) NidaaColors.AlertGreen else NidaaColors.Gold,
        label = "qiblaRing"
    )
    val smoothDial by animateFloatAsState(
        targetValue = -reading.azimuthDeg,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessLow),
        label = "dial"
    )
    val smoothNeedle by animateFloatAsState(
        targetValue = reading.relativeAngleDeg,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
        label = "needle"
    )

    val accuracyColor = when {
        !reading.sensorAvailable || reading.needsCalibration -> NidaaColors.AlertAmber
        reading.accuracyLevel >= SensorManager.SENSOR_STATUS_ACCURACY_HIGH -> NidaaColors.AlertGreen
        else -> NidaaColors.FajrFirstTurquoise
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        GlassCard(highlighted = reading.isAligned, contentPadding = PaddingValues(18.dp)) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = if (reading.isAligned) "✓ أنت متجه نحو القبلة" else "اتجاه القبلة — ${city.nameAr}",
                    style = MaterialTheme.typography.titleLarge,
                    color = if (reading.isAligned) NidaaColors.AlertGreen else MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.height(6.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "الزاوية: ${reading.qiblaBearingDeg.roundToInt()}°",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f))
                            .padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                    Text(
                        text = "دقة المستشعر: ${reading.accuracyArabicLabel}",
                        style = MaterialTheme.typography.labelLarge,
                        color = accuracyColor,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(accuracyColor.copy(alpha = 0.14f))
                            .padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }

                Spacer(Modifier.height(22.dp))

                Box(modifier = Modifier.size(256.dp), contentAlignment = Alignment.Center) {
                    Canvas(modifier = Modifier.size(256.dp)) {
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val r = size.minDimension / 2f - 10f

                        drawCircle(
                            color = ringColor.copy(alpha = if (reading.isAligned) 0.25f else 0.10f),
                            radius = r + 6f,
                            center = center
                        )
                        drawCircle(
                            color = ringColor,
                            radius = r,
                            center = center,
                            style = Stroke(width = if (reading.isAligned) 6f else 3f)
                        )

                        rotate(degrees = smoothDial, pivot = center) {
                            for (deg in 0 until 360 step 15) {
                                val rad = Math.toRadians((deg - 90).toDouble())
                                val isMajor = deg % 90 == 0
                                val innerR = r - if (isMajor) 22f else 11f
                                val start = Offset(
                                    center.x + (innerR * cos(rad)).toFloat(),
                                    center.y + (innerR * sin(rad)).toFloat()
                                )
                                val end = Offset(
                                    center.x + ((r - 3f) * cos(rad)).toFloat(),
                                    center.y + ((r - 3f) * sin(rad)).toFloat()
                                )
                                drawLine(
                                    color = if (deg == 0) NidaaColors.AlertRed else Color(0x88F8FAF9),
                                    start = start,
                                    end = end,
                                    strokeWidth = if (isMajor) 4f else 2f,
                                    cap = StrokeCap.Round
                                )
                            }
                        }

                        val topMarker = Path().apply {
                            moveTo(center.x, center.y - r - 8f)
                            lineTo(center.x - 10f, center.y - r + 10f)
                            lineTo(center.x + 10f, center.y - r + 10f)
                            close()
                        }
                        drawPath(topMarker, color = ringColor)

                        rotate(degrees = smoothNeedle, pivot = center) {
                            val arrow = Path().apply {
                                moveTo(center.x, center.y - r + 30f)
                                lineTo(center.x - 16f, center.y + 10f)
                                lineTo(center.x, center.y - 6f)
                                lineTo(center.x + 16f, center.y + 10f)
                                close()
                            }
                            drawPath(arrow, color = ringColor)

                            drawCircle(
                                color = NidaaColors.EmeraldDeep,
                                radius = 12f,
                                center = Offset(center.x, center.y - r + 30f)
                            )
                            drawCircle(
                                color = ringColor,
                                radius = 12f,
                                center = Offset(center.x, center.y - r + 30f),
                                style = Stroke(width = 3f)
                            )
                        }

                        drawCircle(color = ringColor, radius = 9f, center = center)
                    }
                }

                Spacer(Modifier.height(14.dp))
                val guidance = when {
                    !reading.sensorAvailable -> "هذا الجهاز لا يحتوي على مستشعر بوصلة — اتجه نحو ${reading.qiblaBearingDeg.roundToInt()}° من الشمال."
                    reading.needsCalibration -> "المستشعر يحتاج معايرة: حرّك الهاتف في الهواء على شكل رقم 8 بعيداً عن المعادن."
                    reading.isAligned -> "محاذاة دقيقة نحو الكعبة المشرفة — تقبّل الله طاعتكم"
                    reading.relativeAngleDeg > 0 -> "استدر لليمين بمقدار ${reading.relativeAngleDeg.roundToInt()}°"
                    else -> "استدر لليسار بمقدار ${(-reading.relativeAngleDeg).roundToInt()}°"
                }
                Text(
                    text = guidance,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (reading.isAligned) NidaaColors.AlertGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }

        // Calibration guidance card
        GlassCard(cornerRadius = 18.dp, contentPadding = PaddingValues(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (reading.needsCalibration) Icons.Rounded.WarningAmber else Icons.Rounded.Explore,
                    contentDescription = null,
                    tint = if (reading.needsCalibration) NidaaColors.AlertAmber else MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "لأعلى دقة: ضع الهاتف بشكل مستوٍ وأبعده عن الأغطية المغناطيسية، وعند انخفاض الدقة حرّكه على شكل رقم 8.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
