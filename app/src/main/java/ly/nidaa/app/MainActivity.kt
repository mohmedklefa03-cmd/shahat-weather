package ly.nidaa.app

import android.Manifest
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Mosque
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import ly.nidaa.app.alarm.AlarmScheduler
import ly.nidaa.app.alarm.NotificationHelper
import ly.nidaa.app.data.cities.LibyaCities
import ly.nidaa.app.data.model.AppSettings
import ly.nidaa.app.data.model.PrayerTrackStatus
import ly.nidaa.app.data.model.ThemeModeOption
import ly.nidaa.app.data.prefs.NidaaPreferences
import ly.nidaa.app.engine.HijriCalendar
import ly.nidaa.app.engine.PrayerTimeCalculator
import ly.nidaa.app.location.LibyaLocationHelper
import ly.nidaa.app.ui.components.LivingSkyCanvas
import ly.nidaa.app.ui.screens.CityPickerSheet
import ly.nidaa.app.ui.screens.HomeScreen
import ly.nidaa.app.ui.screens.SchedulesScreen
import ly.nidaa.app.ui.screens.SettingsScreen
import ly.nidaa.app.ui.screens.ToolsScreen
import ly.nidaa.app.ui.theme.NidaaTheme
import ly.nidaa.app.widget.WidgetUpdater
import java.time.LocalDate

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val prefs = NidaaPreferences(this)

        setContent {
            val settings by prefs.settings.collectAsState()
            NidaaTheme(
                themeMode = settings.themeMode,
                dynamicColor = settings.dynamicColorEnabled
            ) {
                NidaaRootApp(prefs = prefs, settings = settings)
            }
        }
    }
}

@Composable
private fun NidaaRootApp(
    prefs: NidaaPreferences,
    settings: AppSettings
) {
    val context = LocalContext.current
    val favoriteDhikrs by prefs.favoriteDhikrIds.collectAsState()
    val todayLog by prefs.todayLog.collectAsState()
    val qadaCounts by prefs.qadaCounts.collectAsState()

    var currentTab by remember { mutableIntStateOf(0) }
    var showCityPicker by remember { mutableStateOf(false) }
    var travelSuggestion by remember { mutableStateOf<LibyaLocationHelper.DetectionResult?>(null) }

    val city = remember(settings.selectedCityId) { LibyaCities.byId(settings.selectedCityId) }
    val systemDark = isSystemInDarkTheme()
    val isLight = when (settings.themeMode) {
        ThemeModeOption.LIGHT -> true
        ThemeModeOption.DARK -> false
        ThemeModeOption.SYSTEM -> !systemDark
    }

    val now = PrayerTimeCalculator.nowInLibya()
    val todayTimes = remember(now.toLocalDate(), city, settings) {
        PrayerTimeCalculator.calculate(now.toLocalDate(), city, settings)
    }
    val skyPhase = remember(now.minute, todayTimes) {
        PrayerTimeCalculator.skyPhase(now, todayTimes)
    }
    val moonPhase = remember(now.toLocalDate()) {
        HijriCalendar.moonPhaseFraction(now.toLocalDate())
    }

    fun applySettingsUpdate(transform: (AppSettings) -> AppSettings) {
        prefs.updateSettings(transform)
        NotificationHelper.createChannels(context)
        AlarmScheduler.rescheduleAll(context)
        WidgetUpdater.updateAll(context)
    }

    // Request POST_NOTIFICATIONS politely on Android 13+
    val notifPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            AlarmScheduler.rescheduleAll(context)
        }
    }

    // Optional GPS city detection
    val locationPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { map ->
        val ok = map[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            map[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (ok) {
            val res = LibyaLocationHelper.detectNearestCityOffline(context, settings.selectedCityId)
            if (res != null) {
                applySettingsUpdate { it.copy(selectedCityId = res.city.id) }
                travelSuggestion = null
                Toast.makeText(context, "تم تحديد المدينة: ${res.city.nameAr}", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(context, "تعذّر الحصول على موقع حالي داخل ليبيا", Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun requestGpsCityDetect() {
        if (LibyaLocationHelper.hasLocationPermission(context)) {
            val res = LibyaLocationHelper.detectNearestCityOffline(context, settings.selectedCityId)
            if (res != null) {
                applySettingsUpdate { it.copy(selectedCityId = res.city.id) }
                travelSuggestion = null
                showCityPicker = false
                Toast.makeText(context, "تم تحديد المدينة: ${res.city.nameAr}", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(context, "فعّل GPS أو اختر المدينة يدوياً", Toast.LENGTH_SHORT).show()
            }
        } else {
            locationPermLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        // Check offline travel suggestion passively if user already granted GPS permission
        if (LibyaLocationHelper.hasLocationPermission(context)) {
            val res = LibyaLocationHelper.detectNearestCityOffline(context, settings.selectedCityId)
            if (res != null && res.isTravelSuggestion) {
                travelSuggestion = res
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // «سماء مدينتك الحيّة» global animated atmospheric backdrop
        LivingSkyCanvas(
            skyPhase = skyPhase,
            moonPhaseFraction = moonPhase,
            isLightTheme = isLight
        )

        Scaffold(
            containerColor = Color.Transparent,
            bottomBar = {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                    tonalElevation = 0.dp
                ) {
                    val items = listOf(
                        Triple(0, "الرئيسية", Icons.Rounded.Mosque),
                        Triple(1, "الجداول", Icons.Rounded.CalendarMonth),
                        Triple(2, "الأدوات", Icons.Rounded.Explore),
                        Triple(3, "الإعدادات", Icons.Rounded.Settings)
                    )
                    items.forEach { (idx, label, icon) ->
                        NavigationBarItem(
                            selected = currentTab == idx,
                            onClick = { currentTab = idx },
                            icon = { Icon(icon, contentDescription = label) },
                            label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primary,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                    }
                }
            }
        ) { innerPadding ->
            Crossfade(
                targetState = currentTab,
                animationSpec = tween(220),
                label = "mainTabs"
            ) { tab ->
                when (tab) {
                    0 -> HomeScreen(
                        city = city,
                        settings = settings,
                        todayLog = todayLog,
                        travelSuggestion = travelSuggestion,
                        onOpenCityPicker = { showCityPicker = true },
                        onAcceptTravelCity = { newCity ->
                            applySettingsUpdate { it.copy(selectedCityId = newCity.id) }
                            travelSuggestion = null
                        },
                        onDismissTravelCity = { travelSuggestion = null },
                        onToggleFirstFajr = { on -> applySettingsUpdate { it.copy(firstFajrEnabled = on) } },
                        onTogglePrayerAlert = { prayer ->
                            applySettingsUpdate { s ->
                                val cfg = s.configFor(prayer)
                                s.copy(prayerConfigs = s.prayerConfigs + (prayer to cfg.copy(enabled = !cfg.enabled)))
                            }
                        },
                        onCyclePrayerStatus = { prayer ->
                            val cur = todayLog[prayer] ?: PrayerTrackStatus.NONE
                            val next = when (cur) {
                                PrayerTrackStatus.NONE -> PrayerTrackStatus.ON_TIME
                                PrayerTrackStatus.ON_TIME -> PrayerTrackStatus.LATE
                                PrayerTrackStatus.LATE -> PrayerTrackStatus.MISSED
                                PrayerTrackStatus.MISSED -> PrayerTrackStatus.NONE
                            }
                            prefs.setPrayerStatus(LocalDate.now(), prayer, next)
                        },
                        contentPadding = innerPadding
                    )
                    1 -> SchedulesScreen(
                        city = city,
                        settings = settings,
                        contentPadding = innerPadding
                    )
                    2 -> ToolsScreen(
                        city = city,
                        settings = settings,
                        favoriteDhikrIds = favoriteDhikrs,
                        todayLog = todayLog,
                        qadaCounts = qadaCounts,
                        onToggleFavoriteDhikr = { prefs.toggleFavoriteDhikr(it) },
                        onSetHijriOffset = { off -> applySettingsUpdate { it.copy(hijriOffsetDays = off) } },
                        onToggleSunnah = { type, enabled ->
                            applySettingsUpdate { s ->
                                val nextSet = s.enabledSunnahReminders.toMutableSet()
                                if (enabled) nextSet.add(type) else nextSet.remove(type)
                                s.copy(enabledSunnahReminders = nextSet)
                            }
                        },
                        onSetPrayerStatus = { prayer, status ->
                            prefs.setPrayerStatus(LocalDate.now(), prayer, status)
                        },
                        onAdjustQada = { prayer, delta -> prefs.adjustQada(prayer, delta) },
                        contentPadding = innerPadding
                    )
                    else -> SettingsScreen(
                        city = city,
                        settings = settings,
                        onOpenCityPicker = { showCityPicker = true },
                        onRequestGpsDetect = ::requestGpsCityDetect,
                        onUpdateSettings = ::applySettingsUpdate,
                        contentPadding = innerPadding
                    )
                }
            }
        }
    }

    if (showCityPicker) {
        CityPickerSheet(
            selectedCityId = settings.selectedCityId,
            onSelectCity = { chosen ->
                applySettingsUpdate { it.copy(selectedCityId = chosen.id) }
                travelSuggestion = null
            },
            onRequestGpsDetect = ::requestGpsCityDetect,
            onDismiss = { showCityPicker = false }
        )
    }
}
