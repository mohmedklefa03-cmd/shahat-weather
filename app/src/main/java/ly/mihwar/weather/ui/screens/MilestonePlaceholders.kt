package ly.mihwar.weather.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ly.mihwar.weather.data.model.WeatherScenario
import ly.mihwar.weather.ui.components.MihwarHairline
import ly.mihwar.weather.ui.components.MihwarTonalSurface
import ly.mihwar.weather.ui.theme.LocalMoodPalette
import ly.mihwar.weather.ui.theme.MihwarColors

/**
 * Milestone 1 preview shell for the Models Comparison tab (live Open-Meteo integration in Milestone 2).
 */
@Composable
fun ModelsPreviewScreen(scenario: WeatherScenario) {
    val moodPalette = LocalMoodPalette.current
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 126.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = "مقارنة النماذج العالمية",
                style = MaterialTheme.typography.headlineMedium,
                color = MihwarColors.TextPrimary
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "${scenario.city.nameAr} • توافق النماذج ${scenario.modelAgreementPct}% (معاينة المرحلة 1)",
                style = MaterialTheme.typography.bodyMedium,
                color = MihwarColors.TextSecondary
            )
        }

        item {
            MihwarTonalSurface(cornerRadius = 26.dp, contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp)) {
                Column {
                    scenario.models.forEachIndexed { idx, model ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = model.modelNameAr,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MihwarColors.TextPrimary
                                )
                                Text(
                                    text = "هبّات ${model.windGustKmh} كم/س • هطول ${model.precipMm} مم" +
                                        if (model.snowCm > 0.0) " • ثلج ${model.snowCm} سم" else "",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MihwarColors.TextSecondary
                                )
                            }
                            Text(
                                text = "${model.tempC}°",
                                style = MaterialTheme.typography.displaySmall,
                                color = moodPalette.accent
                            )
                        }
                        if (idx < scenario.models.lastIndex) MihwarHairline()
                    }
                }
            }
        }

        item {
            MihwarTonalSurface(expanded = true, cornerRadius = 24.dp) {
                Text(
                    text = "في المرحلة 2: القوس الشعاعي لتقارب النماذج وأشرطة الهطول الساعي المربوطة حياً ببيانات Open-Meteo (ECMWF + ICON-EU/Global + GFS).",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MihwarColors.TextSecondary
                )
            }
        }
    }
}

/**
 * Milestone 1 preview shell for the Interactive Map tab (MapLibre + OpenStreetMap + forecast tiles in Milestone 3).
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
