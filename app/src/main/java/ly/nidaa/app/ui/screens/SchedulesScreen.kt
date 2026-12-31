package ly.nidaa.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import ly.nidaa.app.data.model.AppSettings
import ly.nidaa.app.data.model.DayPrayerTimes
import ly.nidaa.app.data.model.LibyanCity
import ly.nidaa.app.data.model.Prayer
import ly.nidaa.app.engine.HijriCalendar
import ly.nidaa.app.engine.PrayerTimeCalculator
import ly.nidaa.app.ui.components.GlassCard
import ly.nidaa.app.ui.components.NidaaFormatter
import ly.nidaa.app.ui.components.PillBadge
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Schedules screen:
 * - Tab 0: مواقيت اليوم (with First & Second Fajr Adhan)
 * - Tab 1: الجدول الشهري الكامل (strictly 5 prayers — NO Imsak)
 * - Tab 2: إمساكية رمضان (strictly 5 prayers — NO Imsak)
 */
@Composable
fun SchedulesScreen(
    city: LibyanCity,
    settings: AppSettings,
    contentPadding: PaddingValues
) {
    var tab by remember { mutableIntStateOf(0) }
    val today = remember { PrayerTimeCalculator.todayInLibya() }
    val todayTimes = remember(today, city, settings) {
        PrayerTimeCalculator.calculate(today, city, settings)
    }
    val monthTimes = remember(today.year, today.monthValue, city, settings) {
        PrayerTimeCalculator.calculateMonth(today.year, today.monthValue, city, settings)
    }
    val (ramadanYear, ramadanDates) = remember(today, settings.hijriOffsetDays) {
        HijriCalendar.currentOrNextRamadanDates(today, settings.hijriOffsetDays)
    }
    val ramadanTimes = remember(ramadanDates, city, settings) {
        ramadanDates.map { PrayerTimeCalculator.calculate(it, city, settings) }
    }
    val monthTitleFmt = remember { DateTimeFormatter.ofPattern("MMMM yyyy", Locale("ar", "LY")) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(
                top = contentPadding.calculateTopPadding() + 12.dp,
                start = 16.dp,
                end = 16.dp
            )
    ) {
        Text(
            text = "الجداول والمواقيت",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "${city.nameAr} • توقيت ليبيا (UTC+2) • الفجر 19.5° / العشاء 17.5°",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PillBadge("اليوم", active = tab == 0, modifier = Modifier.weight(1f)) { tab = 0 }
            PillBadge("الشهري", active = tab == 1, modifier = Modifier.weight(1f)) { tab = 1 }
            PillBadge("رمضان", active = tab == 2, modifier = Modifier.weight(1f)) { tab = 2 }
        }
        Spacer(Modifier.height(12.dp))

        when (tab) {
            0 -> TodayScheduleList(today, todayTimes, settings, contentPadding)
            1 -> PrayerTableList(
                headerTitle = "جدول شهر ${today.format(monthTitleFmt)}",
                subtitle = "تُعرض الصلوات الخمس فقط",
                rows = monthTimes,
                today = today,
                settings = settings,
                isRamadan = false,
                contentPadding = contentPadding
            )
            else -> PrayerTableList(
                headerTitle = "إمساكية رمضان $ramadanYear هـ",
                subtitle = "الصلوات الخمس فقط بدون وقت الإمساك",
                rows = ramadanTimes,
                today = today,
                settings = settings,
                isRamadan = true,
                contentPadding = contentPadding
            )
        }
    }
}

@Composable
private fun TodayScheduleList(
    today: LocalDate,
    times: DayPrayerTimes,
    settings: AppSettings,
    contentPadding: PaddingValues
) {
    val hijri = remember(today, settings.hijriOffsetDays) {
        HijriCalendar.fromGregorian(today, settings.hijriOffsetDays)
    }
    LazyColumn(
        contentPadding = PaddingValues(bottom = contentPadding.calculateBottomPadding() + 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            GlassCard(highlighted = true) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("التاريخ الهجري", style = MaterialTheme.typography.labelLarge)
                    Text(
                        text = hijri.formatted(),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
        item {
            TodayTimeRow("الأذان الأول للفجر", NidaaFormatter.formatTime(times.fajrFirstAdhan, settings), true)
        }
        item {
            TodayTimeRow("الفجر (الأذان الثاني)", NidaaFormatter.formatTime(times.fajr, settings), false)
        }
        item {
            TodayTimeRow("الشروق", NidaaFormatter.formatTime(times.sunrise, settings), false)
        }
        item {
            TodayTimeRow("الظهر", NidaaFormatter.formatTime(times.dhuhr, settings), false)
        }
        item {
            TodayTimeRow("العصر", NidaaFormatter.formatTime(times.asr, settings), false)
        }
        item {
            TodayTimeRow("المغرب", NidaaFormatter.formatTime(times.maghrib, settings), false)
        }
        item {
            TodayTimeRow("العشاء", NidaaFormatter.formatTime(times.isha, settings), false)
        }
        item {
            TodayTimeRow("الثلث الأخير من الليل", NidaaFormatter.formatTime(times.lastThirdOfNight, settings), false)
        }
    }
}

@Composable
private fun TodayTimeRow(label: String, value: String, highlight: Boolean) {
    GlassCard(
        highlighted = highlight,
        cornerRadius = 18.dp,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium,
                color = if (highlight) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun PrayerTableList(
    headerTitle: String,
    subtitle: String,
    rows: List<DayPrayerTimes>,
    today: LocalDate,
    settings: AppSettings,
    isRamadan: Boolean,
    contentPadding: PaddingValues
) {
    Column(modifier = Modifier.fillMaxSize()) {
        GlassCard(cornerRadius = 18.dp, contentPadding = PaddingValues(12.dp)) {
            Column {
                Text(
                    text = headerTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(Modifier.height(8.dp))

        // Table Header: strictly Day + 5 prayers ONLY (NO Imsak!)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f))
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TableCell(if (isRamadan) "رمضان" else "اليوم", 1.1f, true)
            TableCell(Prayer.FAJR.arabicName, 1f, true)
            TableCell(Prayer.DHUHR.arabicName, 1f, true)
            TableCell(Prayer.ASR.arabicName, 1f, true)
            TableCell(Prayer.MAGHRIB.arabicName, 1f, true)
            TableCell(Prayer.ISHA.arabicName, 1f, true)
        }
        Spacer(Modifier.height(6.dp))

        LazyColumn(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(bottom = contentPadding.calculateBottomPadding() + 24.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            items(rows.withIndex().toList(), key = { it.value.date.toString() }) { (idx, dayTimes) ->
                val isToday = dayTimes.date == today
                val isFriday = dayTimes.date.dayOfWeek == DayOfWeek.FRIDAY
                val bg = when {
                    isToday -> MaterialTheme.colorScheme.primary.copy(alpha = 0.24f)
                    isFriday -> MaterialTheme.colorScheme.secondary.copy(alpha = 0.12f)
                    else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                }
                val dayLabel = if (isRamadan) {
                    "${idx + 1}"
                } else {
                    "${dayTimes.date.dayOfMonth}"
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(bg)
                        .padding(horizontal = 8.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TableCell(dayLabel, 1.1f, isToday || isFriday)
                    TableCell(shortFmt(dayTimes.fajr, settings), 1f, isToday)
                    TableCell(shortFmt(dayTimes.dhuhr, settings), 1f, isToday)
                    TableCell(shortFmt(dayTimes.asr, settings), 1f, isToday)
                    TableCell(shortFmt(dayTimes.maghrib, settings), 1f, isToday)
                    TableCell(shortFmt(dayTimes.isha, settings), 1f, isToday)
                }
            }
        }
    }
}

private fun shortFmt(dt: java.time.LocalDateTime, settings: AppSettings): String {
    val raw = String.format(Locale.ENGLISH, "%02d:%02d", dt.hour, dt.minute)
    return if (settings.useArabicDigits) NidaaFormatter.toArabicDigits(raw) else raw
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.TableCell(
    text: String,
    weight: Float,
    bold: Boolean
) {
    Text(
        text = text,
        modifier = Modifier.weight(weight),
        textAlign = TextAlign.Center,
        style = MaterialTheme.typography.bodyMedium,
        fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
        maxLines = 1
    )
}
