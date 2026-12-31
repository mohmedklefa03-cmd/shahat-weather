package ly.nidaa.app.ui.screens

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import ly.nidaa.app.alarm.AdhanPlaybackService
import ly.nidaa.app.data.cities.LibyaCities
import ly.nidaa.app.data.model.AppSettings
import ly.nidaa.app.data.model.LibyanCity
import ly.nidaa.app.data.model.Prayer
import ly.nidaa.app.data.model.PrayerTrackStatus
import ly.nidaa.app.engine.HijriCalendar
import ly.nidaa.app.engine.PrayerTimeCalculator
import ly.nidaa.app.location.LibyaLocationHelper
import ly.nidaa.app.ui.components.GlassCard
import ly.nidaa.app.ui.components.LuminousTimelineBar
import ly.nidaa.app.ui.components.NidaaFormatter
import ly.nidaa.app.ui.components.NidaaGeometricLogo
import ly.nidaa.app.ui.components.PillBadge
import ly.nidaa.app.ui.theme.NidaaColors
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun HomeScreen(
    city: LibyanCity,
    settings: AppSettings,
    todayLog: Map<Prayer, PrayerTrackStatus>,
    isAutoSilentActive: Boolean,
    autoSilentUntilMs: Long,
    travelSuggestion: LibyaLocationHelper.DetectionResult?,
    onOpenCityPicker: () -> Unit,
    onQuickSelectCity: (LibyanCity) -> Unit,
    onOpenSchedules: () -> Unit,
    onAcceptTravelCity: (LibyanCity) -> Unit,
    onDismissTravelCity: () -> Unit,
    onToggleFirstFajr: (Boolean) -> Unit,
    onTogglePrayerAlert: (Prayer) -> Unit,
    onCyclePrayerStatus: (Prayer) -> Unit,
    contentPadding: PaddingValues
) {
    val context = LocalContext.current
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val fajrFirstColor = if (isDark) NidaaColors.FajrFirstTurquoise else NidaaColors.FajrFirstTurquoiseLight

    var tick by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1000L)
            tick = System.currentTimeMillis()
        }
    }

    val now = remember(tick / 1000L) { PrayerTimeCalculator.nowInLibya() }
    val today = now.toLocalDate()
    val isFriday = today.dayOfWeek == DayOfWeek.FRIDAY
    val todayTimes = remember(today, city, settings) {
        PrayerTimeCalculator.calculate(today, city, settings)
    }
    val tomorrowTimes = remember(today, city, settings) {
        PrayerTimeCalculator.calculate(today.plusDays(1), city, settings)
    }
    val activeIqama = remember(now, todayTimes, settings) {
        PrayerTimeCalculator.activeIqama(now, todayTimes, settings)
    }
    val next = remember(now, todayTimes, tomorrowTimes) {
        PrayerTimeCalculator.nextPrayer(now, todayTimes, tomorrowTimes)
    }
    val smartBrief = remember(now.minute, city, settings) {
        PrayerTimeCalculator.smartBrief(now, city, settings)
    }
    val skyPhase = remember(now.minute, todayTimes) {
        PrayerTimeCalculator.skyPhase(now, todayTimes)
    }
    val hijri = remember(today, settings.hijriOffsetDays) {
        HijriCalendar.fromGregorian(today, settings.hijriOffsetDays)
    }
    val moonPhase = remember(today) { HijriCalendar.moonPhaseFraction(today) }
    val moonName = remember(moonPhase) { HijriCalendar.moonPhaseArabicName(moonPhase) }
    val gregFmt = remember {
        DateTimeFormatter.ofPattern("EEEE d MMMM", Locale("ar", "LY"))
    }
    val isAdhanPlaying = remember(tick) { AdhanPlaybackService.isPlaying }
    val favoriteCities = remember(settings.favoriteCityIds) {
        LibyaCities.all.filter { it.id in settings.favoriteCityIds }
    }

    fun shareTodayTimes() {
        val text = PrayerTimeCalculator.buildShareText(city, todayTimes, hijri, settings)
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        runCatching {
            context.startActivity(Intent.createChooser(sendIntent, "مشاركة مواقيت الصلاة"))
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            top = contentPadding.calculateTopPadding() + 10.dp,
            bottom = contentPadding.calculateBottomPadding() + 104.dp,
            start = 16.dp,
            end = 16.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Top header: Geometric Vector Mark + «نداء» + Share + City Picker Pill
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    NidaaGeometricLogo(size = 42.dp, cornerRadius = 12.dp)
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "نداء",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = skyPhase.arabicLabel + " • " + moonName,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = ::shareTodayTimes) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = "مشاركة مواقيت اليوم",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.90f))
                            .clickable { onOpenCityPicker() }
                            .padding(horizontal = 13.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocationOn,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = city.nameAr,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        // 1-Tap Favorite Cities Switcher (when user has starred favorite cities)
        if (favoriteCities.isNotEmpty()) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(favoriteCities, key = { "quick_${it.id}" }) { fav ->
                        PillBadge(
                            text = fav.nameAr,
                            active = fav.id == city.id,
                            onClick = { onQuickSelectCity(fav) }
                        )
                    }
                }
            }
        }

        // Calm Auto-Silent (DND) Active Badge
        item {
            AnimatedVisibility(
                visible = isAutoSilentActive,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                val untilTime = remember(autoSilentUntilMs) {
                    LocalDateTime.ofInstant(
                        Instant.ofEpochMilli(autoSilentUntilMs),
                        PrayerTimeCalculator.LIBYA_ZONE
                    )
                }
                GlassCard(
                    cornerRadius = 16.dp,
                    accentBorderColor = fajrFirstColor.copy(alpha = 0.55f),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.DoNotDisturbOn,
                            contentDescription = null,
                            tint = fajrFirstColor,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "الوضع الصامت التلقائي مفعّل وقت الصلاة حتى ${NidaaFormatter.formatTime(untilTime, settings)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = fajrFirstColor
                        )
                    }
                }
            }
        }

        // One-tap Mute Banner if Adhan is currently playing
        item {
            AnimatedVisibility(
                visible = isAdhanPlaying,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                GlassCard(highlighted = true) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.VolumeOff,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "الأذان يعمل الآن — اقلب الهاتف أو اضغط إيقاف",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Button(
                            onClick = { AdhanPlaybackService.stop(context) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                        ) {
                            Text("إيقاف")
                        }
                    }
                }
            }
        }

        // Smart Travel Suggestion Banner (optional GPS)
        item {
            AnimatedVisibility(
                visible = travelSuggestion != null && travelSuggestion.isTravelSuggestion,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                travelSuggestion?.let { res ->
                    GlassCard(highlighted = true) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.MyLocation,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "رصدنا انتقالك بالقرب من ${res.city.nameAr}",
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { onAcceptTravelCity(res.city) },
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                                ) {
                                    Text("التبديل إلى ${res.city.nameAr}")
                                }
                                TextButton(onClick = onDismissTravelCity) {
                                    Text("تجاهل")
                                }
                            }
                        }
                    }
                }
            }
        }

        // HERO FOCUS CARD: Active Iqamah Countdown OR Next Prayer Countdown + Thin Luminous Timeline Bar
        item {
            val isIqamaMode = activeIqama != null
            GlassCard(
                cornerRadius = 28.dp,
                highlighted = true,
                accentBorderColor = if (isIqamaMode) fajrFirstColor.copy(alpha = 0.7f) else null,
                contentPadding = PaddingValues(vertical = 20.dp, horizontal = 18.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Hijri & Gregorian dates
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = hijri.formatted(),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = today.format(gregFmt),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Spacer(Modifier.height(14.dp))

                    if (activeIqama != null) {
                        Text(
                            text = "حان وقت الأذان • العدّاد التنازلي للإقامة",
                            style = MaterialTheme.typography.labelLarge,
                            color = fajrFirstColor
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "إقامة ${activeIqama.label}",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = NidaaFormatter.formatShortCountdown(
                                activeIqama.remainingMillis,
                                settings.useArabicDigits
                            ),
                            style = MaterialTheme.typography.displayMedium.copy(letterSpacing = 2.sp),
                            color = fajrFirstColor
                        )
                        Text(
                            text = "موعد الإقامة: ${NidaaFormatter.formatTime(activeIqama.iqamaTime, settings)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(14.dp))
                        LuminousTimelineBar(
                            progress = activeIqama.progressFraction,
                            accentColor = fajrFirstColor
                        )
                    } else {
                        Text(
                            text = if (next.isTomorrow) "الصلاة القادمة (غداً)" else "الصلاة القادمة",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(2.dp))
                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = next.label,
                                style = MaterialTheme.typography.headlineMedium.copy(fontSize = 28.sp),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = NidaaFormatter.formatTime(next.targetTime, settings),
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = NidaaFormatter.formatCountdown(
                                next.remainingMillis,
                                settings.useArabicDigits
                            ),
                            style = MaterialTheme.typography.displayMedium.copy(letterSpacing = 1.5.sp),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(14.dp))
                        LuminousTimelineBar(
                            progress = next.progressFraction,
                            accentColor = MaterialTheme.colorScheme.primary
                        )
                    }

                    Spacer(Modifier.height(16.dp))

                    // Offline Virtue Times: Sunrise, Islamic Midnight, Last Third of Night
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.background.copy(alpha = 0.45f))
                            .padding(vertical = 10.dp, horizontal = 8.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        VirtueTimeCell("الشروق", NidaaFormatter.formatTime(todayTimes.sunrise, settings))
                        VirtueTimeCell("منتصف الليل", NidaaFormatter.formatTime(todayTimes.islamicMidnight, settings))
                        VirtueTimeCell("ثلث الليل الأخير", NidaaFormatter.formatTime(todayTimes.lastThirdOfNight, settings))
                    }
                }
            }
        }

        // Independent First Adhan (Turquoise + «أذان 1» badge) & Second Fajr Adhan
        item {
            GlassCard(
                cornerRadius = 22.dp,
                accentBorderColor = if (settings.firstFajrEnabled) fajrFirstColor.copy(alpha = 0.65f) else null,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "أذان 1",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = NidaaColors.EmeraldDeep,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(fajrFirstColor)
                                    .padding(horizontal = 9.dp, vertical = 2.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "الأذان الأول للفجر",
                                style = MaterialTheme.typography.titleMedium,
                                color = fajrFirstColor
                            )
                        }
                        Text(
                            text = "قبل الفجر المعدّل بـ ${settings.firstFajrOffsetMinutes} دقيقة",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = NidaaFormatter.formatTime(todayTimes.fajrFirstAdhan, settings),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = fajrFirstColor
                        )
                        Spacer(Modifier.width(10.dp))
                        Switch(
                            checked = settings.firstFajrEnabled,
                            onCheckedChange = onToggleFirstFajr,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = NidaaColors.EmeraldDeep,
                                checkedTrackColor = fajrFirstColor
                            )
                        )
                    }
                }
            }
        }

        // Today's 5 Prayers Header + Quick Monthly/Ramadan Schedules Button
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isFriday) "مواقيت يوم الجمعة" else "الصلوات الخمس اليوم",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                TextButton(
                    onClick = onOpenSchedules,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CalendarMonth,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("الشهري ورمضان")
                }
            }
        }

        // Today's 5 Prayers List — ONLY next prayer row highlighted with subtle gold border & tint
        Prayer.fivePrayers.forEach { prayer ->
            item(key = prayer.name) {
                val pTime = todayTimes.timeOf(prayer)
                val iqamaTime = todayTimes.iqamaTimeOf(prayer, settings)
                val isNext = next.prayer == prayer && !next.isTomorrow
                val isActiveIqamaRow = activeIqama?.prayer == prayer
                val cfg = settings.configFor(prayer)
                val status = todayLog[prayer] ?: PrayerTrackStatus.NONE
                val displayName = prayer.displayNameFor(today)

                val icon = when (prayer) {
                    Prayer.FAJR -> Icons.Rounded.WbTwilight
                    Prayer.DHUHR, Prayer.ASR -> Icons.Rounded.WbSunny
                    else -> Icons.Rounded.NightsStay
                }

                GlassCard(
                    highlighted = isNext,
                    accentBorderColor = if (isActiveIqamaRow) fajrFirstColor.copy(alpha = 0.7f) else null,
                    cornerRadius = 20.dp,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                    onClick = { onCyclePrayerStatus(prayer) }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when {
                                            isActiveIqamaRow -> fajrFirstColor.copy(alpha = 0.2f)
                                            isNext -> MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                                            else -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
                                        }
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = when {
                                        isActiveIqamaRow -> fajrFirstColor
                                        isNext -> MaterialTheme.colorScheme.primary
                                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = displayName,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = when {
                                            isActiveIqamaRow -> fajrFirstColor
                                            isNext -> MaterialTheme.colorScheme.primary
                                            else -> MaterialTheme.colorScheme.onSurface
                                        }
                                    )
                                    if (isActiveIqamaRow) {
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = "الإقامة الآن",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = NidaaColors.EmeraldDeep,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(50))
                                                .background(fajrFirstColor)
                                                .padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    } else if (isNext) {
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = "القادمة",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(50))
                                                .background(MaterialTheme.colorScheme.primary)
                                                .padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                }

                                val iqamaSubtitle = when {
                                    prayer == Prayer.DHUHR && isFriday && settings.skipFridayIqama ->
                                        "الأذان والخطبة"
                                    iqamaTime != null ->
                                        "الإقامة ${NidaaFormatter.formatTime(iqamaTime, settings)}"
                                    else -> ""
                                }

                                val statusText = if (status != PrayerTrackStatus.NONE) " • ${status.arabicName}" else ""
                                Text(
                                    text = iqamaSubtitle + statusText,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = when (status) {
                                        PrayerTrackStatus.ON_TIME -> NidaaColors.AlertGreen
                                        PrayerTrackStatus.LATE -> NidaaColors.AlertAmber
                                        PrayerTrackStatus.MISSED -> NidaaColors.AlertRed
                                        PrayerTrackStatus.NONE -> MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = NidaaFormatter.formatTime(pTime, settings),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (isNext) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.End
                            )
                            Spacer(Modifier.width(4.dp))
                            IconButton(onClick = { onTogglePrayerAlert(prayer) }) {
                                Icon(
                                    imageVector = if (cfg.enabled) Icons.Rounded.NotificationsActive
                                    else Icons.Rounded.NotificationsOff,
                                    contentDescription = "تنبيه $displayName",
                                    tint = if (cfg.enabled) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                                )
                            }
                        }
                    }
                }
            }
        }

        // «موجز اليوم الذكي» (Smart Offline Brief)
        item {
            GlassCard(
                cornerRadius = 22.dp,
                contentPadding = PaddingValues(14.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "موجز اليوم الذكي",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Text(
                        text = smartBrief.diffLine,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "الأذان الأول القادم للفجر: ${
                            NidaaFormatter.formatTime(smartBrief.tonightFirstAdhanTime, settings)
                        }",
                        style = MaterialTheme.typography.bodyMedium,
                        color = fajrFirstColor
                    )
                    smartBrief.windowWarning?.let { warning ->
                        Text(
                            text = "تنبيه هادئ: $warning",
                            style = MaterialTheme.typography.labelLarge,
                            color = NidaaColors.AlertAmber
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VirtueTimeCell(label: String, time: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = time,
            style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.SemiBold
        )
    }
}
