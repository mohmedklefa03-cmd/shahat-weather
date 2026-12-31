package ly.mihwar.weather.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Grain
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.Water
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import ly.mihwar.weather.data.model.AiBriefTopic
import ly.mihwar.weather.data.model.DailyForecastItem
import ly.mihwar.weather.data.model.WeatherMood
import ly.mihwar.weather.data.model.WeatherScenario
import ly.mihwar.weather.ui.components.HourlySplineScrubber
import ly.mihwar.weather.ui.components.MihwarHairline
import ly.mihwar.weather.ui.components.MihwarTonalSurface
import ly.mihwar.weather.ui.components.SculpturalAiOrb
import ly.mihwar.weather.ui.components.moodIconFor
import ly.mihwar.weather.ui.theme.LocalMoodPalette
import ly.mihwar.weather.ui.theme.MihwarColors

private enum class BentoMetricId { PRECIP, WIND, ROADS, DUST_OR_SEA }

private data class BentoSpec(
    val id: BentoMetricId,
    val shortLabel: String,
    val icon: ImageVector,
    val heroValue: String,
    val shortStatus: String,
    val expandedTitle: String,
    val details: List<Pair<String, String>>
)

/**
 * 2027 Flagship Editorial Home Screen (Zero Box Soup):
 * - Open negative space, tonal depth, and subtle hairlines instead of bordered rectangles
 * - Compact hazard pill badge above the Readex Pro Light (300) hero temperature
 * - Sculptural Living AI Orb overlapping the top-center of a borderless brief + 3 instant cached chips
 * - Glowing interactive Compose Canvas temperature spline scrubber (no raw Material Slider)
 * - 4 zero-truncation Bento tiles with full-row-width expansion (no uneven neighbor heights)
 * - Compact borderless 7-Day Outlook Strip with min-max gradient temperature range bars
 */
@Composable
fun HomeScreen(
    scenario: WeatherScenario,
    selectedMoodPreset: WeatherMood,
    selectedHourIndex: Int,
    onSelectMoodPreset: (WeatherMood) -> Unit,
    onSelectHourIndex: (Int) -> Unit,
    onOpenCityPicker: () -> Unit,
    onOpenModelsTab: () -> Unit,
    modifier: Modifier = Modifier
) {
    val moodPalette = LocalMoodPalette.current
    val safeIndex = selectedHourIndex.coerceIn(0, scenario.hourlyPoints.lastIndex)
    val activeHour = scenario.hourlyPoints[safeIndex]

    var selectedAiTopic by remember { mutableStateOf(AiBriefTopic.ROAD_TONIGHT) }
    var expandedMetric by remember { mutableStateOf<BentoMetricId?>(null) }

    val activeBrief = remember(scenario, selectedAiTopic) { scenario.briefFor(selectedAiTopic) }

    val bentoSpecs = remember(activeHour, scenario.city) {
        val precipCard = BentoSpec(
            id = BentoMetricId.PRECIP,
            shortLabel = if (activeHour.snowfallCm > 0.0) "الثلوج" else "الهطول",
            icon = if (activeHour.snowfallCm > 0.0) Icons.Rounded.AcUnit else Icons.Rounded.WaterDrop,
            heroValue = if (activeHour.snowfallCm > 0.0) "${activeHour.snowfallCm} سم" else "${activeHour.rainMm} مم",
            shortStatus = if (activeHour.snowfallCm > 0.0) "ثلج ${activeHour.precipProbPct}%" else "احتمال ${activeHour.precipProbPct}%",
            expandedTitle = "تفاصيل الثلوج والهطول",
            details = listOf(
                "كمية المطر" to "${activeHour.rainMm} مم",
                "تساقط الثلج" to "${activeHour.snowfallCm} سم",
                "تراكم الثلج" to "${activeHour.snowDepthCm} سم",
                "مستوى التجمد" to "${activeHour.freezingLevelMeters} م"
            )
        )

        val windCard = BentoSpec(
            id = BentoMetricId.WIND,
            shortLabel = "الرياح",
            icon = Icons.Rounded.Air,
            heroValue = "${activeHour.windSpeedKmh} كم/س",
            shortStatus = "هبّات ${activeHour.windGustsKmh}",
            expandedTitle = "الرياح والضغط الجوي",
            details = listOf(
                "السرعة" to "${activeHour.windSpeedKmh} كم/س",
                "أقصى هبّة" to "${activeHour.windGustsKmh} كم/س",
                "الاتجاه" to activeHour.windDirAr,
                "الضغط الجوي" to "${activeHour.pressureHpa} hPa"
            )
        )

        val roadStatus = when {
            activeHour.tempC <= 0 -> "خطر انجماد"
            activeHour.tempC <= 2 -> "صقيع محتمل"
            activeHour.visibilityKm < 1.0 -> "ضباب كثيف"
            else -> "طرق سالكة"
        }
        val roadCard = BentoSpec(
            id = BentoMetricId.ROADS,
            shortLabel = "الطرق",
            icon = Icons.Rounded.Visibility,
            heroValue = "${activeHour.visibilityKm} كم",
            shortStatus = roadStatus,
            expandedTitle = "الرؤية والصقيع على الطرق",
            details = listOf(
                "مدى الرؤية" to "${activeHour.visibilityKm} كم",
                "الرطوبة" to "${activeHour.humidityPct}%",
                "نقطة الندى" to "${activeHour.dewPointC}°",
                "غطاء السحب" to "${activeHour.cloudCoverPct}%"
            )
        )

        val fourthCard = if (scenario.city.isCoastal && activeHour.coastalWaveMeters != null) {
            val seaShort = when {
                activeHour.coastalWaveMeters >= 2.2 -> "بحر هائج"
                activeHour.coastalWaveMeters >= 1.2 -> "موج معتدل"
                else -> "بحر هادئ"
            }
            BentoSpec(
                id = BentoMetricId.DUST_OR_SEA,
                shortLabel = "البحر",
                icon = Icons.Rounded.Water,
                heroValue = "${activeHour.coastalWaveMeters} م",
                shortStatus = seaShort,
                expandedTitle = "أمواج البحر والغبار CAMS",
                details = listOf(
                    "ارتفاع الموج" to "${activeHour.coastalWaveMeters} م",
                    "الغبار CAMS" to "${activeHour.dustUgM3} µg/m³",
                    "PM10 / PM2.5" to "${activeHour.pm10UgM3} / ${activeHour.pm25UgM3}",
                    "مؤشر AOD" to "${activeHour.aerosolOpticalDepth}"
                )
            )
        } else {
            val dustShort = when {
                activeHour.dustUgM3 >= 300 -> "غبار كثيف"
                activeHour.dustUgM3 >= 100 -> "غبار متوسط"
                else -> "هواء نقي"
            }
            BentoSpec(
                id = BentoMetricId.DUST_OR_SEA,
                shortLabel = "الغبار",
                icon = Icons.Rounded.Grain,
                heroValue = "${activeHour.dustUgM3}",
                shortStatus = dustShort,
                expandedTitle = "جودة الهواء والغبار الصحراوي (CAMS)",
                details = listOf(
                    "الغبار" to "${activeHour.dustUgM3} µg/m³",
                    "PM10" to "${activeHour.pm10UgM3} µg/m³",
                    "PM2.5" to "${activeHour.pm25UgM3} µg/m³",
                    "مؤشر AOD" to "${activeHour.aerosolOpticalDepth}"
                )
            )
        }

        listOf(precipCard, windCard, roadCard, fourthCard)
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 20.dp,
            end = 20.dp,
            top = 12.dp,
            bottom = 126.dp
        ),
        verticalArrangement = Arrangement.spacedBy(22.dp)
    ) {
        // 1) Minimalist Borderless Top Bar: Manual City Selector + Model Agreement Confidence Chip
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Color(0x520B141E))
                            .clickable { onOpenCityPicker() }
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(MihwarColors.ShahatGold)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = scenario.city.nameAr,
                            style = MaterialTheme.typography.titleLarge,
                            color = MihwarColors.TextPrimary
                        )
                        Spacer(Modifier.width(3.dp))
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = "تغيير المدينة",
                            tint = MihwarColors.TextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(moodPalette.accent.copy(alpha = 0.14f))
                            .clickable { onOpenModelsTab() }
                            .padding(horizontal = 13.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "توافق النماذج ${scenario.modelAgreementPct}%",
                            style = MaterialTheme.typography.labelLarge,
                            color = moodPalette.accent
                        )
                    }
                }

                // Subtle Milestone 1 Mood Preview Switcher (borderless tonal chips)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(WeatherMood.entries) { mood ->
                        val active = mood == selectedMoodPreset
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(
                                    if (active) moodPalette.accent
                                    else Color(0x4D0B141E)
                                )
                                .clickable { onSelectMoodPreset(mood) }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = mood.arabicLabel,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                color = if (active) moodPalette.onAccent else MihwarColors.TextSecondary
                            )
                        }
                    }
                }
            }
        }

        // 2) Open Sculptural Hero: Compact Hazard Pill (if active) + Readex Pro Light (300) Giant Temp
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp, bottom = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Sleek compact hazard pill above hero temp (only during active hazards)
                scenario.hazardBadgeAr?.let { badge ->
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(moodPalette.accent.copy(alpha = 0.16f))
                            .padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(moodPalette.accent)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = badge,
                            style = MaterialTheme.typography.labelMedium,
                            color = MihwarColors.TextPrimary
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                }

                Text(
                    text = "${scenario.city.regionAr} • ${scenario.city.elevationMeters} م • ${activeHour.hourLabel}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MihwarColors.TextMuted
                )

                // Sculptural Light (300) Hero Temperature
                Text(
                    text = "${activeHour.tempC}°",
                    style = MaterialTheme.typography.displayLarge,
                    color = MihwarColors.TextPrimary
                )

                Text(
                    text = activeHour.conditionAr,
                    style = MaterialTheme.typography.headlineSmall,
                    color = moodPalette.accent
                )

                Spacer(Modifier.height(8.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "المحسوسة ${activeHour.feelsLikeC}°",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MihwarColors.TextSecondary
                    )
                    Text("•", style = MaterialTheme.typography.bodyMedium, color = MihwarColors.TextMuted)
                    Text(
                        text = "العظمى ${scenario.hiTempC}°  /  الصغرى ${scenario.loTempC}°",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MihwarColors.TextSecondary
                    )
                }
            }
        }

        // 3) Sculptural Living AI Orb Overlapping Top-Center of Borderless Tonal Brief + 3 Instant Chips
        item {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.TopCenter
            ) {
                // Borderless tonal brief surface with top inset for overlapping orb
                MihwarTonalSurface(
                    modifier = Modifier.padding(top = 26.dp),
                    cornerRadius = 28.dp,
                    contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 36.dp, bottom = 18.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "موجز مِحور الذكي",
                            style = MaterialTheme.typography.labelLarge,
                            color = moodPalette.accent
                        )

                        Crossfade(
                            targetState = activeBrief,
                            animationSpec = tween(220),
                            label = "aiBriefSwitch"
                        ) { brief ->
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = brief.decisionLine1,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MihwarColors.TextPrimary,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Text(
                                    text = brief.decisionLine2,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MihwarColors.TextSecondary,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }

                        MihwarHairline(modifier = Modifier.padding(vertical = 2.dp))

                        // 3 Pre-Cached Instant Contextual Switch Chips (zero per-user API calls)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
                        ) {
                            AiBriefTopic.entries.forEach { topic ->
                                val active = topic == selectedAiTopic
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(
                                            if (active) moodPalette.accent.copy(alpha = 0.22f)
                                            else Color(0x38FFFFFF)
                                        )
                                        .clickable { selectedAiTopic = topic }
                                        .padding(horizontal = 11.dp, vertical = 7.dp)
                                ) {
                                    Text(
                                        text = topic.chipLabelAr,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                        color = if (active) moodPalette.accent else MihwarColors.TextSecondary,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }

                // Sculptural Living AI Orb overlapping top-center of brief surface
                SculpturalAiOrb(size = 54.dp)
            }
        }

        // 4) Open Interactive Glowing Compose Canvas Temperature Spline Scrubber (No Raw Slider / No Box)
        item {
            HourlySplineScrubber(
                points = scenario.hourlyPoints,
                selectedIndex = safeIndex,
                onSelectIndex = onSelectHourIndex
            )
        }

        // 5) Bento Grid: Zero Truncation on 360dp + Full-Row-Width Expansion (No Uneven Neighbor Heights)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "المؤشرات الحية",
                    style = MaterialTheme.typography.titleLarge,
                    color = MihwarColors.TextPrimary,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )

                // Expanded Full-Row-Width Panel when any Bento tile is selected
                val expandedSpec = bentoSpecs.find { it.id == expandedMetric }
                AnimatedVisibility(
                    visible = expandedSpec != null,
                    enter = fadeIn(tween(200)) + expandVertically(),
                    exit = fadeOut(tween(180)) + shrinkVertically()
                ) {
                    expandedSpec?.let { spec ->
                        MihwarTonalSurface(
                            expanded = true,
                            cornerRadius = 26.dp,
                            contentPadding = PaddingValues(18.dp),
                            onClick = { expandedMetric = null }
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = spec.icon,
                                            contentDescription = null,
                                            tint = moodPalette.accent,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = spec.expandedTitle,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MihwarColors.TextPrimary
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "إغلاق",
                                        tint = MihwarColors.TextSecondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }

                                Row(
                                    verticalAlignment = Alignment.Bottom,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = spec.heroValue,
                                        style = MaterialTheme.typography.displayMedium,
                                        color = MihwarColors.TextPrimary
                                    )
                                    Text(
                                        text = spec.shortStatus,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = moodPalette.accent,
                                        modifier = Modifier.padding(bottom = 6.dp)
                                    )
                                }

                                MihwarHairline()

                                // Balanced 2x2 details grid inside the full-width expanded card
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    spec.details.chunked(2).forEach { pair ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                                        ) {
                                            pair.forEach { (k, v) ->
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = k,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MihwarColors.TextMuted
                                                    )
                                                    Text(
                                                        text = v,
                                                        style = MaterialTheme.typography.titleMedium,
                                                        color = MihwarColors.TextPrimary
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Balanced 2x2 Compact Tonal Tiles (strictly: short label + 1 hero value + 2-word status)
                bentoSpecs.chunked(2).forEach { rowSpecs ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        rowSpecs.forEach { spec ->
                            val isSelected = spec.id == expandedMetric
                            CompactBentoTile(
                                spec = spec,
                                isSelected = isSelected,
                                onClick = {
                                    expandedMetric = if (isSelected) null else spec.id
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        // 6) Compact Borderless 7-Day Outlook Strip with Smooth Min-Max Gradient Bars
        item {
            SevenDayOutlookStrip(days = scenario.dailyOutlook)
        }

        // 7) Minimalist Solar/Lunar Hairline Row + CC BY 4.0 Open Data Attribution
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                MihwarHairline()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    InlineMetaPair("الشروق", scenario.sunriseTime)
                    InlineMetaPair("الغروب", scenario.sunsetTime)
                    InlineMetaPair("UV", "${activeHour.uvIndex}")
                    InlineMetaPair("القمر", scenario.moonPhaseAr)
                }
                MihwarHairline()
                Text(
                    text = "مصادر البيانات المفتوحة (CC BY 4.0): Open-Meteo • ECMWF • DWD (ICON-EU/Global) • NOAA (GFS) • CAMS — معاينة المرحلة 1",
                    style = MaterialTheme.typography.labelSmall,
                    color = MihwarColors.TextMuted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp)
                )
            }
        }
    }
}

@Composable
private fun CompactBentoTile(
    spec: BentoSpec,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val moodPalette = LocalMoodPalette.current
    MihwarTonalSurface(
        modifier = modifier,
        expanded = isSelected,
        cornerRadius = 22.dp,
        contentPadding = PaddingValues(horizontal = 15.dp, vertical = 14.dp),
        onClick = onClick
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = spec.icon,
                    contentDescription = null,
                    tint = moodPalette.accent,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = spec.shortLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = MihwarColors.TextSecondary,
                    maxLines = 1
                )
            }
            Text(
                text = spec.heroValue,
                style = MaterialTheme.typography.displaySmall,
                color = MihwarColors.TextPrimary,
                maxLines = 1
            )
            Text(
                text = spec.shortStatus,
                style = MaterialTheme.typography.labelMedium,
                color = if (isSelected) moodPalette.accent else MihwarColors.TextMuted,
                maxLines = 1
            )
        }
    }
}

/**
 * Borderless 7-Day Outlook Strip separated by delicate hairlines,
 * featuring proportional min-max gradient temperature range bars and rain/snow probability.
 */
@Composable
private fun SevenDayOutlookStrip(days: List<DailyForecastItem>) {
    if (days.isEmpty()) return
    val moodPalette = LocalMoodPalette.current
    val weekMin = remember(days) { days.minOf { it.minTempC } }
    val weekMax = remember(days) { days.maxOf { it.maxTempC } }
    val weekSpan = (weekMax - weekMin).coerceAtLeast(1).toFloat()

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = "توقعات 7 أيام",
            style = MaterialTheme.typography.titleLarge,
            color = MihwarColors.TextPrimary,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
        )

        MihwarTonalSurface(
            cornerRadius = 26.dp,
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Column {
                days.forEachIndexed { idx, day ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Day name
                        Text(
                            text = day.dayNameAr,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = if (idx == 0) FontWeight.Bold else FontWeight.Medium,
                            color = if (idx == 0) MihwarColors.TextPrimary else MihwarColors.TextSecondary,
                            modifier = Modifier.width(62.dp),
                            maxLines = 1
                        )

                        // Icon + Rain/Snow probability
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.width(60.dp)
                        ) {
                            Icon(
                                imageVector = moodIconFor(day.mood),
                                contentDescription = null,
                                tint = if (day.isSnow) MihwarColors.AlertIce
                                else if (day.precipProbPct >= 40) moodPalette.accent
                                else MihwarColors.ShahatGold,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = if (day.precipProbPct >= 15) "${day.precipProbPct}%" else "",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (day.isSnow) MihwarColors.AlertIce else moodPalette.accent,
                                maxLines = 1
                            )
                        }

                        // Min Temp
                        Text(
                            text = "${day.minTempC}°",
                            style = MaterialTheme.typography.labelLarge,
                            color = MihwarColors.TextMuted,
                            textAlign = TextAlign.End,
                            modifier = Modifier.width(34.dp)
                        )

                        Spacer(Modifier.width(8.dp))

                        // Smooth Min-Max Gradient Temperature Range Bar
                        val startFrac = ((day.minTempC - weekMin) / weekSpan).coerceIn(0f, 1f)
                        val endFrac = ((day.maxTempC - weekMin) / weekSpan).coerceIn(startFrac + 0.10f, 1f)
                        Canvas(
                            modifier = Modifier
                                .weight(1f)
                                .height(6.dp)
                        ) {
                            val r = CornerRadius(size.height / 2f, size.height / 2f)
                            // Track
                            drawRoundRect(
                                color = Color(0x1EFFFFFF),
                                topLeft = Offset.Zero,
                                size = size,
                                cornerRadius = r
                            )
                            // Proportional active bar
                            val barStart = size.width * startFrac
                            val barW = (size.width * (endFrac - startFrac)).coerceAtLeast(size.height)
                            drawRoundRect(
                                brush = Brush.horizontalGradient(
                                    colors = listOf(
                                        MihwarColors.AlertIce,
                                        MihwarColors.SeafoamMint,
                                        MihwarColors.ShahatGold
                                    ),
                                    startX = 0f,
                                    endX = size.width
                                ),
                                topLeft = Offset(barStart, 0f),
                                size = Size(barW, size.height),
                                cornerRadius = r
                            )
                        }

                        Spacer(Modifier.width(8.dp))

                        // Max Temp
                        Text(
                            text = "${day.maxTempC}°",
                            style = MaterialTheme.typography.labelLarge,
                            color = MihwarColors.TextPrimary,
                            textAlign = TextAlign.Start,
                            modifier = Modifier.width(34.dp)
                        )
                    }

                    if (idx < days.lastIndex) {
                        MihwarHairline()
                    }
                }
            }
        }
    }
}

@Composable
private fun InlineMetaPair(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = MihwarColors.TextMuted)
        Spacer(Modifier.height(2.dp))
        Text(text = value, style = MaterialTheme.typography.labelLarge, color = MihwarColors.TextPrimary)
    }
}
