package ly.nidaa.app

import android.Manifest
import android.content.Context
import android.content.res.Configuration
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Mosque
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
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
import ly.nidaa.app.ui.components.NidaaGeometricLogo
import ly.nidaa.app.ui.screens.AdhkarScreen
import ly.nidaa.app.ui.screens.CityPickerSheet
import ly.nidaa.app.ui.screens.HomeScreen
import ly.nidaa.app.ui.screens.MoreScreen
import ly.nidaa.app.ui.screens.OnboardingScreen
import ly.nidaa.app.ui.screens.QiblaScreen
import ly.nidaa.app.ui.theme.NidaaColors
import ly.nidaa.app.ui.theme.NidaaTheme
import ly.nidaa.app.widget.WidgetUpdater
import java.time.LocalDate
import java.util.Locale

class MainActivity : ComponentActivity() {

    /**
     * Force Arabic (ar-LY / RTL) regardless of phone system language.
     */
    override fun attachBaseContext(newBase: Context) {
        val locale = Locale("ar", "LY")
        Locale.setDefault(locale)
        val config = Configuration(newBase.resources.configuration)
        config.setLocale(locale)
        config.setLayoutDirection(locale)
        super.attachBaseContext(newBase.createConfigurationContext(config))
    }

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

    var showSplash by remember { mutableStateOf(true) }
    var currentTab by remember { mutableIntStateOf(0) }
    var moreSection by remember { mutableIntStateOf(3) } // 0=Schedules, 1=Calendar, 2=Sunnah, 3=Settings
    var showCityPicker by remember { mutableStateOf(false) }
    var travelSuggestion by remember { mutableStateOf<LibyaLocationHelper.DetectionResult?>(null) }

    LaunchedEffect(Unit) {
        delay(650L)
        showSplash = false
    }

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

    LaunchedEffect(settings.onboardingCompleted) {
        if (settings.onboardingCompleted && LibyaLocationHelper.hasLocationPermission(context)) {
            val res = LibyaLocationHelper.detectNearestCityOffline(context, settings.selectedCityId)
            if (res != null && res.isTravelSuggestion) {
                travelSuggestion = res
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // «سماء مدينتك الحيّة» global animated atmospheric backdrop with WCAG AAA Scrim
        LivingSkyCanvas(
            skyPhase = skyPhase,
            moonPhaseFraction = moonPhase,
            isLightTheme = isLight
        )

        if (!settings.onboardingCompleted) {
            OnboardingScreen(
                settings = settings,
                onSelectCity = { chosen -> applySettingsUpdate { it.copy(selectedCityId = chosen.id) } },
                onRequestGpsDetect = ::requestGpsCityDetect,
                onUpdateSettings = ::applySettingsUpdate,
                onFinish = { applySettingsUpdate { it.copy(onboardingCompleted = true) } }
            )
        } else {
            val statusTopPadding = PaddingValues(top = 0.dp)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
            ) {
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
                            isAutoSilentActive = prefs.isAutoSilentCurrentlyActive(),
                            autoSilentUntilMs = prefs.autoSilentUntilEpochMs(),
                            travelSuggestion = travelSuggestion,
                            onOpenCityPicker = { showCityPicker = true },
                            onQuickSelectCity = { chosen ->
                                applySettingsUpdate { it.copy(selectedCityId = chosen.id) }
                                travelSuggestion = null
                            },
                            onOpenSchedules = {
                                moreSection = 0
                                currentTab = 3
                            },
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
                            contentPadding = statusTopPadding
                        )
                        1 -> AdhkarScreen(
                            favoriteIds = favoriteDhikrs,
                            fontScale = settings.adhkarFontScale,
                            onToggleFavorite = { prefs.toggleFavoriteDhikr(it) },
                            onChangeFontScale = { scale ->
                                applySettingsUpdate { it.copy(adhkarFontScale = scale) }
                            },
                            contentPadding = statusTopPadding
                        )
                        2 -> QiblaScreen(
                            city = city,
                            contentPadding = statusTopPadding
                        )
                        else -> MoreScreen(
                            selectedSection = moreSection,
                            onSelectSection = { moreSection = it },
                            city = city,
                            settings = settings,
                            todayLog = todayLog,
                            qadaCounts = qadaCounts,
                            onOpenCityPicker = { showCityPicker = true },
                            onRequestGpsDetect = ::requestGpsCityDetect,
                            onUpdateSettings = ::applySettingsUpdate,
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
                            onExportBackupJson = { prefs.exportBackupJson() },
                            onImportBackupJson = { json ->
                                val ok = prefs.importBackupJson(json)
                                if (ok) {
                                    NotificationHelper.createChannels(context)
                                    AlarmScheduler.rescheduleAll(context)
                                    WidgetUpdater.updateAll(context)
                                }
                                ok
                            },
                            contentPadding = statusTopPadding
                        )
                    }
                }

                // Floating Pill Bottom Navigation Bar (4 tabs: المواقيت، الأذكار، القبلة، المزيد)
                FloatingPillNavigationBar(
                    selectedIndex = currentTab,
                    onSelect = { currentTab = it },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 12.dp)
                )
            }
        }

        // Branded Geometric Vector Splash Screen overlay
        AnimatedVisibility(
            visible = showSplash,
            enter = fadeIn(tween(150)),
            exit = fadeOut(tween(380))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(NidaaColors.EmeraldDeep),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    NidaaGeometricLogo(size = 104.dp, cornerRadius = 28.dp)
                    Spacer(Modifier.height(16.dp))
                    Text(
                        text = "نداء",
                        style = MaterialTheme.typography.displaySmall,
                        color = NidaaColors.Gold
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "مواقيت الصلاة والأذان — ليبيا",
                        style = MaterialTheme.typography.bodyMedium,
                        color = NidaaColors.DarkTextSecondary
                    )
                }
            }
        }
    }

    if (showCityPicker) {
        CityPickerSheet(
            selectedCityId = settings.selectedCityId,
            favoriteCityIds = settings.favoriteCityIds,
            onSelectCity = { chosen ->
                applySettingsUpdate { it.copy(selectedCityId = chosen.id) }
                travelSuggestion = null
            },
            onToggleFavoriteCity = { id ->
                applySettingsUpdate { s ->
                    val next = s.favoriteCityIds.toMutableSet()
                    if (!next.add(id)) next.remove(id)
                    s.copy(favoriteCityIds = next)
                }
            },
            onRequestGpsDetect = ::requestGpsCityDetect,
            onDismiss = { showCityPicker = false }
        )
    }
}

private data class NavPillItem(val index: Int, val label: String, val icon: ImageVector)

@Composable
private fun FloatingPillNavigationBar(
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val items = remember {
        listOf(
            NavPillItem(0, "المواقيت", Icons.Rounded.Mosque),
            NavPillItem(1, "الأذكار", Icons.Rounded.AutoStories),
            NavPillItem(2, "القبلة", Icons.Rounded.Explore),
            NavPillItem(3, "المزيد", Icons.Rounded.GridView)
        )
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
        shadowElevation = 12.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEach { item ->
                val active = item.index == selectedIndex
                val pillBg = if (active) MaterialTheme.colorScheme.primary else Color.Transparent
                val contentColor = if (active) {
                    MaterialTheme.colorScheme.onPrimary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(50))
                        .background(pillBg)
                        .clickable { onSelect(item.index) }
                        .padding(vertical = 8.dp, horizontal = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = item.label,
                        tint = contentColor,
                        modifier = Modifier.size(21.dp)
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = item.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                        color = contentColor,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
