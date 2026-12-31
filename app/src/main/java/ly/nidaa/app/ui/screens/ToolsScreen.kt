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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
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
import androidx.compose.ui.unit.dp
import ly.nidaa.app.data.model.AppSettings
import ly.nidaa.app.data.model.LibyanCity
import ly.nidaa.app.data.model.Prayer
import ly.nidaa.app.data.model.PrayerTrackStatus
import ly.nidaa.app.data.model.SunnahReminderType
import ly.nidaa.app.engine.HijriCalendar
import ly.nidaa.app.engine.PrayerTimeCalculator
import ly.nidaa.app.ui.components.GlassCard
import ly.nidaa.app.ui.components.PillBadge
import ly.nidaa.app.ui.theme.NidaaColors
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Daily Islamic tools (strictly NO electronic Sebha / Tasbeeh):
 * - بوصلة القبلة
 * - الأذكار (حصن المسلم)
 * - التقويم والمناسبات
 * - التذكيرات السننية
 * - متابع الصلوات وقضاء الفوائت
 */
@Composable
fun ToolsScreen(
    city: LibyanCity,
    settings: AppSettings,
    favoriteDhikrIds: Set<String>,
    todayLog: Map<Prayer, PrayerTrackStatus>,
    qadaCounts: Map<Prayer, Int>,
    onToggleFavoriteDhikr: (String) -> Unit,
    onSetHijriOffset: (Int) -> Unit,
    onToggleSunnah: (SunnahReminderType, Boolean) -> Unit,
    onSetPrayerStatus: (Prayer, PrayerTrackStatus) -> Unit,
    onAdjustQada: (Prayer, Int) -> Unit,
    contentPadding: PaddingValues
) {
    var tab by remember { mutableIntStateOf(0) }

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
            text = "الأدوات الإسلامية",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "تعمل بالكامل بدون إنترنت",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(12.dp))

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item { PillBadge("القبلة", active = tab == 0) { tab = 0 } }
            item { PillBadge("الأذكار", active = tab == 1) { tab = 1 } }
            item { PillBadge("التقويم والمناسبات", active = tab == 2) { tab = 2 } }
            item { PillBadge("السنن والمتابعة", active = tab == 3) { tab = 3 } }
        }
        Spacer(Modifier.height(12.dp))

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = contentPadding.calculateBottomPadding() + 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                when (tab) {
                    0 -> QiblaView(city)
                    1 -> AdhkarView(favoriteDhikrIds, onToggleFavoriteDhikr)
                    2 -> CalendarOccasionsSection(settings, onSetHijriOffset)
                    else -> SunnahAndTrackerSection(
                        settings = settings,
                        todayLog = todayLog,
                        qadaCounts = qadaCounts,
                        onToggleSunnah = onToggleSunnah,
                        onSetPrayerStatus = onSetPrayerStatus,
                        onAdjustQada = onAdjustQada
                    )
                }
            }
        }
    }
}

@Composable
private fun CalendarOccasionsSection(
    settings: AppSettings,
    onSetHijriOffset: (Int) -> Unit
) {
    val today = remember { PrayerTimeCalculator.todayInLibya() }
    val hijri = remember(today, settings.hijriOffsetDays) {
        HijriCalendar.fromGregorian(today, settings.hijriOffsetDays)
    }
    val occasions = remember(today, settings.hijriOffsetDays) {
        HijriCalendar.upcomingOccasions(today, settings.hijriOffsetDays)
    }
    val moonPhase = remember(today) { HijriCalendar.moonPhaseFraction(today) }
    val gregFmt = remember { DateTimeFormatter.ofPattern("EEEE d MMMM yyyy", Locale("ar", "LY")) }
    val shortGreg = remember { DateTimeFormatter.ofPattern("d MMM yyyy", Locale("ar", "LY")) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        GlassCard(highlighted = true) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = hijri.formatted(),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = today.format(gregFmt),
                    style = MaterialTheme.typography.bodyLarge
                )
                Text(
                    text = "طور القمر اليوم: ${HijriCalendar.moonPhaseArabicName(moonPhase)}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "تعديل التاريخ الهجري لمطابقة رؤية الهلال في ليبيا:",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(-2, -1, 0, 1, 2).forEach { off ->
                        val label = if (off > 0) "+$off" else "$off"
                        PillBadge(
                            text = label,
                            active = settings.hijriOffsetDays == off,
                            onClick = { onSetHijriOffset(off) }
                        )
                    }
                }
            }
        }

        Text(
            text = "المناسبات الإسلامية القادمة",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        occasions.forEach { occ ->
            GlassCard(cornerRadius = 18.dp, contentPadding = PaddingValues(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = occ.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "${occ.gregorianDate.format(shortGreg)} • ${occ.hijriDay} ${
                                ly.nidaa.app.data.model.HijriDate.HIJRI_MONTHS.getOrElse(occ.hijriMonth - 1) { "" }
                            }",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = occ.description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f)
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (occ.daysRemaining == 0L) "اليوم" else "بعد ${occ.daysRemaining} ي",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(MaterialTheme.colorScheme.primary)
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SunnahAndTrackerSection(
    settings: AppSettings,
    todayLog: Map<Prayer, PrayerTrackStatus>,
    qadaCounts: Map<Prayer, Int>,
    onToggleSunnah: (SunnahReminderType, Boolean) -> Unit,
    onSetPrayerStatus: (Prayer, PrayerTrackStatus) -> Unit,
    onAdjustQada: (Prayer, Int) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = "التذكيرات السننية",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary
        )

        SunnahReminderType.entries.forEach { type ->
            val enabled = type in settings.enabledSunnahReminders
            GlassCard(cornerRadius = 18.dp, contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = type.arabicName, style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = type.description,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = enabled,
                        onCheckedChange = { onToggleSunnah(type, it) }
                    )
                }
            }
        }

        Spacer(Modifier.height(4.dp))
        Text(
            text = "متابع صلوات اليوم (اختياري)",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary
        )
        GlassCard(cornerRadius = 20.dp, contentPadding = PaddingValues(14.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Prayer.fivePrayers.forEach { prayer ->
                    val current = todayLog[prayer] ?: PrayerTrackStatus.NONE
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(prayer.arabicName, style = MaterialTheme.typography.titleMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(
                                PrayerTrackStatus.ON_TIME to "في وقتها",
                                PrayerTrackStatus.LATE to "أُديت",
                                PrayerTrackStatus.MISSED to "فاتت"
                            ).forEach { (st, lbl) ->
                                PillBadge(
                                    text = lbl,
                                    active = current == st,
                                    onClick = {
                                        onSetPrayerStatus(
                                            prayer,
                                            if (current == st) PrayerTrackStatus.NONE else st
                                        )
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(4.dp))
        Text(
            text = "قضاء الفوائت",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary
        )
        GlassCard(cornerRadius = 20.dp, contentPadding = PaddingValues(14.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                val totalQada = qadaCounts.values.sum()
                Text(
                    text = "إجمالي الفوائت المسجلة: $totalQada صلاة",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (totalQada == 0) NidaaColors.AlertGreen else MaterialTheme.colorScheme.onSurfaceVariant
                )
                Prayer.fivePrayers.forEach { prayer ->
                    val cnt = qadaCounts[prayer] ?: 0
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(prayer.arabicName, style = MaterialTheme.typography.titleMedium)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { onAdjustQada(prayer, -1) }) {
                                Icon(Icons.Rounded.Remove, contentDescription = "إنقاص")
                            }
                            Text(
                                text = "$cnt",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            IconButton(onClick = { onAdjustQada(prayer, 1) }) {
                                Icon(Icons.Rounded.Add, contentDescription = "زيادة")
                            }
                        }
                    }
                }
            }
        }
    }
}
