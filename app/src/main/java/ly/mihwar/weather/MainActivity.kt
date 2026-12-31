package ly.mihwar.weather

import android.content.Context
import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import ly.mihwar.weather.data.cities.LibyanCities
import ly.mihwar.weather.data.mock.ShahatMockRepository
import ly.mihwar.weather.data.model.WeatherMood
import ly.mihwar.weather.ui.components.AtmosphericAuroraBackground
import ly.mihwar.weather.ui.components.FloatingPillBottomNavWithScrim
import ly.mihwar.weather.ui.components.MihwarTab
import ly.mihwar.weather.ui.screens.CitySelectorSheet
import ly.mihwar.weather.ui.screens.HomeScreen
import ly.mihwar.weather.ui.screens.MapPreviewScreen
import ly.mihwar.weather.ui.screens.ModelsPreviewScreen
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
        enableEdgeToEdge()
        setContent {
            MihwarMilestone1App()
        }
    }
}

@Composable
private fun MihwarMilestone1App() {
    var selectedCityId by remember { mutableStateOf(LibyanCities.defaultCity.id) }
    var selectedMoodPreset by remember { mutableStateOf(WeatherMood.SNOW_FROST) }
    var selectedHourIndex by remember { mutableIntStateOf(0) }
    var selectedTab by remember { mutableStateOf(MihwarTab.HOME) }
    var showCityPicker by remember { mutableStateOf(false) }

    val city = remember(selectedCityId) { LibyanCities.byId(selectedCityId) }
    val scenario = remember(city, selectedMoodPreset) {
        ShahatMockRepository.scenarioFor(city, selectedMoodPreset)
    }
    val liveMood = scenario.hourlyPoints[selectedHourIndex.coerceIn(0, scenario.hourlyPoints.lastIndex)].mood

    MihwarTheme(mood = liveMood) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Live adaptive atmospheric aurora + subtle breathing hero isobar contours + snow particles
            AtmosphericAuroraBackground(mood = liveMood)

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
            ) {
                Crossfade(
                    targetState = selectedTab,
                    animationSpec = tween(220),
                    label = "mihwarTabs"
                ) { tab ->
                    when (tab) {
                        MihwarTab.HOME -> HomeScreen(
                            scenario = scenario,
                            selectedMoodPreset = selectedMoodPreset,
                            selectedHourIndex = selectedHourIndex,
                            onSelectMoodPreset = { mood ->
                                selectedMoodPreset = mood
                                selectedHourIndex = 0
                            },
                            onSelectHourIndex = { selectedHourIndex = it },
                            onOpenCityPicker = { showCityPicker = true },
                            onOpenModelsTab = { selectedTab = MihwarTab.MODELS }
                        )
                        MihwarTab.MODELS -> ModelsPreviewScreen(scenario = scenario)
                        MihwarTab.MAP -> MapPreviewScreen(scenario = scenario)
                    }
                }

                // 3-Tab Floating Pill Navigation with smooth bottom fade scrim for shorter Android 10/11 screens
                FloatingPillBottomNavWithScrim(
                    selectedTab = selectedTab,
                    onSelectTab = { selectedTab = it },
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }

            if (showCityPicker) {
                CitySelectorSheet(
                    selectedCityId = selectedCityId,
                    onSelectCity = { chosen ->
                        selectedCityId = chosen.id
                        selectedHourIndex = 0
                    },
                    onDismiss = { showCityPicker = false }
                )
            }
        }
    }
}
