package ly.mihwar.weather.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import ly.mihwar.weather.MainActivity
import ly.mihwar.weather.R
import ly.mihwar.weather.data.cache.MihwarCacheStore
import ly.mihwar.weather.data.cities.LibyanCities
import ly.mihwar.weather.data.mock.ShahatMockRepository
import ly.mihwar.weather.data.model.MihwarSettings
import ly.mihwar.weather.data.model.UnitFormatter
import ly.mihwar.weather.data.model.WeatherMood
import ly.mihwar.weather.data.model.WeatherScenario

/**
 * Compact High-Contrast Jetpack Glance Home Screen Widget for Mihwar:
 * Displays current Libyan city, monoline condition vector icon, current temp,
 * condition label, feels-like, and daily High / Low — works 100% offline from DataStore cache.
 */
class MihwarGlanceWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val cache = MihwarCacheStore(context.applicationContext)
        val settings = runCatching { cache.getSettings() }.getOrDefault(MihwarSettings())
        val selectedCityId = runCatching { cache.getSelectedCityId() }.getOrDefault(settings.defaultCityId)
        val city = LibyanCities.byId(selectedCityId)
        val scenario = runCatching { cache.loadCachedScenario(city.id) }.getOrNull()
            ?: ShahatMockRepository.scenarioFor(city, WeatherMood.FOG_MIST)

        provideContent {
            MihwarWidgetContent(scenario = scenario, settings = settings)
        }
    }
}

@Composable
private fun MihwarWidgetContent(
    scenario: WeatherScenario,
    settings: MihwarSettings
) {
    val current = scenario.hourlyPoints.firstOrNull()
    val mood = current?.mood ?: scenario.defaultMood
    val tempStr = current?.let { UnitFormatter.formatTemp(it.tempC, settings.tempUnit) } ?: "—"
    val feelsStr = current?.let { UnitFormatter.formatTemp(it.feelsLikeC, settings.tempUnit) } ?: "—"
    val hiStr = UnitFormatter.formatTemp(scenario.hiTempC, settings.tempUnit)
    val loStr = UnitFormatter.formatTemp(scenario.loTempC, settings.tempUnit)
    val conditionAr = current?.conditionAr ?: mood.arabicLabel

    val iconRes = when (mood) {
        WeatherMood.SNOW_FROST -> R.drawable.ic_weather_snow
        WeatherMood.RAIN_STORM -> R.drawable.ic_weather_rain
        WeatherMood.FOG_MIST -> R.drawable.ic_weather_fog
        WeatherMood.DUST_GHIBLI -> R.drawable.ic_weather_dust
        WeatherMood.CLEAR_SUNNY -> R.drawable.ic_weather_clear
    }
    val accentColor = when (mood) {
        WeatherMood.SNOW_FROST -> Color(0xFF7DD3FC)
        WeatherMood.RAIN_STORM -> Color(0xFF56CCF2)
        WeatherMood.FOG_MIST -> Color(0xFF38E2C7)
        WeatherMood.DUST_GHIBLI, WeatherMood.CLEAR_SUNNY -> Color(0xFFF6C276)
    }

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .cornerRadius(24.dp)
            .background(Color(0xFF0B141E))
            .clickable(actionStartActivity<MainActivity>())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Top row: City name + condition vector icon
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = GlanceModifier.defaultWeight()) {
                Text(
                    text = scenario.city.nameAr,
                    style = TextStyle(
                        color = ColorProvider(Color.White),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    maxLines = 1
                )
                Text(
                    text = conditionAr,
                    style = TextStyle(
                        color = ColorProvider(accentColor),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    maxLines = 1
                )
            }

            Image(
                provider = ImageProvider(iconRes),
                contentDescription = conditionAr,
                colorFilter = ColorFilter.tint(ColorProvider(accentColor)),
                modifier = GlanceModifier.size(30.dp)
            )
        }

        Spacer(GlanceModifier.height(8.dp))

        // Bottom row: Hero temperature + Feels-like & Hi/Lo
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.Bottom
        ) {
            Text(
                text = tempStr,
                style = TextStyle(
                    color = ColorProvider(Color.White),
                    fontSize = 36.sp,
                    fontWeight = FontWeight.Bold
                )
            )

            Spacer(GlanceModifier.width(12.dp))

            Column(modifier = GlanceModifier.defaultWeight()) {
                Text(
                    text = "المحسوسة $feelsStr",
                    style = TextStyle(
                        color = ColorProvider(Color(0xFFDBE5F0)),
                        fontSize = 12.sp
                    ),
                    maxLines = 1
                )
                Text(
                    text = "العظمى $hiStr  •  الصغرى $loStr",
                    style = TextStyle(
                        color = ColorProvider(Color(0xFFB0C2D4)),
                        fontSize = 11.sp
                    ),
                    maxLines = 1
                )
            }
        }
    }
}

class MihwarGlanceWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = MihwarGlanceWidget()
}
