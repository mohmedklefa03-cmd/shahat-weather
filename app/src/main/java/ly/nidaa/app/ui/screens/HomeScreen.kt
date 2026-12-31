package ly.nidaa.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import ly.nidaa.app.R
import ly.nidaa.app.alarm.AdhanPlaybackService
import ly.nidaa.app.data.model.AppSettings
import ly.nidaa.app.data.model.LibyanCity
import ly.nidaa.app.data.model.Prayer
import ly.nidaa.app.data.model.PrayerTrackStatus
import ly.nidaa.app.engine.HijriCalendar
import ly.nidaa.app.engine.PrayerTimeCalculator
import ly.nidaa.app.location.LibyaLocationHelper
import ly.nidaa.app.ui.components.CountdownProgressRing
import ly.nidaa.app.ui.components.GlassCard
import ly.nidaa.app.ui.components.NidaaFormatter
import ly.nidaa.app.ui.theme.NidaaColors
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun HomeScreen(
    city: LibyanCity,
    settings: AppSettings,
    todayLog: Map<Prayer, PrayerTrackStatus>,
    travelSuggestion: LibyaLocationHelper.DetectionResult?,
    onOpenCityPicker: () -> Unit,
    onAcceptTravelCity: (LibyanCity) -> Unit,
    onDismissTravelCity: () -> Unit,
    onToggleFirstFajr: (Boolean) -> Unit,
    onTogglePrayerAlert: (Prayer) -> Unit,
    onCyclePrayerStatus: (Prayer) -> Unit,
    contentPadding: PaddingValues
) {
    val context = LocalContext.current
    var tick by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1000L)
            tick = System.currentTimeMillis()
        }
    }

    val now = remember(tick / 1000L) { PrayerTimeCalculator.nowInLibya() }
    val today = now.toLocalDate()
    val todayTimes = remember(today, city, settings) {
        PrayerTimeCalculator.calculate(today, city, settings)
    }
    val tomorrowTimes = remember(today, city, settings) {
        PrayerTimeCalculator.calculate(today.plusDays(1), city, settings)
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

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            top = contentPadding.calculateTopPadding() + 10.dp,
            bottom = contentPadding.calculateBottomPadding() + 24.dp,
            start = 16.dp,
            end = 16.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Top header bar: Official Logo + App Name «نداء» + City Selector Pill
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(
                        painter = painterResource(id = R.drawable.nidaa_logo),
                        contentDescription = "نداء",
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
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

                // City pill
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f))
                        .clickable { onOpenCityPicker() }
                        .padding(horizontal = 14.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocationOn,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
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
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.VolumeOff,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "الأذان يعمل الآن — يمكنك قلب الهاتف للكتم",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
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

        // Smart Travel Suggestion Banner (when optional GPS detects user moved >25km to another Libyan city)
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

        // Hero Countdown Ring + Dates
        item {
            GlassCard(
                cornerRadius = 30.dp,
                highlighted = true,
                contentPadding = PaddingValues(vertical = 20.dp, horizontal = 16.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = hijri.formatted(),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = today.format(gregFmt),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(16.dp))

                    CountdownProgressRing(
                        progress = next.progressFraction,
                        size = 178.dp,
                        strokeWidth = 10.dp
                    ) {
                        Text(
                            text = "الصلاة القادمة",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = next.label,
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = NidaaFormatter.formatTime(next.targetTime, settings),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = NidaaFormatter.formatCountdown(
                                next.remainingMillis,
                                settings.useArabicDigits
                            ),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontSize = 16.sp,
                                letterSpacing = 1.sp
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "الشروق",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = NidaaFormatter.formatTime(todayTimes.sunrise, settings),
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "الثلث الأخير",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = NidaaFormatter.formatTime(todayTimes.lastThirdOfNight, settings),
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "التوقيت",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "UTC+2",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                    }
                }
            }
        }

        // Independent First & Second Fajr Adhan Dual Card
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                GlassCard(
                    modifier = Modifier.weight(1f),
                    cornerRadius = 22.dp,
                    highlighted = settings.firstFajrEnabled,
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "الأذان الأول",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Switch(
                                checked = settings.firstFajrEnabled,
                                onCheckedChange = onToggleFirstFajr,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                                    checkedTrackColor = MaterialTheme.colorScheme.primary
                                )
                            )
                        }
                        Text(
                            text = NidaaFormatter.formatTime(todayTimes.fajrFirstAdhan, settings),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "قبل الفجر بـ ${settings.firstFajrOffsetMinutes} دقيقة",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                GlassCard(
                    modifier = Modifier.weight(1f),
                    cornerRadius = 22.dp,
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "الأذان الثاني",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Icon(
                                imageVector = Icons.Rounded.WbTwilight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = NidaaFormatter.formatTime(todayTimes.fajr, settings),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "دخول وقت صلاة الفجر",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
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
                        text = "موعد الأذان الأول القادم للفجر: ${
                            NidaaFormatter.formatTime(smartBrief.tonightFirstAdhanTime, settings)
                        }",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    smartBrief.windowWarning?.let { warning ->
                        Text(
                            text = "تنبيه: $warning",
                            style = MaterialTheme.typography.labelLarge,
                            color = NidaaColors.AlertAmber
                        )
                    }
                }
            }
        }

        // Today's 5 Prayers List
        item {
            Text(
                text = "صلوات اليوم الخمس",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
            )
        }

        Prayer.fivePrayers.forEach { prayer ->
            item(key = prayer.name) {
                val pTime = todayTimes.timeOf(prayer)
                val isNext = next.prayer == prayer && !next.isTomorrow
                val cfg = settings.configFor(prayer)
                val status = todayLog[prayer] ?: PrayerTrackStatus.NONE

                val icon = when (prayer) {
                    Prayer.FAJR -> Icons.Rounded.WbTwilight
                    Prayer.DHUHR, Prayer.ASR -> Icons.Rounded.WbSunny
                    else -> Icons.Rounded.NightsStay
                }

                GlassCard(
                    highlighted = isNext,
                    cornerRadius = 20.dp,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                    onClick = { onCyclePrayerStatus(prayer) }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isNext) MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                                        else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = if (isNext) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = prayer.arabicName,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (isNext) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.onSurface
                                    )
                                    if (isNext) {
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
                                if (status != PrayerTrackStatus.NONE) {
                                    val statusColor = when (status) {
                                        PrayerTrackStatus.ON_TIME -> NidaaColors.AlertGreen
                                        PrayerTrackStatus.LATE -> NidaaColors.AlertAmber
                                        PrayerTrackStatus.MISSED -> NidaaColors.AlertRed
                                        else -> Color.Transparent
                                    }
                                    Text(
                                        text = status.arabicName,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = statusColor
                                    )
                                } else {
                                    Text(
                                        text = "اضغط لتسجيل الأداء",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                                    )
                                }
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
                            Spacer(Modifier.width(6.dp))
                            IconButton(onClick = { onTogglePrayerAlert(prayer) }) {
                                Icon(
                                    imageVector = if (cfg.enabled) Icons.Rounded.NotificationsActive
                                    else Icons.Rounded.NotificationsOff,
                                    contentDescription = "تنبيه ${prayer.arabicName}",
                                    tint = if (cfg.enabled) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
