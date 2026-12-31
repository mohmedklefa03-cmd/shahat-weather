package ly.nidaa.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import ly.nidaa.app.data.model.AppSettings
import ly.nidaa.app.data.model.HijriDate
import ly.nidaa.app.data.model.Prayer
import ly.nidaa.app.data.model.PrayerTrackStatus
import ly.nidaa.app.data.model.SunnahReminderType
import ly.nidaa.app.engine.HijriCalendar
import ly.nidaa.app.engine.PrayerTimeCalculator
import ly.nidaa.app.ui.components.GlassCard
import ly.nidaa.app.ui.components.PillBadge
import ly.nidaa.app.ui.theme.NidaaColors
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Hijri & Gregorian Calendar + Offline Date Converter (هجري ↔ ميلادي) + Islamic Occasions.
 */
@Composable
fun CalendarOccasionsSection(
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

    // Date Converter state
    var gregToHijriMode by remember { mutableStateOf(true) }
    var gYear by remember { mutableIntStateOf(today.year) }
    var gMonth by remember { mutableIntStateOf(today.monthValue) }
    var gDay by remember { mutableIntStateOf(today.dayOfMonth) }

    var hYear by remember { mutableIntStateOf(hijri.year) }
    var hMonth by remember { mutableIntStateOf(hijri.month) }
    var hDay by remember { mutableIntStateOf(hijri.day) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Today's Hijri & Gregorian + ±2 Libya Moon Sighting Adjustment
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
                    text = "تعديل التاريخ الهجري لمطابقة رؤية الهلال في ليبيا (± يومين):",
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

        // Offline Date Converter (هجري ↔ ميلادي)
        GlassCard {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.SwapHoriz,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "محوّل التاريخ (هجري ↔ ميلادي)",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PillBadge(
                        text = "ميلادي ← هجري",
                        active = gregToHijriMode,
                        modifier = Modifier.weight(1f),
                        onClick = { gregToHijriMode = true }
                    )
                    PillBadge(
                        text = "هجري ← ميلادي",
                        active = !gregToHijriMode,
                        modifier = Modifier.weight(1f),
                        onClick = { gregToHijriMode = false }
                    )
                }

                if (gregToHijriMode) {
                    val maxDays = runCatching { LocalDate.of(gYear, gMonth, 1).lengthOfMonth() }.getOrDefault(28)
                    val safeDay = gDay.coerceIn(1, maxDays)
                    val safeDate = LocalDate.of(gYear, gMonth, safeDay)
                    val converted = HijriCalendar.fromGregorian(safeDate, settings.hijriOffsetDays)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        DateNumberStepper("اليوم", safeDay, 1..maxDays) { gDay = it }
                        DateNumberStepper("الشهر", gMonth, 1..12) { gMonth = it }
                        DateNumberStepper("السنة", gYear, 1950..2100) { gYear = it }
                    }

                    Text(
                        text = converted.formatted(),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f))
                            .padding(vertical = 10.dp)
                    )
                } else {
                    val maxHDays = HijriCalendar.daysInHijriMonth(hYear, hMonth)
                    val safeHDay = hDay.coerceIn(1, maxHDays)
                    val convertedG = HijriCalendar.toGregorian(hYear, hMonth, safeHDay, settings.hijriOffsetDays)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        DateNumberStepper("اليوم", safeHDay, 1..maxHDays) { hDay = it }
                        DateNumberStepper("الشهر", hMonth, 1..12) { hMonth = it }
                        DateNumberStepper("السنة", hYear, 1370..1520) { hYear = it }
                    }

                    Text(
                        text = "${HijriDate.HIJRI_MONTHS.getOrElse(hMonth - 1) { "" }} • ${convertedG.format(gregFmt)}",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f))
                            .padding(vertical = 10.dp, horizontal = 8.dp)
                    )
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
                                HijriDate.HIJRI_MONTHS.getOrElse(occ.hijriMonth - 1) { "" }
                            }",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = occ.description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.88f)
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
private fun DateNumberStepper(
    label: String,
    value: Int,
    range: IntRange,
    onChange: (Int) -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { onChange((value - 1).coerceIn(range)) }) {
                Icon(Icons.Rounded.Remove, contentDescription = "إنقاص $label")
            }
            Text(
                text = "$value",
                style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                fontWeight = FontWeight.Bold
            )
            IconButton(onClick = { onChange((value + 1).coerceIn(range)) }) {
                Icon(Icons.Rounded.Add, contentDescription = "زيادة $label")
            }
        }
    }
}

/**
 * Sunnah Reminders (text reminders only — NO full surahs) + Optional Prayer & Qada Tracker.
 * Strictly NO electronic Sebha / Tasbeeh.
 */
@Composable
fun SunnahAndTrackerSection(
    settings: AppSettings,
    todayLog: Map<Prayer, PrayerTrackStatus>,
    qadaCounts: Map<Prayer, Int>,
    onToggleSunnah: (SunnahReminderType, Boolean) -> Unit,
    onSetPrayerStatus: (Prayer, PrayerTrackStatus) -> Unit,
    onAdjustQada: (Prayer, Int) -> Unit
) {
    val today = remember { PrayerTimeCalculator.todayInLibya() }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = "التذكيرات السننية (إشعارات نصية فقط)",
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
                        Text(prayer.displayNameFor(today), style = MaterialTheme.typography.titleMedium)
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
                                style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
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
