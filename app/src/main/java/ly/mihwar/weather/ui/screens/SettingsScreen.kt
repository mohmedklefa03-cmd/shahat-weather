package ly.mihwar.weather.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import ly.mihwar.weather.data.cities.LibyanCities
import ly.mihwar.weather.data.model.MihwarSettings
import ly.mihwar.weather.data.model.TempUnit
import ly.mihwar.weather.data.model.WindUnit
import ly.mihwar.weather.ui.components.MihwarHairline
import ly.mihwar.weather.ui.components.MihwarTonalSurface
import ly.mihwar.weather.ui.theme.LocalMoodPalette
import ly.mihwar.weather.ui.theme.MihwarColors

/**
 * High-contrast, borderless 2027 Settings Screen («الإعدادات»):
 * - Units (°C / °F and km/h / Knots for coastal fishermen)
 * - Saved Libyan Cities (add, remove, reorder, set default)
 * - Smart Local Alerts (WorkManager: Heavy Rain, Snow/Frost <= 2°C, Dust/Ghibli, Wind >= 55 km/h, Daily Brief)
 * - Display & Performance (Reduced Motion for Android 10/11 phones)
 * - AI Brief Source (Toggle + optional free Cloudflare Worker URL)
 * - About & CC BY 4.0 Open Data Attribution
 */
@Composable
fun SettingsScreen(
    settings: MihwarSettings,
    onUpdateSettings: ((MihwarSettings) -> MihwarSettings) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val moodPalette = LocalMoodPalette.current
    val topSafePadding = WindowInsets.statusBars.union(WindowInsets.displayCutout)
        .asPaddingValues()
        .calculateTopPadding()

    var workerUrlDraft by remember(settings.cloudflareWorkerUrl) {
        mutableStateOf(settings.cloudflareWorkerUrl)
    }
    var workerUrlSavedHint by remember { mutableStateOf(false) }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { /* WorkManager checks permission gracefully */ }
    )

    fun ensureNotifPermissionIfNeeded(enabling: Boolean) {
        if (enabling && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    val savedCities = remember(settings.savedCityIds) {
        settings.savedCityIds.map { LibyanCities.byId(it) }.distinctBy { it.id }
    }
    val unsavedCities = remember(savedCities) {
        val savedIds = savedCities.map { it.id }.toSet()
        LibyanCities.all.filter { it.id !in savedIds }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .navigationBarsPadding(),
        contentPadding = PaddingValues(
            start = 18.dp,
            end = 18.dp,
            top = topSafePadding + 16.dp,
            bottom = 44.dp
        ),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // Header with Back button
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                IconButton(
                    onClick = onClose,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color(0x520B141E))
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "رجوع",
                        tint = MihwarColors.TextPrimary
                    )
                }
                Column {
                    Text(
                        text = "الإعدادات",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MihwarColors.TextPrimary
                    )
                    Text(
                        text = "تخصيص مِحور لمدن ليبيا • بدون حساب أو تتبع",
                        style = MaterialTheme.typography.labelMedium,
                        color = MihwarColors.TextMuted
                    )
                }
            }
        }

        // 1) Units Section
        item {
            SettingsSection(title = "الوحدات") {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "درجة الحرارة",
                                style = MaterialTheme.typography.titleMedium,
                                color = MihwarColors.TextPrimary
                            )
                            Text(
                                text = "تُطبّق على كل الشاشات والويدجت",
                                style = MaterialTheme.typography.labelSmall,
                                color = MihwarColors.TextMuted
                            )
                        }
                        SegmentedPillPair(
                            firstLabel = "°C",
                            secondLabel = "°F",
                            firstSelected = settings.tempUnit == TempUnit.CELSIUS,
                            onSelectFirst = { onUpdateSettings { it.copy(tempUnit = TempUnit.CELSIUS) } },
                            onSelectSecond = { onUpdateSettings { it.copy(tempUnit = TempUnit.FAHRENHEIT) } }
                        )
                    }

                    MihwarHairline()

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "سرعة الرياح",
                                style = MaterialTheme.typography.titleMedium,
                                color = MihwarColors.TextPrimary
                            )
                            Text(
                                text = "خيار العقدة البحرية مناسب للصيادين والساحل",
                                style = MaterialTheme.typography.labelSmall,
                                color = MihwarColors.TextMuted
                            )
                        }
                        SegmentedPillPair(
                            firstLabel = "كم/س",
                            secondLabel = "عقدة",
                            firstSelected = settings.windUnit == WindUnit.KMH,
                            onSelectFirst = { onUpdateSettings { it.copy(windUnit = WindUnit.KMH) } },
                            onSelectSecond = { onUpdateSettings { it.copy(windUnit = WindUnit.KNOTS) } }
                        )
                    }
                }
            }
        }

        // 2) Saved Libyan Cities (Add, Remove, Reorder, Default)
        item {
            SettingsSection(title = "المدن الليبية المحفوظة") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "اضغط النجمة لتعيين المدينة الافتراضية للتنبيهات والويدجت، أو رتّب القائمة بأسهم الأعلى والأسفل.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MihwarColors.TextMuted
                    )

                    Spacer(Modifier.height(2.dp))

                    savedCities.forEachIndexed { idx, city ->
                        val isDefault = city.id == settings.defaultCityId
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    if (isDefault) MihwarColors.ExpandedCardSurface
                                    else Color(0x16FFFFFF)
                                )
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                IconButton(
                                    onClick = {
                                        onUpdateSettings { it.copy(defaultCityId = city.id) }
                                    },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isDefault) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                                        contentDescription = "تعيين كافتراضية",
                                        tint = if (isDefault) MihwarColors.ShahatGold else MihwarColors.TextMuted,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Column {
                                    Text(
                                        text = city.nameAr,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MihwarColors.TextPrimary
                                    )
                                    Text(
                                        text = if (isDefault) "${city.regionAr} • افتراضية" else city.regionAr,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isDefault) MihwarColors.ShahatGold else MihwarColors.TextMuted
                                    )
                                }
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    enabled = idx > 0,
                                    onClick = {
                                        onUpdateSettings { cur ->
                                            val list = cur.savedCityIds.toMutableList()
                                            if (idx in 1 until list.size) {
                                                val tmp = list[idx - 1]
                                                list[idx - 1] = list[idx]
                                                list[idx] = tmp
                                            }
                                            cur.copy(savedCityIds = list)
                                        }
                                    },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.KeyboardArrowUp,
                                        contentDescription = "رفع",
                                        tint = if (idx > 0) MihwarColors.TextSecondary else Color(0x33FFFFFF),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }

                                IconButton(
                                    enabled = idx < savedCities.lastIndex,
                                    onClick = {
                                        onUpdateSettings { cur ->
                                            val list = cur.savedCityIds.toMutableList()
                                            if (idx in 0 until list.lastIndex) {
                                                val tmp = list[idx + 1]
                                                list[idx + 1] = list[idx]
                                                list[idx] = tmp
                                            }
                                            cur.copy(savedCityIds = list)
                                        }
                                    },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.KeyboardArrowDown,
                                        contentDescription = "خفض",
                                        tint = if (idx < savedCities.lastIndex) MihwarColors.TextSecondary else Color(0x33FFFFFF),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }

                                if (savedCities.size > 1) {
                                    IconButton(
                                        onClick = {
                                            onUpdateSettings { cur ->
                                                val updated = cur.savedCityIds.filterNot { it == city.id }
                                                val nextDefault = if (cur.defaultCityId == city.id) {
                                                    updated.firstOrNull() ?: "shahat"
                                                } else cur.defaultCityId
                                                cur.copy(savedCityIds = updated, defaultCityId = nextDefault)
                                            }
                                        },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "حذف",
                                            tint = MihwarColors.AlertDanger,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (unsavedCities.isNotEmpty()) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "إضافة مدينة ليبية:",
                            style = MaterialTheme.typography.labelMedium,
                            color = MihwarColors.TextSecondary
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            unsavedCities.forEach { city ->
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(Color(0x1EFFFFFF))
                                        .clickable {
                                            onUpdateSettings { cur ->
                                                cur.copy(savedCityIds = (cur.savedCityIds + city.id).distinct())
                                            }
                                        }
                                        .padding(horizontal = 12.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = null,
                                        tint = moodPalette.accent,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = city.nameAr,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MihwarColors.TextPrimary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3) Smart Local Alerts (WorkManager)
        item {
            SettingsSection(title = "التنبيهات الذكية (WorkManager)") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SettingsSwitchRow(
                        title = "تنبيه الأمطار الغزيرة",
                        subtitle = "عند توقع هطول يتجاوز 10 مم خلال 24 ساعة",
                        checked = settings.alertHeavyRain,
                        onCheckedChange = { on ->
                            ensureNotifPermissionIfNeeded(on)
                            onUpdateSettings { it.copy(alertHeavyRain = on) }
                        }
                    )
                    MihwarHairline()
                    SettingsSwitchRow(
                        title = "تنبيه الثلوج والصقيع",
                        subtitle = "عند انخفاض الحرارة إلى 2°C أو أقل في شحات والبيضاء",
                        checked = settings.alertSnowFrost,
                        onCheckedChange = { on ->
                            ensureNotifPermissionIfNeeded(on)
                            onUpdateSettings { it.copy(alertSnowFrost = on) }
                        }
                    )
                    MihwarHairline()
                    SettingsSwitchRow(
                        title = "الغبار الصحراوي والقبلي (CAMS)",
                        subtitle = "عند ارتفاع الغبار ≥ 220 µg/m³ أو AOD ≥ 0.75",
                        checked = settings.alertDustGhibli,
                        onCheckedChange = { on ->
                            ensureNotifPermissionIfNeeded(on)
                            onUpdateSettings { it.copy(alertDustGhibli = on) }
                        }
                    )
                    MihwarHairline()
                    SettingsSwitchRow(
                        title = "هبّات الرياح القوية",
                        subtitle = "عند توقع هبّات تتجاوز 55 كم/س",
                        checked = settings.alertStrongWind,
                        onCheckedChange = { on ->
                            ensureNotifPermissionIfNeeded(on)
                            onUpdateSettings { it.copy(alertStrongWind = on) }
                        }
                    )
                    MihwarHairline()
                    SettingsSwitchRow(
                        title = "إشعار الموجز اليومي",
                        subtitle = "ملخص هادئ لأبرز حالة جوية في مدينتك الافتراضية",
                        checked = settings.alertDailyBrief,
                        onCheckedChange = { on ->
                            ensureNotifPermissionIfNeeded(on)
                            onUpdateSettings { it.copy(alertDailyBrief = on) }
                        }
                    )
                }
            }
        }

        // 4) Display & Performance
        item {
            SettingsSection(title = "العرض والأداء") {
                SettingsSwitchRow(
                    title = "تقليل الحركة",
                    subtitle = "يُوقف تحريك الخلفية والثلج ودوران الكرة الذكية لتوفير البطارية على Android 10/11",
                    checked = settings.reducedMotion,
                    onCheckedChange = { on ->
                        onUpdateSettings { it.copy(reducedMotion = on) }
                    }
                )
            }
        }

        // 5) AI Brief Source (100% Free Local + Optional Cloudflare Worker URL)
        item {
            SettingsSection(title = "مصدر الموجز الذكي") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SettingsSwitchRow(
                        title = "عرض موجز مِحور الذكي",
                        subtitle = "يعتمد افتراضياً على مولّد عربي محلي مجاني 100% بدون استهلاك API",
                        checked = settings.aiBriefEnabled,
                        onCheckedChange = { on ->
                            onUpdateSettings { it.copy(aiBriefEnabled = on) }
                        }
                    )

                    if (settings.aiBriefEnabled) {
                        MihwarHairline()
                        Text(
                            text = "رابط Cloudflare Worker المخبّأ (اختياري)",
                            style = MaterialTheme.typography.titleSmall,
                            color = MihwarColors.TextPrimary
                        )
                        OutlinedTextField(
                            value = workerUrlDraft,
                            onValueChange = {
                                workerUrlDraft = it
                                workerUrlSavedHint = false
                            },
                            placeholder = {
                                Text(
                                    text = "https://mihwar-brief.your-account.workers.dev",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MihwarColors.TextMuted
                                )
                            },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = MihwarColors.TextPrimary),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = moodPalette.accent,
                                unfocusedBorderColor = Color(0x33FFFFFF),
                                cursorColor = moodPalette.accent
                            ),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (workerUrlSavedHint) "تم حفظ الرابط بنجاح"
                                else "اتركه فارغاً للاستمرار بالمولّد المحلي المجاني",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (workerUrlSavedHint) MihwarColors.SeafoamMint else MihwarColors.TextMuted,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(8.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(moodPalette.accent)
                                    .clickable {
                                        onUpdateSettings {
                                            it.copy(cloudflareWorkerUrl = workerUrlDraft.trim())
                                        }
                                        workerUrlSavedHint = true
                                    }
                                    .padding(horizontal = 16.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = "حفظ",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = moodPalette.onAccent
                                )
                            }
                        }
                    }
                }
            }
        }

        // 6) About & Attribution
        item {
            SettingsSection(title = "حول مِحور والمصادر") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "مِحور — طقس شحات وليبيا",
                            style = MaterialTheme.typography.titleMedium,
                            color = MihwarColors.TextPrimary
                        )
                        Text(
                            text = "v1.0.0",
                            style = MaterialTheme.typography.labelLarge,
                            color = MihwarColors.ShahatGold
                        )
                    }
                    Text(
                        text = "تطبيق مجاني 100% مفتوح البيانات بدون إعلانات أو تتبع موقع في الخلفية.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MihwarColors.TextSecondary
                    )
                    MihwarHairline(modifier = Modifier.padding(vertical = 4.dp))
                    Text(
                        text = "ترخيص البيانات المفتوحة (CC BY 4.0):\n• Open-Meteo Forecast, Air Quality & Marine APIs\n• ECMWF (IFS 0.25°) • DWD (ICON-EU / ICON-Global)\n• NOAA (GFS Seamless) • Copernicus CAMS Air Quality\n• خرائط OpenStreetMap / CARTO • صور RainViewer Public API",
                        style = MaterialTheme.typography.labelSmall,
                        color = MihwarColors.TextMuted
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsSection(
    title: String,
    content: @Composable () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MihwarColors.TextPrimary,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
        MihwarTonalSurface(
            cornerRadius = 26.dp,
            contentPadding = PaddingValues(16.dp)
        ) {
            content()
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val moodPalette = LocalMoodPalette.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MihwarColors.TextPrimary
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MihwarColors.TextMuted
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = moodPalette.onAccent,
                checkedTrackColor = moodPalette.accent,
                uncheckedThumbColor = MihwarColors.TextSecondary,
                uncheckedTrackColor = Color(0x28FFFFFF),
                uncheckedBorderColor = Color.Transparent
            )
        )
    }
}

@Composable
private fun SegmentedPillPair(
    firstLabel: String,
    secondLabel: String,
    firstSelected: Boolean,
    onSelectFirst: () -> Unit,
    onSelectSecond: () -> Unit
) {
    val moodPalette = LocalMoodPalette.current
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(Color(0x22FFFFFF))
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(if (firstSelected) moodPalette.accent else Color.Transparent)
                .clickable(onClick = onSelectFirst)
                .padding(horizontal = 13.dp, vertical = 7.dp)
        ) {
            Text(
                text = firstLabel,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (firstSelected) FontWeight.Bold else FontWeight.Medium,
                color = if (firstSelected) moodPalette.onAccent else MihwarColors.TextSecondary
            )
        }
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(if (!firstSelected) moodPalette.accent else Color.Transparent)
                .clickable(onClick = onSelectSecond)
                .padding(horizontal = 13.dp, vertical = 7.dp)
        ) {
            Text(
                text = secondLabel,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (!firstSelected) FontWeight.Bold else FontWeight.Medium,
                color = if (!firstSelected) moodPalette.onAccent else MihwarColors.TextSecondary
            )
        }
    }
}
