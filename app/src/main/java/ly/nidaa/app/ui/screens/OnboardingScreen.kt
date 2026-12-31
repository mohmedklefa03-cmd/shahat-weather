package ly.nidaa.app.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import ly.nidaa.app.alarm.SystemGuardHelper
import ly.nidaa.app.data.cities.LibyaCities
import ly.nidaa.app.data.model.AppSettings
import ly.nidaa.app.data.model.LibyanCity
import ly.nidaa.app.ui.components.GlassCard
import ly.nidaa.app.ui.components.NidaaGeometricLogo
import ly.nidaa.app.ui.theme.NidaaColors
import kotlin.math.roundToInt

/**
 * 3-step quick first-run Onboarding:
 * 1) Choose Libyan city (search or optional GPS)
 * 2) Configure First Fajr Adhan & Friday preference
 * 3) Grant Notifications & Exact Alarms permissions
 */
@Composable
fun OnboardingScreen(
    settings: AppSettings,
    onSelectCity: (LibyanCity) -> Unit,
    onRequestGpsDetect: () -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onFinish: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var step by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var guardStatus by remember { mutableStateOf(SystemGuardHelper.checkStatus(context)) }

    DisposableEffect(lifecycleOwner) {
        val obs = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                guardStatus = SystemGuardHelper.checkStatus(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(obs)
        onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
    }

    val notifPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        guardStatus = SystemGuardHelper.checkStatus(context)
    }

    val filteredCities = remember(searchQuery) { LibyaCities.search(searchQuery) }
    val selectedCity = remember(settings.selectedCityId) { LibyaCities.byId(settings.selectedCityId) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Step progress pills
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            repeat(3) { idx ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(4.dp)
                        .clip(RoundedCornerShape(50))
                        .background(
                            if (idx <= step) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.16f)
                        )
                )
            }
        }

        Spacer(Modifier.height(18.dp))

        when (step) {
            0 -> {
                NidaaGeometricLogo(size = 76.dp, cornerRadius = 22.dp)
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "مرحباً بك في نداء",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "مواقيت الصلاة والأذان لليبيا — أوفلاين 100% بدون إنترنت أو إعلانات",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "مدينتك: ${selectedCity.nameAr}",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    OutlinedButton(
                        onClick = onRequestGpsDetect,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Rounded.MyLocation, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("تحديد تلقائي GPS")
                    }
                }
                Spacer(Modifier.height(8.dp))

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("ابحث عن مدينتك في ليبيا...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(filteredCities.take(40), key = { it.id }) { city ->
                        val active = city.id == settings.selectedCityId
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    if (active) MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
                                    else MaterialTheme.colorScheme.surface.copy(alpha = 0.7f)
                                )
                                .clickable { onSelectCity(city) }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = city.nameAr,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (active) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = city.region.arabicName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (active) {
                                Icon(
                                    Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }

            1 -> {
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "الأذان الأول للفجر والإقامة",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "يُحسب الأذان الأول تلقائياً قبل الفجر المعدّل، مع عرض عدّاد الإقامة بعد كل أذان",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(20.dp))

                GlassCard(accentBorderColor = NidaaColors.FajrFirstTurquoise.copy(alpha = 0.5f)) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "تفعيل الأذان الأول للفجر",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = NidaaColors.FajrFirstTurquoise
                                )
                                Text(
                                    text = "قبل الأذان الثاني بـ ${settings.firstFajrOffsetMinutes} دقيقة",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = settings.firstFajrEnabled,
                                onCheckedChange = { on -> onUpdateSettings { it.copy(firstFajrEnabled = on) } }
                            )
                        }

                        if (settings.firstFajrEnabled) {
                            Slider(
                                value = settings.firstFajrOffsetMinutes.toFloat(),
                                onValueChange = { v ->
                                    onUpdateSettings { it.copy(firstFajrOffsetMinutes = v.roundToInt().coerceIn(5, 60)) }
                                },
                                valueRange = 5f..60f,
                                steps = 54
                            )
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                GlassCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "يوم الجمعة بدون إقامة",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "عرض موعد أذان وخطبة الجمعة فقط بدون عدّاد إقامة",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = settings.skipFridayIqama,
                            onCheckedChange = { on -> onUpdateSettings { it.copy(skipFridayIqama = on) } }
                        )
                    }
                }

                Spacer(Modifier.weight(1f))
            }

            else -> {
                Spacer(Modifier.height(12.dp))
                Icon(
                    imageVector = Icons.Rounded.NotificationsActive,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(56.dp)
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "ضمان دقة الأذان في وقته",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "امنح الإشعارات والمنبهات الدقيقة ليعمل الأذان بموثوقية في الخلفية",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(20.dp))

                GlassCard {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        OnboardingPermissionRow(
                            title = "الإشعارات",
                            subtitle = "لعرض تنبيه الأذان والإقامة",
                            granted = guardStatus.notificationsEnabled,
                            onGrant = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    SystemGuardHelper.openNotificationSettings(context)
                                }
                            }
                        )
                        OnboardingPermissionRow(
                            title = "المنبهات الدقيقة",
                            subtitle = "لإطلاق الأذان في الدقيقة المضبوطة",
                            granted = guardStatus.exactAlarmsAllowed,
                            onGrant = { SystemGuardHelper.openExactAlarmSettings(context) }
                        )
                        OnboardingPermissionRow(
                            title = "استثناء البطارية (موصى به)",
                            subtitle = "لمنع النظام من تأخير الأذان أثناء السكون",
                            granted = guardStatus.batteryOptimizationIgnored,
                            onGrant = { SystemGuardHelper.requestIgnoreBatteryOptimizations(context) }
                        )
                    }
                }

                Spacer(Modifier.weight(1f))
            }
        }

        Spacer(Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (step > 0) {
                TextButton(onClick = { step -= 1 }) { Text("السابق") }
            } else {
                TextButton(onClick = onFinish) { Text("تخطي") }
            }

            Button(
                onClick = {
                    if (step < 2) step += 1 else onFinish()
                },
                contentPadding = PaddingValues(horizontal = 28.dp, vertical = 12.dp)
            ) {
                Text(
                    text = if (step < 2) "التالي" else "ابدأ استخدام نداء",
                    style = MaterialTheme.typography.titleMedium
                )
            }
        }
    }
}

@Composable
private fun OnboardingPermissionRow(
    title: String,
    subtitle: String,
    granted: Boolean,
    onGrant: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.width(8.dp))
        if (granted) {
            Text(
                text = "مفعّل ✓",
                style = MaterialTheme.typography.labelLarge,
                color = NidaaColors.AlertGreen,
                fontWeight = FontWeight.Bold
            )
        } else {
            OutlinedButton(
                onClick = onGrant,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
            ) {
                Text("تفعيل")
            }
        }
    }
}
