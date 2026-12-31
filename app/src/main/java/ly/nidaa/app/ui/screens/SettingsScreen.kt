package ly.nidaa.app.ui.screens

import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import ly.nidaa.app.R
import ly.nidaa.app.alarm.SystemGuardHelper
import ly.nidaa.app.data.model.AppSettings
import ly.nidaa.app.data.model.AutoSilentTrigger
import ly.nidaa.app.data.model.IqamaAlertMode
import ly.nidaa.app.data.model.LibyanCity
import ly.nidaa.app.data.model.Prayer
import ly.nidaa.app.data.model.PrayerAlertConfig
import ly.nidaa.app.data.model.PrayerSoundType
import ly.nidaa.app.data.model.ThemeModeOption
import ly.nidaa.app.ui.components.GlassCard
import ly.nidaa.app.ui.components.PillBadge
import ly.nidaa.app.ui.theme.NidaaColors
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsSection(
    city: LibyanCity,
    settings: AppSettings,
    onOpenCityPicker: () -> Unit,
    onRequestGpsDetect: () -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onExportBackupJson: () -> String,
    onImportBackupJson: (String) -> Boolean,
    bottomPadding: PaddingValues = PaddingValues(0.dp)
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var guardStatus by remember { mutableStateOf(SystemGuardHelper.checkStatus(context)) }
    var expandedPrayer by remember { mutableStateOf<Prayer?>(null) }
    var pendingAudioTarget by remember { mutableStateOf<String?>(null) }
    var previewPlayer by remember { mutableStateOf<MediaPlayer?>(null) }

    // Automatically re-check Precision Guard permissions when user returns from Android Settings
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                guardStatus = SystemGuardHelper.checkStatus(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            runCatching { previewPlayer?.release() }
        }
    }

    fun playPreview(soundType: PrayerSoundType, customUri: String?) {
        runCatching {
            previewPlayer?.stop()
            previewPlayer?.release()
        }
        val mp = when (soundType) {
            PrayerSoundType.SILENT, PrayerSoundType.VIBRATE_ONLY -> return
            PrayerSoundType.CUSTOM_URI -> {
                if (customUri.isNullOrBlank()) return
                runCatching { MediaPlayer.create(context, Uri.parse(customUri)) }.getOrNull()
            }
            PrayerSoundType.SYSTEM_ALARM -> {
                val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                    ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                runCatching { MediaPlayer.create(context, uri) }.getOrNull()
            }
            PrayerSoundType.FAJR_FIRST_SOFT -> MediaPlayer.create(context, R.raw.adhan_fajr_first)
            PrayerSoundType.TAKBIR -> MediaPlayer.create(context, R.raw.takbir_tone)
            PrayerSoundType.SOFT_CHIME -> MediaPlayer.create(context, R.raw.soft_chime)
            PrayerSoundType.ADHAN_CLASSIC -> MediaPlayer.create(context, R.raw.adhan_classic)
        }
        mp?.setOnCompletionListener { it.release() }
        mp?.start()
        previewPlayer = mp
    }

    val audioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            val displayName = uri.lastPathSegment?.substringAfterLast('/') ?: "ملف صوتي مخصص"
            when (val target = pendingAudioTarget) {
                "FIRST_FAJR" -> onUpdateSettings {
                    it.copy(
                        firstFajrSoundType = PrayerSoundType.CUSTOM_URI,
                        firstFajrCustomUri = uri.toString(),
                        firstFajrCustomName = displayName
                    )
                }
                null -> Unit
                else -> {
                    val p = runCatching { Prayer.valueOf(target) }.getOrNull()
                    if (p != null) {
                        onUpdateSettings { s ->
                            val nextCfg = s.configFor(p).copy(
                                soundType = PrayerSoundType.CUSTOM_URI,
                                customAudioUri = uri.toString(),
                                customAudioName = displayName
                            )
                            s.copy(prayerConfigs = s.prayerConfigs + (p to nextCfg))
                        }
                    }
                }
            }
        }
        pendingAudioTarget = null
    }

    // Local JSON Backup Export (SAF CreateDocument)
    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            val ok = runCatching {
                val json = onExportBackupJson()
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(json.toByteArray(Charsets.UTF_8))
                }
                true
            }.getOrDefault(false)
            Toast.makeText(
                context,
                if (ok) "تم حفظ النسخة الاحتياطية بنجاح" else "تعذّر حفظ الملف",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    // Local JSON Backup Import (SAF OpenDocument)
    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val ok = runCatching {
                val json = context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
                    it.readText()
                } ?: return@runCatching false
                onImportBackupJson(json)
            }.getOrDefault(false)
            Toast.makeText(
                context,
                if (ok) "تمت استعادة الإعدادات والمفضلة بنجاح" else "ملف النسخة الاحتياطية غير صالح",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = bottomPadding.calculateBottomPadding() + 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // City & GPS
        item {
            GlassCard(highlighted = true) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(city.nameAr, style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "${city.region.arabicName} • Africa/Tripoli (UTC+2)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Row {
                        IconButton(onClick = onRequestGpsDetect) {
                            Icon(Icons.Rounded.MyLocation, contentDescription = "GPS", tint = MaterialTheme.colorScheme.primary)
                        }
                        TextButton(onClick = onOpenCityPicker) { Text("تغيير") }
                    }
                }
            }
        }

        // «حارس الدقة التلقائي» (Auto Precision Guard)
        item {
            GlassCard(highlighted = !guardStatus.allCoreReady) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Security,
                            contentDescription = null,
                            tint = if (guardStatus.allCoreReady) NidaaColors.AlertGreen else NidaaColors.AlertAmber
                        )
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "حارس الدقة التلقائي",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = if (guardStatus.allCoreReady) "جميع الصلاحيات الأساسية جاهزة لأذان دقيق"
                                else "أكمل الإعدادات التالية لضمان عدم تأخر الأذان",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    GuardCheckRow(
                        label = "صلاحية الإشعارات",
                        ok = guardStatus.notificationsEnabled,
                        onFix = { SystemGuardHelper.openNotificationSettings(context) }
                    )
                    GuardCheckRow(
                        label = "المنبهات الدقيقة (Exact Alarms)",
                        ok = guardStatus.exactAlarmsAllowed,
                        onFix = { SystemGuardHelper.openExactAlarmSettings(context) }
                    )
                    GuardCheckRow(
                        label = "استثناء من تحسين البطارية",
                        ok = guardStatus.batteryOptimizationIgnored,
                        onFix = { SystemGuardHelper.requestIgnoreBatteryOptimizations(context) }
                    )
                    GuardCheckRow(
                        label = "إذن الوضع الصامت التلقائي (DND)",
                        ok = guardStatus.dndAccessGranted,
                        onFix = { SystemGuardHelper.openDndPolicySettings(context) }
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Text(
                        text = "إرشادات الشركات لضمان العمل بالخلفية:",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    SystemGuardHelper.oemTips.forEach { tip ->
                        Text(
                            text = "• ${tip.brand}: ${tip.tip}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // First Adhan for Fajr independent section
        item {
            GlassCard(accentBorderColor = NidaaColors.FajrFirstTurquoise.copy(alpha = 0.5f)) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "الأذان الأول للفجر (مستقل)",
                                style = MaterialTheme.typography.titleMedium,
                                color = NidaaColors.FajrFirstTurquoise
                            )
                            Text(
                                text = "يُحسب نسبياً من الفجر المعدّل يدوياً بقناة وصوت مستقلين",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = settings.firstFajrEnabled,
                            onCheckedChange = { on -> onUpdateSettings { it.copy(firstFajrEnabled = on) } }
                        )
                    }
                    Text(
                        text = "قبل الفجر بـ ${settings.firstFajrOffsetMinutes} دقيقة",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Slider(
                        value = settings.firstFajrOffsetMinutes.toFloat(),
                        onValueChange = { v ->
                            onUpdateSettings { it.copy(firstFajrOffsetMinutes = v.roundToInt().coerceIn(5, 60)) }
                        },
                        valueRange = 5f..60f,
                        steps = 54
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        PrayerSoundType.entries.forEach { st ->
                            PillBadge(
                                text = st.arabicName,
                                active = settings.firstFajrSoundType == st,
                                onClick = {
                                    if (st == PrayerSoundType.CUSTOM_URI) {
                                        pendingAudioTarget = "FIRST_FAJR"
                                        audioPicker.launch(arrayOf("audio/*"))
                                    } else {
                                        onUpdateSettings { it.copy(firstFajrSoundType = st) }
                                    }
                                }
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = {
                            playPreview(settings.firstFajrSoundType, settings.firstFajrCustomUri)
                        }) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("تجربة الصوت")
                        }
                        settings.firstFajrCustomName?.let { name ->
                            if (settings.firstFajrSoundType == PrayerSoundType.CUSTOM_URI) {
                                Text(
                                    text = name,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.align(Alignment.CenterVertically)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Friday dedicated settings
        item {
            GlassCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "إعدادات يوم الجمعة",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "تذكير مبكر مخصص لصلاة الجمعة:",
                        style = MaterialTheme.typography.labelLarge
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(0, 30, 45, 60, 90).forEach { mins ->
                            PillBadge(
                                text = if (mins == 0) "إيقاف" else "قبل $mins د",
                                active = settings.fridayEarlyReminderMinutes == mins,
                                onClick = { onUpdateSettings { it.copy(fridayEarlyReminderMinutes = mins) } }
                            )
                        }
                    }
                    SwitchRow(
                        title = "إبقاء الجمعة بدون إقامة",
                        subtitle = "عرض موعد الأذان والخطبة فقط بدون عدّاد أو منبه إقامة",
                        checked = settings.skipFridayIqama,
                        onCheckedChange = { on -> onUpdateSettings { it.copy(skipFridayIqama = on) } }
                    )
                }
            }
        }

        // Per-Prayer Alert, Sound, Custom MP3, Pre-Adhan Reminder, Iqama, & Manual Offset
        item {
            Text(
                text = "تخصيص الأذان، الإقامة، والتعديل اليدوي لكل صلاة",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }

        Prayer.fivePrayers.forEach { prayer ->
            item(key = "cfg_${prayer.name}") {
                val cfg = settings.configFor(prayer)
                val isExpanded = expandedPrayer == prayer
                PerPrayerConfigCard(
                    prayer = prayer,
                    cfg = cfg,
                    expanded = isExpanded,
                    onToggleExpand = { expandedPrayer = if (isExpanded) null else prayer },
                    onUpdateConfig = { transform ->
                        onUpdateSettings { s ->
                            s.copy(prayerConfigs = s.prayerConfigs + (prayer to transform(s.configFor(prayer))))
                        }
                    },
                    onPickCustomAudio = {
                        pendingAudioTarget = prayer.name
                        audioPicker.launch(arrayOf("audio/*"))
                    },
                    onPreviewSound = { playPreview(cfg.soundType, cfg.customAudioUri) }
                )
            }
        }

        // Auto Silent (DND) & Smart Assistant Controls
        item {
            GlassCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "الوضع الصامت التلقائي وأدوات الصلاة",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    SwitchRow(
                        title = "الوضع الصامت التلقائي وقت الصلاة",
                        subtitle = "لمدة ${settings.autoSilentDurationMinutes} دقيقة مع حفظ حالة الصوت السابقة",
                        checked = settings.autoSilentEnabled,
                        onCheckedChange = { on ->
                            onUpdateSettings { it.copy(autoSilentEnabled = on) }
                            if (on && !guardStatus.dndAccessGranted) {
                                SystemGuardHelper.openDndPolicySettings(context)
                            }
                        }
                    )
                    if (settings.autoSilentEnabled) {
                        Text("وقت التفعيل:", style = MaterialTheme.typography.labelLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            AutoSilentTrigger.entries.forEach { trig ->
                                PillBadge(
                                    text = trig.arabicName,
                                    active = settings.autoSilentTrigger == trig,
                                    onClick = { onUpdateSettings { it.copy(autoSilentTrigger = trig) } }
                                )
                            }
                        }
                        Text(
                            text = "المدة: ${settings.autoSilentDurationMinutes} دقيقة (5–45 د) — إذا كان الهاتف صامتاً أصلاً لا يُعاد للعام",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Slider(
                            value = settings.autoSilentDurationMinutes.toFloat(),
                            onValueChange = { v ->
                                onUpdateSettings { it.copy(autoSilentDurationMinutes = v.roundToInt().coerceIn(5, 45)) }
                            },
                            valueRange = 5f..45f,
                            steps = 39
                        )
                    }
                    SwitchRow(
                        title = "كتم الأذان بقلب الهاتف (Flip to Mute)",
                        subtitle = "يعمل مستشعر التسارع أثناء رنين الأذان فقط لتوفير البطارية",
                        checked = settings.flipToMuteEnabled,
                        onCheckedChange = { on -> onUpdateSettings { it.copy(flipToMuteEnabled = on) } }
                    )
                    SwitchRow(
                        title = "كشف المكالمة الهاتفية بدون صلاحيات حساسة",
                        subtitle = "تحويل الأذان إلى اهتزاز خفيف أثناء المكالمة عبر AudioManager",
                        checked = settings.smartCallQuietEnabled,
                        onCheckedChange = { on -> onUpdateSettings { it.copy(smartCallQuietEnabled = on) } }
                    )
                    SwitchRow(
                        title = "الإشعار الدائم في شريط الإشعارات",
                        subtitle = "عرض الصلاة القادمة أو الإقامة ومواقيت اليوم",
                        checked = settings.ongoingNotificationEnabled,
                        onCheckedChange = { on -> onUpdateSettings { it.copy(ongoingNotificationEnabled = on) } }
                    )
                    SwitchRow(
                        title = "شريط التقدم المباشر في الإشعار",
                        subtitle = "توافق آمن مع NotificationCompat",
                        checked = settings.liveUpdatesEnabled,
                        onCheckedChange = { on -> onUpdateSettings { it.copy(liveUpdatesEnabled = on) } }
                    )
                }
            }
        }

        // Theme & Display Preferences
        item {
            GlassCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "المظهر والتنسيق",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ThemeModeOption.entries.forEach { mode ->
                            PillBadge(
                                text = mode.arabicName,
                                active = settings.themeMode == mode,
                                onClick = { onUpdateSettings { it.copy(themeMode = mode) } }
                            )
                        }
                    }
                    SwitchRow(
                        title = "نظام 24 ساعة",
                        subtitle = if (settings.use24HourFormat) "مثال: 18:10" else "مثال: 06:10 م",
                        checked = settings.use24HourFormat,
                        onCheckedChange = { on -> onUpdateSettings { it.copy(use24HourFormat = on) } }
                    )
                    SwitchRow(
                        title = "الأرقام العربية الشرقية (١٢٣)",
                        subtitle = "تبديل شكل الأرقام في المواقيت والعدّاد",
                        checked = settings.useArabicDigits,
                        onCheckedChange = { on -> onUpdateSettings { it.copy(useArabicDigits = on) } }
                    )
                }
            }
        }

        // Local Offline JSON Backup & Restore
        item {
            GlassCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Backup,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "النسخ الاحتياطي والاستعادة (JSON)",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "تصدير واستيراد الإعدادات، التعديلات اليدوية، الإقامة، المفضلة، والفوائت محلياً بدون إنترنت",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { exportLauncher.launch("nidaa_libya_backup.json") },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Upload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("تصدير")
                        }
                        OutlinedButton(
                            onClick = { importLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("استعادة")
                        }
                    }
                }
            }
        }

        // About Card
        item {
            GlassCard {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("نداء — الإصدار 1.0.0", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                    Text(
                        text = "حصري لدولة ليبيا • يعمل 100% أوفلاين بدون إنترنت أو إعلانات أو تتبع.\n" +
                            "المعايير الفلكية: Africa/Tripoli (UTC+2 ثابت)، الفجر 19.5°، العشاء 17.5°، العصر (مذهب الجمهور).",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun GuardCheckRow(label: String, ok: Boolean, onFix: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Icon(
                imageVector = if (ok) Icons.Rounded.CheckCircle else Icons.Rounded.WarningAmber,
                contentDescription = null,
                tint = if (ok) NidaaColors.AlertGreen else NidaaColors.AlertAmber,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(text = label, style = MaterialTheme.typography.bodyMedium)
        }
        if (!ok) {
            Button(
                onClick = onFix,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text("تفعيل")
            }
        } else {
            Text(
                text = "جاهز",
                style = MaterialTheme.typography.labelLarge,
                color = NidaaColors.AlertGreen
            )
        }
    }
}

@Composable
private fun SwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.width(8.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PerPrayerConfigCard(
    prayer: Prayer,
    cfg: PrayerAlertConfig,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onUpdateConfig: ((PrayerAlertConfig) -> PrayerAlertConfig) -> Unit,
    onPickCustomAudio: () -> Unit,
    onPreviewSound: () -> Unit
) {
    GlassCard(cornerRadius = 20.dp, contentPadding = PaddingValues(14.dp), onClick = onToggleExpand) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(prayer.arabicName, style = MaterialTheme.typography.titleMedium)
                    val offsetTxt = if (cfg.manualOffsetMinutes == 0) "" else " • تعديل ${if (cfg.manualOffsetMinutes > 0) "+" else ""}${cfg.manualOffsetMinutes} د"
                    Text(
                        text = "${cfg.soundType.arabicName} • الإقامة ${cfg.iqamaMinutes} د$offsetTxt",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Switch(
                        checked = cfg.enabled,
                        onCheckedChange = { on -> onUpdateConfig { it.copy(enabled = on) } }
                    )
                    Icon(
                        imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = null
                    )
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Text("صوت الأذان:", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        PrayerSoundType.entries
                            .filter { it != PrayerSoundType.FAJR_FIRST_SOFT || prayer == Prayer.FAJR }
                            .forEach { st ->
                                PillBadge(
                                    text = st.arabicName,
                                    active = cfg.soundType == st,
                                    onClick = {
                                        if (st == PrayerSoundType.CUSTOM_URI) onPickCustomAudio()
                                        else onUpdateConfig { it.copy(soundType = st) }
                                    }
                                )
                            }
                    }
                    OutlinedButton(onClick = onPreviewSound) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("تجربة الصوت")
                    }

                    // Manual offset ± minutes
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("تعديل الوقت يدوياً (± د)", style = MaterialTheme.typography.bodyMedium)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = {
                                onUpdateConfig { it.copy(manualOffsetMinutes = (it.manualOffsetMinutes - 1).coerceIn(-30, 30)) }
                            }) { Icon(Icons.Rounded.Remove, contentDescription = null) }
                            Text(
                                text = "${if (cfg.manualOffsetMinutes > 0) "+" else ""}${cfg.manualOffsetMinutes}",
                                style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.Bold
                            )
                            IconButton(onClick = {
                                onUpdateConfig { it.copy(manualOffsetMinutes = (it.manualOffsetMinutes + 1).coerceIn(-30, 30)) }
                            }) { Icon(Icons.Rounded.Add, contentDescription = null) }
                        }
                    }

                    // Pre-Adhan Reminder
                    Text("تذكير قبل الأذان:", style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(0, 5, 10, 15, 20, 30).forEach { mins ->
                            PillBadge(
                                text = if (mins == 0) "إيقاف" else "$mins د",
                                active = cfg.preAdhanMinutes == mins,
                                onClick = { onUpdateConfig { it.copy(preAdhanMinutes = mins) } }
                            )
                        }
                    }

                    // Independent Iqamah Configuration (5..45 min + Alert Mode)
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("مدة الانتظار للإقامة (5–45 د)", style = MaterialTheme.typography.bodyMedium)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = {
                                onUpdateConfig { it.copy(iqamaMinutes = (it.iqamaMinutes - 1).coerceIn(5, 45)) }
                            }) { Icon(Icons.Rounded.Remove, contentDescription = null) }
                            Text(
                                text = "${cfg.iqamaMinutes} د",
                                style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.Bold
                            )
                            IconButton(onClick = {
                                onUpdateConfig { it.copy(iqamaMinutes = (it.iqamaMinutes + 1).coerceIn(5, 45)) }
                            }) { Icon(Icons.Rounded.Add, contentDescription = null) }
                        }
                    }
                    SwitchRow(
                        title = "منبه الإقامة (قناة مستقلة)",
                        subtitle = "تنبيه عند حلول وقت إقامة صلاة ${prayer.arabicName}",
                        checked = cfg.iqamaEnabled,
                        onCheckedChange = { on -> onUpdateConfig { it.copy(iqamaEnabled = on) } }
                    )
                    if (cfg.iqamaEnabled) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            IqamaAlertMode.entries.forEach { mode ->
                                PillBadge(
                                    text = mode.arabicName,
                                    active = cfg.iqamaAlertMode == mode,
                                    onClick = { onUpdateConfig { it.copy(iqamaAlertMode = mode) } }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
