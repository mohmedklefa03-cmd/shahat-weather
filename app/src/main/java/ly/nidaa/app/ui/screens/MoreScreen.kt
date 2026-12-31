package ly.nidaa.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ly.nidaa.app.data.model.AppSettings
import ly.nidaa.app.data.model.LibyanCity
import ly.nidaa.app.data.model.Prayer
import ly.nidaa.app.data.model.PrayerTrackStatus
import ly.nidaa.app.data.model.SunnahReminderType
import ly.nidaa.app.ui.components.PillBadge

/**
 * 4th Tab («المزيد»): unified, uncluttered hub for:
 * 0 -> الجداول وإمساكية رمضان
 * 1 -> التقويم والمحوّل والمناسبات
 * 2 -> السنن والمتابعة والفوائت
 * 3 -> الإعدادات وحارس الدقة والنسخ الاحتياطي
 */
@Composable
fun MoreScreen(
    selectedSection: Int,
    onSelectSection: (Int) -> Unit,
    city: LibyanCity,
    settings: AppSettings,
    todayLog: Map<Prayer, PrayerTrackStatus>,
    qadaCounts: Map<Prayer, Int>,
    onOpenCityPicker: () -> Unit,
    onRequestGpsDetect: () -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onSetHijriOffset: (Int) -> Unit,
    onToggleSunnah: (SunnahReminderType, Boolean) -> Unit,
    onSetPrayerStatus: (Prayer, PrayerTrackStatus) -> Unit,
    onAdjustQada: (Prayer, Int) -> Unit,
    onExportBackupJson: () -> String,
    onImportBackupJson: (String) -> Boolean,
    contentPadding: PaddingValues
) {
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
            text = "المزيد",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "الجداول • التقويم والمحوّل • السنن والفوائت • الإعدادات",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(12.dp))

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item { PillBadge("الجداول ورمضان", active = selectedSection == 0) { onSelectSection(0) } }
            item { PillBadge("التقويم والمحوّل", active = selectedSection == 1) { onSelectSection(1) } }
            item { PillBadge("السنن والفوائت", active = selectedSection == 2) { onSelectSection(2) } }
            item { PillBadge("الإعدادات", active = selectedSection == 3) { onSelectSection(3) } }
        }
        Spacer(Modifier.height(12.dp))

        when (selectedSection) {
            0 -> SchedulesSection(
                city = city,
                settings = settings,
                bottomPadding = contentPadding
            )
            1 -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = contentPadding.calculateBottomPadding() + 104.dp)
            ) {
                item {
                    CalendarOccasionsSection(
                        settings = settings,
                        onSetHijriOffset = onSetHijriOffset
                    )
                }
            }
            2 -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = contentPadding.calculateBottomPadding() + 104.dp)
            ) {
                item {
                    SunnahAndTrackerSection(
                        settings = settings,
                        todayLog = todayLog,
                        qadaCounts = qadaCounts,
                        onToggleSunnah = onToggleSunnah,
                        onSetPrayerStatus = onSetPrayerStatus,
                        onAdjustQada = onAdjustQada
                    )
                }
            }
            else -> SettingsSection(
                city = city,
                settings = settings,
                onOpenCityPicker = onOpenCityPicker,
                onRequestGpsDetect = onRequestGpsDetect,
                onUpdateSettings = onUpdateSettings,
                onExportBackupJson = onExportBackupJson,
                onImportBackupJson = onImportBackupJson,
                bottomPadding = contentPadding
            )
        }
    }
}
