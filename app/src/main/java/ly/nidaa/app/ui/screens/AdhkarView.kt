package ly.nidaa.app.ui.screens

import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.TextDecrease
import androidx.compose.material.icons.rounded.TextIncrease
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ly.nidaa.app.data.adhkar.AdhkarData
import ly.nidaa.app.data.model.AdhkarCategory
import ly.nidaa.app.ui.components.GlassCard
import ly.nidaa.app.ui.components.PillBadge
import ly.nidaa.app.ui.theme.NidaaColors
import kotlin.math.roundToInt

/**
 * Full-screen Hisn al-Muslim Daily Adhkar tab with:
 * - Automatic reading progress per dhikr (strictly NO electronic Sebha/Tasbeeh)
 * - Favorites list
 * - Adjustable font size enlargement (0.9x .. 1.6x) for comfortable reading & elders
 */
@Composable
fun AdhkarScreen(
    favoriteIds: Set<String>,
    fontScale: Float,
    onToggleFavorite: (String) -> Unit,
    onChangeFontScale: (Float) -> Unit,
    contentPadding: PaddingValues
) {
    var selectedCategory by remember { mutableStateOf<AdhkarCategory?>(AdhkarCategory.MORNING) }
    var showFavoritesOnly by remember { mutableStateOf(false) }
    val progressCounts = remember { mutableStateMapOf<String, Int>() }

    val items = remember(selectedCategory, showFavoritesOnly, favoriteIds) {
        if (showFavoritesOnly) {
            AdhkarData.all.filter { it.id in favoriteIds }
        } else {
            AdhkarData.byCategory(selectedCategory ?: AdhkarCategory.MORNING)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            top = contentPadding.calculateTopPadding() + 12.dp,
            bottom = contentPadding.calculateBottomPadding() + 104.dp,
            start = 16.dp,
            end = 16.dp
        ),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "الأذكار اليومية",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "حصن المسلم — يعمل أوفلاين بالكامل",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Font enlargement controls for comfortable reading / elders
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { onChangeFontScale((fontScale - 0.1f).coerceIn(0.9f, 1.6f)) }) {
                        Icon(
                            imageVector = Icons.Rounded.TextDecrease,
                            contentDescription = "تصغير الخط",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = "${(fontScale * 100).roundToInt()}%",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    IconButton(onClick = { onChangeFontScale((fontScale + 0.1f).coerceIn(0.9f, 1.6f)) }) {
                        Icon(
                            imageVector = Icons.Rounded.TextIncrease,
                            contentDescription = "تكبير الخط",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    PillBadge(
                        text = "المفضلة (${favoriteIds.size})",
                        active = showFavoritesOnly,
                        onClick = { showFavoritesOnly = !showFavoritesOnly }
                    )
                }
                items(AdhkarCategory.entries) { cat ->
                    PillBadge(
                        text = cat.arabicName,
                        active = !showFavoritesOnly && selectedCategory == cat,
                        onClick = {
                            showFavoritesOnly = false
                            selectedCategory = cat
                        }
                    )
                }
            }
        }

        if (items.isEmpty()) {
            item {
                GlassCard {
                    Text(
                        text = "لا توجد أذكار في المفضلة بعد. اضغط على علامة الحفظ لإضافة أي ذكر.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        } else {
            items(items, key = { it.id }) { dhikr ->
                val done = progressCounts[dhikr.id] ?: 0
                val isCompleted = done >= dhikr.targetCount
                val isFav = dhikr.id in favoriteIds
                val fraction by animateFloatAsState(
                    targetValue = (done.toFloat() / dhikr.targetCount.toFloat()).coerceIn(0f, 1f),
                    label = "dhikrProg"
                )

                GlassCard(
                    highlighted = isCompleted,
                    contentPadding = PaddingValues(16.dp),
                    onClick = {
                        if (done < dhikr.targetCount) {
                            progressCounts[dhikr.id] = done + 1
                        }
                    }
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = dhikr.reference,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (done > 0) {
                                    IconButton(onClick = { progressCounts[dhikr.id] = 0 }) {
                                        Icon(
                                            Icons.Rounded.Refresh,
                                            contentDescription = "إعادة",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                IconButton(onClick = { onToggleFavorite(dhikr.id) }) {
                                    Icon(
                                        imageVector = if (isFav) Icons.Rounded.Bookmark
                                        else Icons.Rounded.BookmarkBorder,
                                        contentDescription = "حفظ في المفضلة",
                                        tint = if (isFav) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        Text(
                            text = dhikr.text,
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontSize = (17f * fontScale).sp,
                                lineHeight = (30f * fontScale).sp
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = dhikr.benefit,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontSize = (13f * fontScale.coerceAtMost(1.25f)).sp
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Spacer(Modifier.height(4.dp))
                        LinearProgressIndicator(
                            progress = { fraction },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(50)),
                            color = if (isCompleted) NidaaColors.AlertGreen else MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isCompleted) "اكتملت القراءة" else "اضغط على البطاقة للتقدم ($done / ${dhikr.targetCount})",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isCompleted) NidaaColors.AlertGreen else MaterialTheme.colorScheme.primary
                            )
                            if (isCompleted) {
                                Icon(
                                    Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = NidaaColors.AlertGreen
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
