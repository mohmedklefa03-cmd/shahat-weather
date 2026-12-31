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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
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
import ly.mihwar.weather.data.model.MihwarSettings
import ly.mihwar.weather.data.model.ModelSnapshot
import ly.mihwar.weather.data.model.TempUnit
import ly.mihwar.weather.data.model.UnitFormatter
import ly.mihwar.weather.data.model.WeatherScenario
import ly.mihwar.weather.ui.components.MihwarHairline
import ly.mihwar.weather.ui.components.MihwarTonalSurface
import ly.mihwar.weather.ui.theme.LocalMoodPalette
import ly.mihwar.weather.ui.theme.MihwarColors
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Evaluates whether the 3 global weather models (ECMWF, ICON, GFS) significantly diverge
 * on a given row metric so the comparison table can highlight disagreement immediately.
 */
object ModelDivergenceEvaluator {
    fun isIntDivergent(values: List<Int>, threshold: Int): Boolean {
        if (values.size < 2) return false
        return (values.max() - values.min()) >= threshold
    }

    fun isDoubleDivergent(values: List<Double>, threshold: Double): Boolean {
        if (values.size < 2) return false
        return (values.max() - values.min()) >= threshold
    }
}

private data class ComparisonTableRow(
    val labelAr: String,
    val unitSuffixAr: String,
    val ecmwfVal: String,
    val iconVal: String,
    val gfsVal: String,
    val isDivergent: Boolean
)

/**
 * Upgraded Milestone 3 Models Comparison Screen («النماذج»):
 * - Proper statusBars + displayCutout safe top padding
 * - Sculptural Radial Model Convergence Arc blending ECMWF, ICON-EU/Global, and GFS
 * - 4-column RTL side-by-side comparison table (العنصر | ECMWF | ICON-EU | GFS) with
 *   instant amber divergence highlighting (temp >= 2°C, rain prob >= 25%, gusts >= 18 km/h)
 * - Hourly rain/snow probability bars + CC BY 4.0 attribution
 */
@Composable
fun ModelsScreen(
    scenario: WeatherScenario,
    settings: MihwarSettings,
    modifier: Modifier = Modifier
) {
    val moodPalette = LocalMoodPalette.current
    val topSafePadding = WindowInsets.statusBars.union(WindowInsets.displayCutout)
        .asPaddingValues()
        .calculateTopPadding()

    val modelColors = listOf(
        MihwarColors.AlertIce,     // ECMWF
        MihwarColors.SeafoamMint,  // ICON-EU / ICON-Global
        MihwarColors.ShahatGold    // GFS
    )

    val ecmwf = scenario.models.getOrNull(0)
    val icon = scenario.models.getOrNull(1)
    val gfs = scenario.models.getOrNull(2)
    val availableModels = listOfNotNull(ecmwf, icon, gfs).filter { it.available }

    val tableRows = buildComparisonRows(
        ecmwf = ecmwf,
        icon = icon,
        gfs = gfs,
        available = availableModels,
        settings = settings
    )
    val divergentCount = tableRows.count { it.isDivergent }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 18.dp,
            end = 18.dp,
            top = topSafePadding + 18.dp,
            bottom = 128.dp
        ),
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
                contentPadding = PaddingValues(vertical = 20.dp, horizontal = 18.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ModelConvergenceArc(
                        agreementPct = scenario.modelAgreementPct,
                        tempSpreadC = scenario.modelSpreadTempC,
                        tempUnit = settings.tempUnit,
                        verdictAr = scenario.modelAgreementVerdictAr,
                        modelColors = modelColors,
                        reducedMotion = settings.reducedMotion
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        ModelLegendDot("ECMWF", modelColors[0])
                        ModelLegendDot(scenario.city.preferredIconLabelAr, modelColors[1])
                        ModelLegendDot("GFS", modelColors[2])
                    }
                }
            }
        }

        // 2) 4-Column RTL Side-by-Side Comparison Table with Amber Divergence Highlighting
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "مقارنة النماذج جنباً إلى جنب",
                        style = MaterialTheme.typography.titleLarge,
                        color = MihwarColors.TextPrimary
                    )
                    if (divergentCount > 0) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(Color(0x28F6C276))
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(MihwarColors.AlertWarning)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = "تباين ($divergentCount)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MihwarColors.AlertWarning,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                MihwarTonalSurface(
                    cornerRadius = 26.dp,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        // Table Header Row: العنصر | ECMWF | ICON-EU | GFS
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "العنصر",
                                style = MaterialTheme.typography.labelMedium,
                                color = MihwarColors.TextMuted,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1.35f)
                            )
                            TableHeaderColumn("ECMWF", modelColors[0], Modifier.weight(1f))
                            TableHeaderColumn(
                                scenario.city.preferredIconLabelAr,
                                modelColors[1],
                                Modifier.weight(1f)
                            )
                            TableHeaderColumn("GFS", modelColors[2], Modifier.weight(1f))
                        }

                        MihwarHairline(modifier = Modifier.padding(vertical = 4.dp))

                        // Comparison Rows
                        tableRows.forEachIndexed { idx, row ->
                            val rowBg = if (row.isDivergent) Color(0x24F6C276) else Color.Transparent
                            val labelColor = if (row.isDivergent) MihwarColors.AlertWarning else MihwarColors.TextSecondary
                            val valColor = if (row.isDivergent) MihwarColors.AlertWarning else MihwarColors.TextPrimary

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(rowBg)
                                    .padding(horizontal = 8.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier.weight(1.35f),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (row.isDivergent) {
                                        Box(
                                            modifier = Modifier
                                                .size(6.dp)
                                                .clip(CircleShape)
                                                .background(MihwarColors.AlertWarning)
                                        )
                                        Spacer(Modifier.width(5.dp))
                                    }
                                    Column {
                                        Text(
                                            text = row.labelAr,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = labelColor,
                                            fontWeight = if (row.isDivergent) FontWeight.Bold else FontWeight.Medium,
                                            maxLines = 1
                                        )
                                        if (row.unitSuffixAr.isNotEmpty()) {
                                            Text(
                                                text = row.unitSuffixAr,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MihwarColors.TextMuted,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }

                                TableValueCell(row.ecmwfVal, valColor, row.isDivergent, Modifier.weight(1f))
                                TableValueCell(row.iconVal, valColor, row.isDivergent, Modifier.weight(1f))
                                TableValueCell(row.gfsVal, valColor, row.isDivergent, Modifier.weight(1f))
                            }

                            if (idx < tableRows.lastIndex) {
                                MihwarHairline(modifier = Modifier.padding(horizontal = 6.dp))
                            }
                        }

                        if (divergentCount > 0) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "الصفوف المظللة بالعنبر تشير إلى تباين ملحوظ بين النماذج (فارق حرارة ≥ 2° أو مطر ≥ 25%).",
                                style = MaterialTheme.typography.labelSmall,
                                color = MihwarColors.TextMuted,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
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

private fun buildComparisonRows(
    ecmwf: ModelSnapshot?,
    icon: ModelSnapshot?,
    gfs: ModelSnapshot?,
    available: List<ModelSnapshot>,
    settings: MihwarSettings
): List<ComparisonTableRow> {
    fun fmt(m: ModelSnapshot?, selector: (ModelSnapshot) -> String): String =
        if (m == null || !m.available) "—" else selector(m)

    fun fmtDecimal(v: Double): String =
        if (v < 0.05) "0" else String.format(Locale.US, "%.1f", v)

    val tempUnit = settings.tempUnit
    val windUnit = settings.windUnit

    return listOf(
        ComparisonTableRow(
            labelAr = "الحرارة",
            unitSuffixAr = tempUnit.symbol,
            ecmwfVal = fmt(ecmwf) { UnitFormatter.formatTemp(it.tempC, tempUnit) },
            iconVal = fmt(icon) { UnitFormatter.formatTemp(it.tempC, tempUnit) },
            gfsVal = fmt(gfs) { UnitFormatter.formatTemp(it.tempC, tempUnit) },
            isDivergent = ModelDivergenceEvaluator.isIntDivergent(available.map { it.tempC }, 2)
        ),
        ComparisonTableRow(
            labelAr = "المحسوسة",
            unitSuffixAr = tempUnit.symbol,
            ecmwfVal = fmt(ecmwf) { UnitFormatter.formatTemp(it.feelsLikeC, tempUnit) },
            iconVal = fmt(icon) { UnitFormatter.formatTemp(it.feelsLikeC, tempUnit) },
            gfsVal = fmt(gfs) { UnitFormatter.formatTemp(it.feelsLikeC, tempUnit) },
            isDivergent = ModelDivergenceEvaluator.isIntDivergent(available.map { it.feelsLikeC }, 2)
        ),
        ComparisonTableRow(
            labelAr = "احتمال المطر",
            unitSuffixAr = "%",
            ecmwfVal = fmt(ecmwf) { "${it.precipProbPct}%" },
            iconVal = fmt(icon) { "${it.precipProbPct}%" },
            gfsVal = fmt(gfs) { "${it.precipProbPct}%" },
            isDivergent = ModelDivergenceEvaluator.isIntDivergent(available.map { it.precipProbPct }, 25)
        ),
        ComparisonTableRow(
            labelAr = "كمية المطر",
            unitSuffixAr = "مم / 24س",
            ecmwfVal = fmt(ecmwf) { fmtDecimal(it.precipMm) },
            iconVal = fmt(icon) { fmtDecimal(it.precipMm) },
            gfsVal = fmt(gfs) { fmtDecimal(it.precipMm) },
            isDivergent = ModelDivergenceEvaluator.isDoubleDivergent(available.map { it.precipMm }, 5.0)
        ),
        ComparisonTableRow(
            labelAr = "تساقط الثلج",
            unitSuffixAr = "سم / 24س",
            ecmwfVal = fmt(ecmwf) { fmtDecimal(it.snowCm) },
            iconVal = fmt(icon) { fmtDecimal(it.snowCm) },
            gfsVal = fmt(gfs) { fmtDecimal(it.snowCm) },
            isDivergent = ModelDivergenceEvaluator.isDoubleDivergent(available.map { it.snowCm }, 1.0)
        ),
        ComparisonTableRow(
            labelAr = "الرياح",
            unitSuffixAr = windUnit.symbolAr,
            ecmwfVal = fmt(ecmwf) { "${UnitFormatter.convertWind(it.windSpeedKmh, windUnit)}" },
            iconVal = fmt(icon) { "${UnitFormatter.convertWind(it.windSpeedKmh, windUnit)}" },
            gfsVal = fmt(gfs) { "${UnitFormatter.convertWind(it.windSpeedKmh, windUnit)}" },
            isDivergent = ModelDivergenceEvaluator.isIntDivergent(available.map { it.windSpeedKmh }, 15)
        ),
        ComparisonTableRow(
            labelAr = "الهبّات",
            unitSuffixAr = windUnit.symbolAr,
            ecmwfVal = fmt(ecmwf) { "${UnitFormatter.convertWind(it.windGustKmh, windUnit)}" },
            iconVal = fmt(icon) { "${UnitFormatter.convertWind(it.windGustKmh, windUnit)}" },
            gfsVal = fmt(gfs) { "${UnitFormatter.convertWind(it.windGustKmh, windUnit)}" },
            isDivergent = ModelDivergenceEvaluator.isIntDivergent(available.map { it.windGustKmh }, 18)
        )
    )
}

@Composable
private fun TableHeaderColumn(
    label: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(accent)
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MihwarColors.TextPrimary,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            maxLines = 1
        )
    }
}

@Composable
private fun TableValueCell(
    value: String,
    color: Color,
    bold: Boolean,
    modifier: Modifier = Modifier
) {
    Text(
        text = value,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = if (bold) FontWeight.Bold else FontWeight.SemiBold,
        color = color,
        textAlign = TextAlign.Center,
        maxLines = 1,
        modifier = modifier
    )
}

@Composable
private fun ModelConvergenceArc(
    agreementPct: Int,
    tempSpreadC: Double,
    tempUnit: TempUnit,
    verdictAr: String,
    modelColors: List<Color>,
    reducedMotion: Boolean
) {
    val moodPalette = LocalMoodPalette.current
    val targetFrac = (agreementPct / 100f).coerceIn(0.15f, 1f)
    val animatedFrac by animateFloatAsState(
        targetValue = targetFrac,
        animationSpec = if (reducedMotion) spring(stiffness = Spring.StiffnessHigh)
        else spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessVeryLow),
        label = "convergenceArc"
    )

    val spreadDisplay = when (tempUnit) {
        TempUnit.CELSIUS -> String.format(Locale.US, "%.1f°C", tempSpreadC)
        TempUnit.FAHRENHEIT -> "${(tempSpreadC * 9.0 / 5.0).roundToInt()}°F"
    }

    Box(
        modifier = Modifier.size(224.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(224.dp)) {
            val startAngle = 150f
            val totalSweep = 240f
            val activeSweep = totalSweep * animatedFrac

            val tracks = listOf(
                Triple(10.dp.toPx(), 7.dp.toPx(), modelColors[0]),
                Triple(23.dp.toPx(), 5.5.dp.toPx(), modelColors[1]),
                Triple(35.dp.toPx(), 4.5.dp.toPx(), modelColors[2])
            )

            tracks.forEachIndexed { idx, (inset, strokePx, color) ->
                val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
                val topLeft = Offset(inset, inset)

                drawArc(
                    color = Color(0x18FFFFFF),
                    startAngle = startAngle,
                    sweepAngle = totalSweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )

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
                text = "فارق الحرارة ±$spreadDisplay",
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
