package ly.mihwar.weather.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import ly.mihwar.weather.data.cities.LibyanCities
import ly.mihwar.weather.data.model.LibyanCity
import ly.mihwar.weather.ui.theme.LocalMoodPalette
import ly.mihwar.weather.ui.theme.MihwarColors

/**
 * Manual privacy-first Libyan Cities Picker Sheet (NO forced GPS / background location).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CitySelectorSheet(
    selectedCityId: String,
    savedCityIds: List<String> = emptyList(),
    onSelectCity: (LibyanCity) -> Unit,
    onDismiss: () -> Unit
) {
    val moodPalette = LocalMoodPalette.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val orderedCities = if (savedCityIds.isEmpty()) {
        LibyanCities.all
    } else {
        val saved = savedCityIds.mapNotNull { id -> LibyanCities.all.find { it.id == id } }
        val remaining = LibyanCities.all.filter { city -> saved.none { it.id == city.id } }
        saved + remaining
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ColorSheetBg
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
        ) {
            Text(
                text = "اختر مدينتك في ليبيا",
                style = MaterialTheme.typography.headlineMedium,
                color = MihwarColors.TextPrimary
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "اختيار يدوي يحفظ خصوصيتك بالكامل بدون تتبع GPS",
                style = MaterialTheme.typography.bodyMedium,
                color = MihwarColors.TextSecondary
            )
            Spacer(Modifier.height(14.dp))

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 32.dp)
            ) {
                items(orderedCities, key = { it.id }) { city ->
                    val isSelected = city.id == selectedCityId
                    val modelTag = if (city.latitude >= 30.0) "ICON-EU • 6.5 كم" else "ICON-Global"
                    val coastalTag = if (city.isCoastal) " • ساحلي" else ""

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(
                                if (isSelected) MihwarColors.ExpandedCardSurface
                                else MihwarColors.adaptiveCardSurface
                            )
                            .border(
                                BorderStroke(
                                    1.dp,
                                    if (isSelected) moodPalette.accent else MihwarColors.CardBorder
                                ),
                                RoundedCornerShape(18.dp)
                            )
                            .clickable {
                                onSelectCity(city)
                                onDismiss()
                            }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (city.id == "shahat") MihwarColors.ShahatGold
                                        else MihwarColors.SeafoamMint
                                    )
                            )
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = city.nameAr,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MihwarColors.TextPrimary
                                )
                                Text(
                                    text = "${city.regionAr} • ${city.elevationMeters} م$coastalTag • $modelTag",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MihwarColors.TextMuted
                                )
                            }
                        }

                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = moodPalette.accent
                            )
                        }
                    }
                }
            }
        }
    }
}

private val ColorSheetBg = androidx.compose.ui.graphics.Color(0xFF0A121B)
