package ly.mihwar.weather.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.delay
import ly.mihwar.weather.data.cities.LibyanCities
import ly.mihwar.weather.data.model.LibyanCity
import ly.mihwar.weather.data.model.MihwarSettings
import ly.mihwar.weather.data.model.WeatherScenario
import ly.mihwar.weather.data.remote.MapTimelineFrame
import ly.mihwar.weather.data.remote.RainViewerClient
import ly.mihwar.weather.data.remote.RainViewerManifest
import ly.mihwar.weather.data.remote.WeatherMapLayer
import ly.mihwar.weather.ui.components.MihwarHairline
import ly.mihwar.weather.ui.components.MihwarTonalSurface
import ly.mihwar.weather.ui.theme.LocalMoodPalette
import ly.mihwar.weather.ui.theme.MihwarColors
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.layers.RasterLayer
import org.maplibre.android.style.sources.RasterSource
import org.maplibre.android.style.sources.TileSet

private const val OVERLAY_SOURCE_ID = "mihwar-weather-overlay-src"
private const val OVERLAY_LAYER_ID = "mihwar-weather-overlay-layer"
private const val CITIES_LAYER_ID = "mihwar-libya-cities-dots"

/**
 * Interactive MapLibre Weather Map for Shahat & Libya:
 * - Free/open CARTO Dark Matter / OSM basemap (zero API keys)
 * - 5 functional layer chips (Satellite IR, Rain, Snow, Wind, Dust) using free RainViewer + Open-Meteo feeds
 * - Working Play / Pause animated timeline scrubber
 * - Proper statusBars + displayCutout safe insets
 * - Collapsible info sheet explaining Libya's satellite + numerical model coverage (never blocks the map)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MapScreen(
    scenario: WeatherScenario,
    settings: MihwarSettings,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val moodPalette = LocalMoodPalette.current
    val topSafePadding = WindowInsets.statusBars.union(WindowInsets.displayCutout)
        .asPaddingValues()
        .calculateTopPadding()

    var selectedLayer by remember { mutableStateOf(WeatherMapLayer.SATELLITE_IR) }
    var manifest by remember { mutableStateOf<RainViewerManifest?>(null) }
    var isLoadingManifest by remember { mutableStateOf(true) }
    var reloadNonce by remember { mutableIntStateOf(0) }
    var frameIndex by remember { mutableIntStateOf(0) }
    var isPlaying by remember { mutableStateOf(false) }
    var showInfoSheet by remember { mutableStateOf(false) }
    var mapRef by remember { mutableStateOf<MapLibreMap?>(null) }
    var styleReady by remember { mutableStateOf(false) }

    // Fetch free RainViewer public manifest once or on manual refresh
    LaunchedEffect(reloadNonce) {
        isLoadingManifest = true
        val res = RainViewerClient.fetchManifest()
        manifest = res.getOrNull()
        isLoadingManifest = false
    }

    val (frames, layerNotice) = remember(selectedLayer, manifest, scenario, settings.tempUnit, settings.windUnit) {
        RainViewerClient.buildFramesForLayer(
            layer = selectedLayer,
            manifest = manifest,
            scenario = scenario,
            tempUnit = settings.tempUnit,
            windUnit = settings.windUnit
        )
    }

    // Reset frame index cleanly when switching layers
    LaunchedEffect(selectedLayer, frames.size) {
        frameIndex = if (selectedLayer == WeatherMapLayer.SATELLITE_IR || selectedLayer == WeatherMapLayer.RAIN) {
            (frames.lastIndex).coerceAtLeast(0)
        } else {
            0
        }
    }

    // Play / Pause animation loop
    LaunchedEffect(isPlaying, frames.size) {
        if (!isPlaying || frames.size <= 1) return@LaunchedEffect
        while (isPlaying) {
            delay(if (settings.reducedMotion) 1400L else 950L)
            frameIndex = (frameIndex + 1) % frames.size
        }
    }

    val safeFrameIndex = frameIndex.coerceIn(0, (frames.lastIndex).coerceAtLeast(0))
    val activeFrame: MapTimelineFrame? = frames.getOrNull(safeFrameIndex)

    // Re-center map smoothly when user changes city
    LaunchedEffect(scenario.city.id, mapRef) {
        mapRef?.animateCamera(
            CameraUpdateFactory.newCameraPosition(
                CameraPosition.Builder()
                    .target(LatLng(scenario.city.latitude, scenario.city.longitude))
                    .zoom(7.2)
                    .build()
            ),
            650
        )
    }

    // Dynamically update MapLibre raster weather overlay whenever tile URL or layer changes
    LaunchedEffect(activeFrame?.tileUrl, selectedLayer, styleReady, mapRef) {
        val map = mapRef ?: return@LaunchedEffect
        if (!styleReady) return@LaunchedEffect
        val tileUrl = activeFrame?.tileUrl
        val opacity = when (selectedLayer) {
            WeatherMapLayer.SATELLITE_IR -> 0.72f
            WeatherMapLayer.RAIN -> 0.74f
            WeatherMapLayer.SNOW -> 0.42f
            WeatherMapLayer.WIND -> 0.35f
            WeatherMapLayer.DUST -> 0.38f
        }
        map.getStyle { style ->
            applyWeatherOverlay(style, tileUrl, opacity)
        }
    }

    // Initialize MapLibre once safely before creating MapView
    val mapView = remember(context) {
        MapLibre.getInstance(context.applicationContext)
        MapView(context).apply {
            onCreate(null)
        }
    }

    DisposableEffect(lifecycleOwner, mapView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> mapView.onStart()
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                Lifecycle.Event.ON_STOP -> mapView.onStop()
                Lifecycle.Event.ON_DESTROY -> mapView.onDestroy()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        mapView.onStart()
        mapView.onResume()
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            mapView.onPause()
            mapView.onStop()
            mapView.onDestroy()
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        // 1) Full-bleed interactive MapLibre Canvas
        AndroidView(
            factory = {
                mapView.getMapAsync { map ->
                    map.uiSettings.isLogoEnabled = false
                    map.uiSettings.isAttributionEnabled = false
                    map.uiSettings.isCompassEnabled = false
                    map.uiSettings.isTiltGesturesEnabled = false

                    val styleJson = buildDarkLibyaStyleJson(selectedCity = scenario.city)
                    map.setStyle(Style.Builder().fromJson(styleJson)) { style ->
                        styleReady = true
                        applyWeatherOverlay(style, activeFrame?.tileUrl, 0.72f)
                    }
                    map.cameraPosition = CameraPosition.Builder()
                        .target(LatLng(scenario.city.latitude, scenario.city.longitude))
                        .zoom(7.2)
                        .build()
                    mapRef = map
                }
                mapView
            },
            modifier = Modifier.fillMaxSize()
        )

        // Subtle top gradient scrim so floating title & chips stay crystal-clear over bright clouds
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(topSafePadding + 148.dp)
                .align(Alignment.TopCenter)
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to Color(0xE6070D14),
                            0.65f to Color(0xA8070D14),
                            1.0f to Color.Transparent
                        )
                    )
                )
        )

        // 2) Floating Top Controls with Strict Safe Insets (Status Bar + Cutout + 14dp breathing space)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .padding(top = topSafePadding + 14.dp, start = 16.dp, end = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "خريطة الطقس",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MihwarColors.TextPrimary
                    )
                    Text(
                        text = "${scenario.city.nameAr} • ${selectedLayer.labelAr}",
                        style = MaterialTheme.typography.labelMedium,
                        color = moodPalette.accent
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isLoadingManifest) {
                        CircularProgressIndicator(
                            modifier = Modifier
                                .padding(horizontal = 6.dp)
                                .size(18.dp),
                            strokeWidth = 2.dp,
                            color = moodPalette.accent
                        )
                    } else {
                        MapCircleActionButton(
                            icon = Icons.Rounded.Refresh,
                            contentDescription = "تحديث الطبقة",
                            onClick = { reloadNonce++ }
                        )
                    }

                    MapCircleActionButton(
                        icon = Icons.Rounded.MyLocation,
                        contentDescription = "العودة إلى ${scenario.city.nameAr}",
                        onClick = {
                            mapRef?.animateCamera(
                                CameraUpdateFactory.newCameraPosition(
                                    CameraPosition.Builder()
                                        .target(LatLng(scenario.city.latitude, scenario.city.longitude))
                                        .zoom(7.5)
                                        .build()
                                ),
                                600
                            )
                        }
                    )

                    MapCircleActionButton(
                        icon = Icons.Rounded.Info,
                        contentDescription = "معلومات التغطية والخريطة",
                        tint = MihwarColors.ShahatGold,
                        onClick = { showInfoSheet = true }
                    )
                }
            }

            // 5 Functional Layer Selector Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                WeatherMapLayer.entries.forEach { layer ->
                    val active = layer == selectedLayer
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(
                                if (active) moodPalette.accent
                                else Color(0xD90B141E)
                            )
                            .clickable {
                                selectedLayer = layer
                                isPlaying = false
                            }
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = layer.labelAr,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            color = if (active) moodPalette.onAccent else MihwarColors.TextSecondary,
                            maxLines = 1
                        )
                    }
                }
            }

            // Compact non-blocking fallback / layer note chip when applicable
            if (layerNotice != null) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xCC0B141E))
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = layerNotice,
                        style = MaterialTheme.typography.labelSmall,
                        color = MihwarColors.TextSecondary
                    )
                }
            }
        }

        // 3) Floating Play / Pause Animated Timeline Scrubber sitting cleanly above Bottom Pill Nav
        if (frames.isNotEmpty() && activeFrame != null) {
            MihwarTonalSurface(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(start = 16.dp, end = 16.dp, bottom = 92.dp),
                cornerRadius = 24.dp,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (activeFrame.isLiveTile) MihwarColors.SeafoamMint
                                        else MihwarColors.ShahatGold
                                    )
                            )
                            Text(
                                text = activeFrame.metricSummaryAr,
                                style = MaterialTheme.typography.labelMedium,
                                color = MihwarColors.TextPrimary,
                                maxLines = 1
                            )
                        }

                        Text(
                            text = activeFrame.timeLabelAr,
                            style = MaterialTheme.typography.labelLarge,
                            color = moodPalette.accent
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(moodPalette.accent)
                                .clickable { isPlaying = !isPlaying },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (isPlaying) "إيقاف" else "تشغيل",
                                tint = moodPalette.onAccent,
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        Slider(
                            value = safeFrameIndex.toFloat(),
                            onValueChange = { v ->
                                isPlaying = false
                                frameIndex = v.toInt().coerceIn(0, frames.lastIndex)
                            },
                            valueRange = 0f..(frames.lastIndex.coerceAtLeast(1)).toFloat(),
                            steps = (frames.size - 2).coerceAtLeast(0),
                            colors = SliderDefaults.colors(
                                thumbColor = moodPalette.accent,
                                activeTrackColor = moodPalette.accent,
                                inactiveTrackColor = Color(0x33FFFFFF)
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }

    // Collapsible Info Sheet explaining Libya's satellite + numerical model layers (never blocks the map)
    if (showInfoSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showInfoSheet = false },
            sheetState = sheetState,
            containerColor = Color(0xFF0A141E),
            dragHandle = null
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 22.dp, vertical = 22.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .width(38.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color(0x33FFFFFF))
                )
                Text(
                    text = "تغطية الخريطة الجوية في ليبيا",
                    style = MaterialTheme.typography.titleLarge,
                    color = MihwarColors.TextPrimary
                )
                Text(
                    text = "نظراً لعدم توفر محطات رادار دوبلر أرضية عامة ومفتوحة داخل ليبيا حالياً، يعتمد مِحور على صور الأقمار الصناعية بالأشعة تحت الحمراء (RainViewer IR) مدمجة مع مخرجات النماذج العددية عالية الدقة (ECMWF وICON-EU وCAMS) لمتابعة السحب والمنخفضات والثلوج والغبار الصحراوي بدقة عالية فوق شحات والجبل الأخضر وكامل ليبيا.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MihwarColors.TextSecondary
                )
                MihwarHairline()
                Text(
                    text = "المصادر المفتوحة: خرائط OpenStreetMap / CARTO Dark • طبقات RainViewer Public API • توقعات Open-Meteo (ECMWF / ICON-EU / GFS / CAMS) بترخيص CC BY 4.0.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MihwarColors.TextMuted
                )
                Spacer(Modifier.height(6.dp))
            }
        }
    }
}

@Composable
private fun MapCircleActionButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    tint: Color = MihwarColors.TextPrimary,
    onClick: () -> Unit
) {
    IconButton(
        onClick = onClick,
        modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(Color(0xCC0B141E))
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(19.dp)
        )
    }
}

private fun applyWeatherOverlay(style: Style, tileUrl: String?, opacity: Float) {
    runCatching {
        if (style.getLayer(OVERLAY_LAYER_ID) != null) {
            style.removeLayer(OVERLAY_LAYER_ID)
        }
        if (style.getSource(OVERLAY_SOURCE_ID) != null) {
            style.removeSource(OVERLAY_SOURCE_ID)
        }
        if (!tileUrl.isNullOrBlank()) {
            val tileSet = TileSet("2.2.0", tileUrl)
            tileSet.minZoom = 0f
            tileSet.maxZoom = 12f
            val src = RasterSource(OVERLAY_SOURCE_ID, tileSet, 256)
            style.addSource(src)
            val layer = RasterLayer(OVERLAY_LAYER_ID, OVERLAY_SOURCE_ID)
                .withProperties(PropertyFactory.rasterOpacity(opacity))
            if (style.getLayer(CITIES_LAYER_ID) != null) {
                style.addLayerBelow(layer, CITIES_LAYER_ID)
            } else {
                style.addLayer(layer)
            }
        }
    }
}

/**
 * Self-contained free/open MapLibre dark basemap JSON using CARTO Dark Matter raster tiles
 * (no API key required) plus glowing GeoJSON markers for Shahat and all 12 Libyan cities.
 */
private fun buildDarkLibyaStyleJson(selectedCity: LibyanCity): String {
    val features = LibyanCities.all.joinToString(",") { city ->
        val isHighlighted = city.id == selectedCity.id || city.id == "shahat"
        """
        {
          "type": "Feature",
          "properties": {
            "name": "${city.nameAr}",
            "highlight": ${if (isHighlighted) 1 else 0}
          },
          "geometry": {
            "type": "Point",
            "coordinates": [${city.longitude}, ${city.latitude}]
          }
        }
        """.trimIndent()
    }

    return """
    {
      "version": 8,
      "name": "Mihwar Dark Libya",
      "sources": {
        "carto-dark": {
          "type": "raster",
          "tiles": [
            "https://a.basemaps.cartocdn.com/dark_all/{z}/{x}/{y}.png",
            "https://b.basemaps.cartocdn.com/dark_all/{z}/{x}/{y}.png",
            "https://c.basemaps.cartocdn.com/dark_all/{z}/{x}/{y}.png"
          ],
          "tileSize": 256,
          "maxzoom": 18
        },
        "libya-cities": {
          "type": "geojson",
          "data": {
            "type": "FeatureCollection",
            "features": [$features]
          }
        }
      },
      "layers": [
        {
          "id": "bg-water",
          "type": "background",
          "paint": {
            "background-color": "#070D14"
          }
        },
        {
          "id": "carto-basemap",
          "type": "raster",
          "source": "carto-dark",
          "paint": {
            "raster-opacity": 0.96
          }
        },
        {
          "id": "$CITIES_LAYER_ID",
          "type": "circle",
          "source": "libya-cities",
          "paint": {
            "circle-radius": ["case", ["==", ["get", "highlight"], 1], 7, 4.5],
            "circle-color": ["case", ["==", ["get", "highlight"], 1], "#F5B971", "#7FD6C2"],
            "circle-stroke-width": 2,
            "circle-stroke-color": "#070D14"
          }
        }
      ]
    }
    """.trimIndent()
}
