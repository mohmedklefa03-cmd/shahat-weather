package ly.mihwar.weather

import android.content.Context
import android.content.res.Configuration
import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import ly.mihwar.weather.ui.MihwarViewModel
import ly.mihwar.weather.ui.components.AtmosphericAuroraBackground
import ly.mihwar.weather.ui.components.FloatingPillBottomNavWithScrim
import ly.mihwar.weather.ui.components.MihwarTab
import ly.mihwar.weather.ui.screens.CitySelectorSheet
import ly.mihwar.weather.ui.screens.HomeScreen
import ly.mihwar.weather.ui.screens.MapScreen
import ly.mihwar.weather.ui.screens.ModelsScreen
import ly.mihwar.weather.ui.screens.SettingsScreen
import ly.mihwar.weather.ui.theme.MihwarTheme
import java.util.Locale

class MainActivity : ComponentActivity() {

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
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )
        setContent {
            MihwarAppRoot()
        }
    }
}

@Composable
private fun MihwarAppRoot(
    viewModel: MihwarViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    var selectedTab by remember { mutableStateOf(MihwarTab.HOME) }
    var showCityPicker by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }

    val scenario = uiState.scenario
    val settings = uiState.settings
    val safeIndex = uiState.selectedHourIndex.coerceIn(0, (scenario.hourlyPoints.lastIndex).coerceAtLeast(0))
    val liveMood = scenario.hourlyPoints[safeIndex].mood

    BackHandler(enabled = showSettings) {
        showSettings = false
    }

    MihwarTheme(mood = liveMood) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Live adaptive atmospheric aurora + subtle breathing hero isobar contours + snow particles
            AtmosphericAuroraBackground(
                mood = liveMood,
                reducedMotion = settings.reducedMotion
            )

            if (showSettings) {
                SettingsScreen(
                    settings = settings,
                    onUpdateSettings = viewModel::updateSettings,
                    onClose = { showSettings = false }
                )
            } else {
                Crossfade(
                    targetState = selectedTab,
                    animationSpec = tween(if (settings.reducedMotion) 100 else 220),
                    label = "mihwarTabs"
                ) { tab ->
                    when (tab) {
                        MihwarTab.HOME -> HomeScreen(
                            scenario = scenario,
                            settings = settings,
                            selectedHourIndex = safeIndex,
                            isRefreshing = uiState.isRefreshing,
                            isOfflineFallback = uiState.isOfflineFallback,
                            statusNoteAr = uiState.statusNoteAr,
                            onSelectHourIndex = viewModel::selectHourIndex,
                            onRefresh = viewModel::refreshNow,
                            onOpenCityPicker = { showCityPicker = true },
                            onOpenModelsTab = { selectedTab = MihwarTab.MODELS },
                            onOpenSettings = { showSettings = true }
                        )
                        MihwarTab.MODELS -> ModelsScreen(
                            scenario = scenario,
                            settings = settings
                        )
                        MihwarTab.MAP -> MapScreen(
                            scenario = scenario,
                            settings = settings
                        )
                    }
                }

                // 3-Tab Floating Pill Navigation with smooth bottom fade scrim
                FloatingPillBottomNavWithScrim(
                    selectedTab = selectedTab,
                    onSelectTab = { selectedTab = it },
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }

            if (showCityPicker) {
                CitySelectorSheet(
                    selectedCityId = uiState.selectedCity.id,
                    savedCityIds = settings.savedCityIds,
                    onSelectCity = { chosen -> viewModel.selectCity(chosen) },
                    onDismiss = { showCityPicker = false }
                )
            }
        }
    }
}
