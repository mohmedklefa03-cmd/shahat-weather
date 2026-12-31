package ly.mihwar.weather.ui.screens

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import ly.mihwar.weather.data.model.HourlyPrecipBar
import ly.mihwar.weather.data.model.ModelSnapshot
import ly.mihwar.weather.data.model.WeatherScenario
import ly.mihwar.weather.ui.components.MihwarHairline
import ly.mihwar.weather.ui.components.MihwarTonalSurface
import ly.mihwar.weather.ui.theme.LocalMoodPalette
import ly.mihwar.weather.ui.theme.MihwarColors

/**
 * Complete Milestone 2 Models Comparison Screen («النماذج»):
 * - Sculptural Radial Model Convergence Arc blending ECMWF, ICON-EU/Global, and GFS
 * - Side-by-side model comparison rows (Temperature, 24h Rain mm, 24h Snow cm, Wind Gusts)
 * - Hourly rain/snow probability bars over the next 24 hours
 * - Visible CC BY 4.0 Open-Meteo / ECMWF / DWD / NOAA / CAMS attribution
 */
@Composable
fun ModelsScreen(
    scenario: WeatherScenario,
    modifier: Modifier = Modifier
) {
    val moodPalette = LocalMoodPalette.current
    val modelColors = listOf(
        MihwarColors.AlertIce,     // ECMWF
        MihwarColors.SeafoamMint,  // ICON-EU / ICON-Global
        MihwarColors.ShahatGold    // GFS
    )

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 126.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // Header
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "توافق النماذج العالمية",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MihwarColors.TextPrimary
                )
                Text(
                    text = "${scenario.city.nameAr} • ${scenario.city.regionAr} • " +
                        if (scenario.city.latitude >= 30.0) "نطاق ICON-EU عالي الدقة (6.5 كم)"
                        else "نطاق ICON-Global لجنوب ليبيا",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MihwarColors.TextSecondary
                )
            }
        }

        // 1) Sculptural Radial Model Convergence Arc
        item {
            MihwarTonalSurface(
                cornerRadius = 28.dp,
                contentPadding = PaddingValues(vertical = 22.dp, horizontal = 18.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ModelConvergenceArc(
                        agreementPct = scenario.modelAgreementPct,
                        tempSpreadC = scenario.modelSpreadTempC,
                        verdictAr = scenario.modelAgreementVerdictAr,
                        modelColors = modelColors
                    )

                    // Legend dots for the 3 converging tracks
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        ModelLegendDot("ECMWF", modelColors[0])
                        ModelLegendDot(
                            if (scenario.city.latitude >= 30.0) "ICON-EU" else "ICON-Global",
                            modelColors[1]
                        )
                        ModelLegendDot("GFS", modelColors[2])
                    }
                }
            }
        }

        // 2) Side-by-Side Model Rows (Temp, 24h Rain mm, 24h Snow cm, Wind Gusts)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "مقارنة التوقعات (24 ساعة)",
                    style = MaterialTheme.typography.titleLarge,
                    color = MihwarColors.TextPrimary,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )

                MihwarTonalSurface(
                    cornerRadius = 26.dp,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Column {
                        scenario.models.forEachIndexed { idx, model ->
                            val dotColor = modelColors.getOrElse(idx) { moodPalette.accent }
                            ModelComparisonRow(model = model, accentDot = dotColor)
                            if (idx < scenario.models.lastIndex) {
                                MihwarHairline()
                            }
                        }
                    }
                }
            }
        }

        // 3) Hourly Rain / Snow Probability Bars
        item {
            val bars = if (scenario.hourlyPrecipBars.isNotEmpty()) {
                scenario.hourlyPrecipBars
            } else {
                scenario.hourlyPoints.map {
                    HourlyPrecipBar(
                        hourLabel = it.hourLabel.take(2),
                        precipProbPct = it.precipProbPct,
                        rainMm = it.rainMm,
                        snowCm = it.snowfallCm
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "احتمال المطر والثلج الساعي",
                        style = MaterialTheme.typography.titleLarge,
                        color = MihwarColors.TextPrimary
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ModelLegendDot("مطر", Color(0xFF56CCF2))
                        ModelLegendDot("ثلج", MihwarColors.AlertIce)
                    }
                }

                MihwarTonalSurface(
                    cornerRadius = 26.dp,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 18.dp)
                ) {
                    HourlyPrecipBarsChart(bars = bars)
                }
            }
        }

        // 4) CC BY 4.0 Attribution
        item {
            Text(
                text = "مصادر النماذج المفتوحة (CC BY 4.0): Open-Meteo Forecast API • ECMWF IFS 0.25° • DWD ICON-EU / Global • NOAA GFS Seamless • CAMS Air Quality",
                style = MaterialTheme.typography.labelSmall,
                color = MihwarColors.TextMuted,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp)
            )
        }
    }
}

/**
 * Sculptural 240° multi-ring radial convergence arc blending ECMWF, ICON, and GFS tracks
 * into a single editorial confidence score.
 */
@Composable
private fun ModelConvergenceArc(
    agreementPct: Int,
    tempSpreadC: Double,
    verdictAr: String,
    modelColors: List<Color>
) {
    val moodPalette = LocalMoodPalette.current
    val animatedFrac by animateFloatAsState(
        targetValue = (agreementPct / 100f).coerceIn(0.15f, 1f),
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessVeryLow
        ),
        label = "convergenceArc"
    )

    Box(
        modifier = Modifier.size(236.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(236.dp)) {
            val startAngle = 150f
            val totalSweep = 240f
            val activeSweep = totalSweep * animatedFrac

            val tracks = listOf(
                Triple(10.dp.toPx(), 7.dp.toPx(), modelColors[0]),
                Triple(24.dp.toPx(), 5.5.dp.toPx(), modelColors[1]),
                Triple(37.dp.toPx(), 4.5.dp.toPx(), modelColors[2])
            )

            tracks.forEachIndexed { idx, (inset, strokePx, color) ->
                val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
                val topLeft = Offset(inset, inset)

                // Track background
                drawArc(
                    color = Color(0x18FFFFFF),
                    startAngle = startAngle,
                    sweepAngle = totalSweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )

                // Converging active luminous arc
                val ringFactor = 1f - idx * 0.04f
                val sweep = (activeSweep * ringFactor).coerceAtMost(totalSweep)
                drawArc(
                    brush = Brush.sweepGradient(
                        colors = listOf(color.copy(alpha = 0.55f), color, moodPalette.accent),
                        center = center
                    ),
                    startAngle = startAngle,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(top = 12.dp)
        ) {
            Text(
                text = "الثقة المجمّعة",
                style = MaterialTheme.typography.labelSmall,
                color = MihwarColors.TextMuted
            )
            Text(
                text = "$agreementPct%",
                style = MaterialTheme.typography.displayMedium,
                color = MihwarColors.TextPrimary
            )
            Text(
                text = "فارق الحرارة ±${tempSpreadC}°",
                style = MaterialTheme.typography.labelMedium,
                color = moodPalette.accent
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = verdictAr,
                style = MaterialTheme.typography.labelSmall,
                color = MihwarColors.TextSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 24.dp)
            )
        }
    }
}

@Composable
private fun ModelComparisonRow(
    model: ModelSnapshot,
    accentDot: Color
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Box(
                modifier = Modifier
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(accentDot)
            )
            Spacer(Modifier.width(10.dp))
            Column {
                Text(
                    text = model.modelNameAr,
                    style = MaterialTheme.typography.titleMedium,
                    color = MihwarColors.TextPrimary
                )
                val sub = if (!model.available) {
                    "غير متوفر مؤقتاً"
                } else {
                    val snowPart = if (model.snowCm > 0.0) " • ثلج ${model.snowCm} سم" else ""
                    "مطر ${model.precipMm} مم$snowPart • هبّات ${model.windGustKmh} كم/س"
                }
                Text(
                    text = sub,
                    style = MaterialTheme.typography.labelMedium,
                    color = MihwarColors.TextSecondary
                )
            }
        }

        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = if (model.available) "${model.tempC}°" else "—",
                style = MaterialTheme.typography.displaySmall,
                color = if (model.available) accentDot else MihwarColors.TextMuted
            )
            if (model.available) {
                Text(
                    text = "احتمال ${model.precipProbPct}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = MihwarColors.TextMuted
                )
            }
        }
    }
}

@Composable
private fun HourlyPrecipBarsChart(bars: List<HourlyPrecipBar>) {
    val shown = bars.take(10)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(128.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom
    ) {
        shown.forEach { bar ->
            val barColor = if (bar.isSnow) MihwarColors.AlertIce else Color(0xFF56CCF2)
            val heightFrac = (bar.precipProbPct / 100f).coerceIn(0.06f, 1f)

            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Bottom
            ) {
                Text(
                    text = if (bar.precipProbPct >= 10) "${bar.precipProbPct}%" else "—",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (bar.precipProbPct >= 30) barColor else MihwarColors.TextMuted,
                    maxLines = 1
                )
                Spacer(Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .width(12.dp)
                        .height(74.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color(0x16FFFFFF)),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height((74f * heightFrac).dp)
                            .clip(RoundedCornerShape(50))
                            .background(
                                Brush.verticalGradient(
                                    listOf(barColor, barColor.copy(alpha = 0.45f))
                                )
                            )
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = bar.hourLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MihwarColors.TextSecondary,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun ModelLegendDot(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MihwarColors.TextSecondary
        )
    }
}
