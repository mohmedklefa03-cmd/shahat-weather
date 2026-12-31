package ly.mihwar.weather.ui.screens

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Grain
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.Water
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import ly.mihwar.weather.data.model.AiBriefTopic
import ly.mihwar.weather.data.model.DailyForecastItem
import ly.mihwar.weather.data.model.MihwarSettings
import ly.mihwar.weather.data.model.TempUnit
import ly.mihwar.weather.data.model.UnitFormatter
import ly.mihwar.weather.data.model.WeatherScenario
import ly.mihwar.weather.ui.components.HourlySplineScrubber
import ly.mihwar.weather.ui.components.MihwarHairline
import ly.mihwar.weather.ui.components.MihwarTonalSurface
import ly.mihwar.weather.ui.components.SculpturalAiOrb
import ly.mihwar.weather.ui.components.moodVectorDrawableRes
import ly.mihwar.weather.ui.theme.LocalMoodPalette
import ly.mihwar.weather.ui.theme.MihwarColors

private enum class BentoMetricId { PRECIP, WIND, ROADS, DUST_OR_SEA }

private data class BentoSpec(
    val id: BentoMetricId,
    val shortLabel: String,
    val icon: ImageVector,
    val heroValue: String,
    val shortStatus: String,
    val detailTitle: String,
    val detailNote: String,
    val details: List<Pair<String, String>>
)

/**
 * Live Editorial Home Screen wired to Open-Meteo (ECMWF + ICON-EU/Global + GFS + CAMS + Marine):
 * - Proper statusBars + displayCutout safe top padding across Android 10–15+
 * - Configurable units (°C/°F, km/h/Knots), Reduced Motion, AI Brief toggle, and Settings entry
 * - RTL-correct 7-day temperature range bar & unified monoline vector weather icons
 * - Zero duplicate Bento expansion: tapping any tile opens a sleek tonal detail bottom sheet
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    scenario: WeatherScenario,
    settings: MihwarSettings,
    selectedHourIndex: Int,
    isRefreshing: Boolean,
    isOfflineFallback: Boolean,
    statusNoteAr: String?,
    onSelectHourIndex: (Int) -> Unit,
    onRefresh: () -> Unit,
    onOpenCityPicker: () -> Unit,
    onOpenModelsTab: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val moodPalette = LocalMoodPalette.current
    val topSafePadding = WindowInsets.statusBars.union(WindowInsets.displayCutout)
        .asPaddingValues()
        .calculateTopPadding()
    val safeIndex = selectedHourIndex.coerceIn(0, (scenario.hourlyPoints.lastIndex).coerceAtLeast(0))
    val activeHour = scenario.hourlyPoints[safeIndex]

    var selectedAiTopic by remember { mutableStateOf(AiBriefTopic.ROAD_TONIGHT) }
    var activeSheetMetric by remember { mutableStateOf<BentoMetricId?>(null) }

    val activeBrief = remember(scenario, selectedAiTopic) { scenario.briefFor(selectedAiTopic) }
    val tempUnit = settings.tempUnit
    val windUnit = settings.windUnit

    val bentoSpecs = remember(activeHour, scenario.city, tempUnit, windUnit) {
        val precipCard = BentoSpec(
            id = BentoMetricId.PRECIP,
            shortLabel = if (activeHour.snowfallCm > 0.0) "الثلوج" else "الهطول",
            icon = if (activeHour.snowfallCm > 0.0) Icons.Rounded.AcUnit else Icons.Rounded.WaterDrop,
            heroValue = if (activeHour.snowfallCm > 0.0) "${activeHour.snowfallCm} سم" else "${activeHour.rainMm} مم",
            shortStatus = if (activeHour.snowfallCm > 0.0) "ثلج ${activeHour.precipProbPct}%" else "احتمال ${activeHour.precipProbPct}%",
            detailTitle = "تفاصيل الثلوج والهطول",
            detailNote = "مستوى التجمد يُحدد الارتفاع الذي يتحول عنده المطر إلى ثلج فوق الجبل الأخضر (شحات 621 م).",
            details = listOf(
                "احتمال الهطول" to "${activeHour.precipProbPct}%",
                "كمية المطر" to "${activeHour.rainMm} مم",
                "تساقط الثلج" to "${activeHour.snowfallCm} سم",
                "تراكم الثلج" to "${activeHour.snowDepthCm} سم",
                "مستوى التجمد" to "${activeHour.freezingLevelMeters} م",
                "غطاء السحب" to "${activeHour.cloudCoverPct}%"
            )
        )

        val windCard = BentoSpec(
            id = BentoMetricId.WIND,
            shortLabel = "الرياح",
            icon = Icons.Rounded.Air,
            heroValue = UnitFormatter.formatWind(activeHour.windSpeedKmh, windUnit),
            shortStatus = "هبّات ${UnitFormatter.convertWind(activeHour.windGustsKmh, windUnit)}",
            detailTitle = "الرياح والضغط الجوي",
            detailNote = "تزداد الهبّات عادة فوق مرتفعات شحات والبيضاء والساحل المكشوف مقارنة بالسرعة المتوسطة.",
            details = listOf(
                "سرعة الرياح" to UnitFormatter.formatWind(activeHour.windSpeedKmh, windUnit),
                "أقصى هبّة" to UnitFormatter.formatWind(activeHour.windGustsKmh, windUnit),
                "الاتجاه" to activeHour.windDirAr,
                "الضغط السطحي" to "${activeHour.pressureHpa} hPa"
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
            detailTitle = "الرؤية والصقيع على الطرق",
            detailNote = "تقارب الحرارة مع نقطة الندى يرفع احتمال تشكّل الضباب الكثيف على الطرق الجبلية مساءً.",
            details = listOf(
                "مدى الرؤية" to "${activeHour.visibilityKm} كم",
                "حالة الطرق" to roadStatus,
                "الرطوبة النسبية" to "${activeHour.humidityPct}%",
                "نقطة الندى" to UnitFormatter.formatTemp(activeHour.dewPointC, tempUnit),
                "الحرارة المحسوسة" to UnitFormatter.formatTemp(activeHour.feelsLikeC, tempUnit),
                "مؤشر UV" to "${activeHour.uvIndex}"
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
                detailTitle = "أمواج البحر وجودة الهواء (CAMS)",
                detailNote = "بيانات ارتفاع الموج من Open-Meteo Marine والغبار الصحراوي من نموذج CAMS الأوروبي.",
                details = listOf(
                    "ارتفاع الموج" to "${activeHour.coastalWaveMeters} م",
                    "حالة البحر" to seaShort,
                    "الغبار الصحراوي" to "${activeHour.dustUgM3} µg/m³",
                    "PM10 / PM2.5" to "${activeHour.pm10UgM3} / ${activeHour.pm25UgM3}",
                    "العمق البصري AOD" to "${activeHour.aerosolOpticalDepth}"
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
                detailTitle = "جودة الهواء والغبار الصحراوي (CAMS)",
                detailNote = "يرصد نموذج CAMS العوالق الترابية ورياح القبلي ومؤشر العمق البصري (AOD) بدقة ساعية.",
                details = listOf(
                    "تركيز الغبار" to "${activeHour.dustUgM3} µg/m³",
                    "جسيمات PM10" to "${activeHour.pm10UgM3} µg/m³",
                    "جسيمات PM2.5" to "${activeHour.pm25UgM3} µg/m³",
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
            top = topSafePadding + 14.dp,
            bottom = 128.dp
        ),
        verticalArrangement = Arrangement.spacedBy(22.dp)
    ) {
        // 1) Minimalist Borderless Top Bar: Manual City Pill + Refresh + Model Agreement + Settings Gear
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                            .padding(horizontal = 13.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(MihwarColors.ShahatGold)
                        )
                        Spacer(Modifier.width(7.dp))
                        Text(
                            text = scenario.city.nameAr,
                            style = MaterialTheme.typography.titleLarge,
                            color = MihwarColors.TextPrimary
                        )
                        Spacer(Modifier.width(2.dp))
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = "تغيير المدينة",
                            tint = MihwarColors.TextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (isRefreshing) {
                            CircularProgressIndicator(
                                modifier = Modifier
                                    .padding(horizontal = 6.dp)
                                    .size(18.dp),
                                strokeWidth = 2.dp,
                                color = moodPalette.accent
                            )
                        } else {
                            IconButton(
                                onClick = onRefresh,
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = "تحديث البيانات",
                                    tint = MihwarColors.TextSecondary,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(moodPalette.accent.copy(alpha = 0.14f))
                                .clickable { onOpenModelsTab() }
                                .padding(horizontal = 11.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "توافق ${scenario.modelAgreementPct}%",
                                style = MaterialTheme.typography.labelLarge,
                                color = moodPalette.accent
                            )
                        }

                        IconButton(
                            onClick = onOpenSettings,
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(Color(0x520B141E))
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = "الإعدادات",
                                tint = MihwarColors.TextSecondary,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }

                // Subtle offline / cached status line when offline
                if (isOfflineFallback || statusNoteAr != null) {
                    Row(
                        modifier = Modifier.padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CloudOff,
                            contentDescription = null,
                            tint = MihwarColors.TextMuted,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = statusNoteAr ?: "وضع أوفلاين — يتم عرض آخر توقعات مخبّأة محلياً",
                            style = MaterialTheme.typography.labelSmall,
                            color = MihwarColors.TextMuted
                        )
                    }
                }
            }
        }

        // 2) Open Sculptural Hero: Compact Hazard Pill + Readex Pro Light (300) Giant Temp
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp, bottom = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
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

                Text(
                    text = UnitFormatter.formatTemp(activeHour.tempC, tempUnit),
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
                        text = "المحسوسة ${UnitFormatter.formatTemp(activeHour.feelsLikeC, tempUnit)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MihwarColors.TextSecondary
                    )
                    Text("•", style = MaterialTheme.typography.bodyMedium, color = MihwarColors.TextMuted)
                    Text(
                        text = "العظمى ${UnitFormatter.formatTemp(scenario.hiTempC, tempUnit)}  /  الصغرى ${UnitFormatter.formatTemp(scenario.loTempC, tempUnit)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MihwarColors.TextSecondary
                    )
                }
            }
        }

        // 3) Sculptural Living AI Orb Overlapping Top-Center of Borderless Brief + 3 Instant Chips
        if (settings.aiBriefEnabled) {
            item {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.TopCenter
                ) {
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
                                text = if (scenario.isAiFromWorker) "موجز مِحور الذكي (مخبّأ)" else "موجز مِحور الذكي",
                                style = MaterialTheme.typography.labelLarge,
                                color = moodPalette.accent
                            )

                            Crossfade(
                                targetState = activeBrief,
                                animationSpec = tween(if (settings.reducedMotion) 80 else 220),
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
                                                else Color(0x18FFFFFF)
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

                    SculpturalAiOrb(
                        size = 54.dp,
                        reducedMotion = settings.reducedMotion
                    )
                }
            }
        }

        // 4) Open Interactive Glowing Compose Canvas Temperature Spline Scrubber
        item {
            HourlySplineScrubber(
                points = scenario.hourlyPoints,
                selectedIndex = safeIndex,
                onSelectIndex = onSelectHourIndex,
                tempUnit = tempUnit,
                windUnit = windUnit
            )
        }

        // 5) Clean 2x2 Bento Grid (Zero Truncation, Zero Duplication -> Opens Tonal Detail Sheet)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "المؤشرات الحية",
                    style = MaterialTheme.typography.titleLarge,
                    color = MihwarColors.TextPrimary,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )

                bentoSpecs.chunked(2).forEach { rowSpecs ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        rowSpecs.forEach { spec ->
                            CompactBentoTile(
                                spec = spec,
                                onClick = { activeSheetMetric = spec.id },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        // 6) Compact Borderless 7-Day Outlook Strip (RTL-Fixed Cold->Warm Gradient Bar + Monoline Icons)
        item {
            SevenDayOutlookStrip(days = scenario.dailyOutlook, tempUnit = tempUnit)
        }

        // 7) Minimalist Solar/Lunar Hairline Row + Visible CC BY 4.0 Open Data Attribution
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
                    text = "بيانات طقس مفتوحة (CC BY 4.0): Open-Meteo • ECMWF • DWD (${scenario.city.preferredIconLabelAr}) • NOAA (GFS) • CAMS Air Quality",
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

    // Sleek Tonal Detail Bottom Sheet (eliminates duplicate expanded card above the 2x2 grid)
    val sheetSpec = bentoSpecs.find { it.id == activeSheetMetric }
    if (sheetSpec != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { activeSheetMetric = null },
            sheetState = sheetState,
            containerColor = Color(0xFF0A141E),
            dragHandle = null
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp, vertical = 22.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Minimal drag pill
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .width(38.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color(0x33FFFFFF))
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = sheetSpec.icon,
                        contentDescription = null,
                        tint = moodPalette.accent,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = sheetSpec.detailTitle,
                        style = MaterialTheme.typography.titleLarge,
                        color = MihwarColors.TextPrimary
                    )
                }

                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = sheetSpec.heroValue,
                        style = MaterialTheme.typography.displayMedium,
                        color = MihwarColors.TextPrimary
                    )
                    Text(
                        text = sheetSpec.shortStatus,
                        style = MaterialTheme.typography.titleSmall,
                        color = moodPalette.accent,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                }

                Text(
                    text = sheetSpec.detailNote,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MihwarColors.TextSecondary
                )

                MihwarHairline()

                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    sheetSpec.details.chunked(2).forEach { pair ->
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
                                    Spacer(Modifier.height(2.dp))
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

                Spacer(Modifier.height(10.dp))
            }
        }
    }
}

@Composable
private fun CompactBentoTile(
    spec: BentoSpec,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val moodPalette = LocalMoodPalette.current
    MihwarTonalSurface(
        modifier = modifier,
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
                color = MihwarColors.TextMuted,
                maxLines = 1
            )
        }
    }
}

/**
 * Borderless 7-Day Outlook Strip with RTL-accurate temperature range bar:
 * - In RTL, LOW temp is on the RIGHT and HIGH temp is on the LEFT.
 * - Therefore cold (#7DD3FC) and start offset align to the RIGHT (LOW side),
 *   and warm (#F5B971) aligns to the LEFT (HIGH side). Never reversed.
 */
@Composable
private fun SevenDayOutlookStrip(
    days: List<DailyForecastItem>,
    tempUnit: TempUnit
) {
    if (days.isEmpty()) return
    val moodPalette = LocalMoodPalette.current
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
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
                        Text(
                            text = day.dayNameAr,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = if (idx == 0) FontWeight.Bold else FontWeight.Medium,
                            color = if (idx == 0) MihwarColors.TextPrimary else MihwarColors.TextSecondary,
                            modifier = Modifier.width(62.dp),
                            maxLines = 1
                        )

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.width(62.dp)
                        ) {
                            Icon(
                                painter = painterResource(id = moodVectorDrawableRes(day.mood)),
                                contentDescription = day.mood.arabicLabel,
                                tint = if (day.isSnow) MihwarColors.AlertIce
                                else if (day.precipProbPct >= 40) moodPalette.accent
                                else MihwarColors.ShahatGold,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = if (day.precipProbPct >= 15) "${day.precipProbPct}%" else "",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (day.isSnow) MihwarColors.AlertIce else moodPalette.accent,
                                maxLines = 1
                            )
                        }

                        // LOW temperature sits on the RIGHT side of the bar in RTL
                        Text(
                            text = UnitFormatter.formatTemp(day.minTempC, tempUnit),
                            style = MaterialTheme.typography.labelLarge,
                            color = MihwarColors.TextMuted,
                            textAlign = TextAlign.End,
                            modifier = Modifier.width(34.dp)
                        )

                        Spacer(Modifier.width(8.dp))

                        val startFrac = ((day.minTempC - weekMin) / weekSpan).coerceIn(0f, 1f)
                        val endFrac = ((day.maxTempC - weekMin) / weekSpan).coerceIn(startFrac + 0.12f, 1f)

                        Canvas(
                            modifier = Modifier
                                .weight(1f)
                                .height(6.dp)
                        ) {
                            val r = CornerRadius(size.height / 2f, size.height / 2f)
                            drawRoundRect(
                                color = Color(0x1EFFFFFF),
                                topLeft = Offset.Zero,
                                size = size,
                                cornerRadius = r
                            )

                            val barLeft: Float
                            val barW: Float
                            val gradientBrush: Brush
                            if (isRtl) {
                                // RTL: Cold (#7DD3FC) starts on the RIGHT (LOW side), Warm (#F5B971) ends on the LEFT (HIGH side)
                                val barRight = size.width * (1f - startFrac)
                                val rawLeft = size.width * (1f - endFrac)
                                barW = (barRight - rawLeft).coerceAtLeast(size.height)
                                barLeft = (barRight - barW).coerceAtLeast(0f)
                                gradientBrush = Brush.horizontalGradient(
                                    colors = listOf(
                                        MihwarColors.ShahatGold,   // LEFT = HIGH (warm)
                                        MihwarColors.SeafoamMint,  // MID
                                        MihwarColors.AlertIce      // RIGHT = LOW (cold)
                                    ),
                                    startX = 0f,
                                    endX = size.width
                                )
                            } else {
                                barLeft = size.width * startFrac
                                barW = (size.width * (endFrac - startFrac)).coerceAtLeast(size.height)
                                gradientBrush = Brush.horizontalGradient(
                                    colors = listOf(
                                        MihwarColors.AlertIce,
                                        MihwarColors.SeafoamMint,
                                        MihwarColors.ShahatGold
                                    ),
                                    startX = 0f,
                                    endX = size.width
                                )
                            }

                            drawRoundRect(
                                brush = gradientBrush,
                                topLeft = Offset(barLeft, 0f),
                                size = Size(barW, size.height),
                                cornerRadius = r
                            )
                        }

                        Spacer(Modifier.width(8.dp))

                        // HIGH temperature sits on the LEFT side of the bar in RTL
                        Text(
                            text = UnitFormatter.formatTemp(day.maxTempC, tempUnit),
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
