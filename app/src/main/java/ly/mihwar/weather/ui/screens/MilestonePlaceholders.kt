package ly.mihwar.weather.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ly.mihwar.weather.data.model.WeatherScenario
import ly.mihwar.weather.ui.components.MihwarTonalSurface
import ly.mihwar.weather.ui.theme.LocalMoodPalette
import ly.mihwar.weather.ui.theme.MihwarColors

/**
 * Preview shell for the Interactive Map tab (MapLibre + OpenStreetMap + forecast tiles in Milestone 3).
 */
@Composable
fun MapPreviewScreen(scenario: WeatherScenario) {
    val moodPalette = LocalMoodPalette.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 126.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "خريطة الطقس التفاعلية",
            style = MaterialTheme.typography.headlineMedium,
            color = MihwarColors.TextPrimary
        )
        Text(
            text = "طبقات الأقمار الصناعية ونماذج التنبؤ لليبيا — ${scenario.city.nameAr}",
            style = MaterialTheme.typography.bodyMedium,
            color = MihwarColors.TextSecondary
        )

        MihwarTonalSurface(expanded = true, cornerRadius = 26.dp) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "الأقمار الصناعية ونماذج التنبؤ لليبيا",
                    style = MaterialTheme.typography.titleMedium,
                    color = moodPalette.accent
                )
                Text(
                    text = "لعدم توفر محطات رادار دوبلر عامة ومفتوحة حالياً داخل ليبيا، يعرض «مِحور» في المرحلة 3 خريطة MapLibre + OpenStreetMap بطبقات الثلوج والأمطار والرياح والغبار والأقمار الصناعية (IR) مع شريط زمني متحرك.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MihwarColors.TextPrimary
                )
            }
        }
    }
}
