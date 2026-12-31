package ly.mihwar.weather.data.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import ly.mihwar.weather.data.model.TempUnit
import ly.mihwar.weather.data.model.UnitFormatter
import ly.mihwar.weather.data.model.WeatherScenario
import ly.mihwar.weather.data.model.WindUnit
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

enum class WeatherMapLayer(
    val id: String,
    val labelAr: String,
    val descriptionAr: String
) {
    SATELLITE_IR(
        id = "satellite_ir",
        labelAr = "الأقمار الصناعية IR",
        descriptionAr = "صور الأشعة تحت الحمراء للسحب فوق ليبيا والمتوسط (RainViewer)"
    ),
    RAIN(
        id = "rain",
        labelAr = "الأمطار",
        descriptionAr = "طبقة الهطول الحية وتوقعات الساعات القادمة"
    ),
    SNOW(
        id = "snow",
        labelAr = "الثلوج",
        descriptionAr = "توقعات التساقط الثلجي ومستوى التجمد فوق الجبل الأخضر"
    ),
    WIND(
        id = "wind",
        labelAr = "الرياح",
        descriptionAr = "حركة الرياح والهبّات القوية على شحات وساحل ليبيا"
    ),
    DUST(
        id = "dust",
        labelAr = "الغبار",
        descriptionAr = "مؤشر الغبار الصحراوي CAMS ورياح القبلي"
    )
}

data class MapTimelineFrame(
    val timestampEpochSec: Long,
    val timeLabelAr: String,
    val tileUrl: String?,
    val metricSummaryAr: String,
    val isLiveTile: Boolean
)

data class RainViewerManifest(
    val host: String,
    val satelliteFrames: List<Pair<Long, String>>,
    val rainFrames: List<Pair<Long, String>>
)

/**
 * 100% Free public RainViewer weather tile manifest client (zero API keys).
 * Supplies live Satellite IR and Precipitation tile frames for Libya & Mediterranean,
 * with graceful fallback to Open-Meteo model timeline frames when offline.
 */
object RainViewerClient {

    private const val MANIFEST_URL = "https://api.rainviewer.com/public/weather-maps.json"
    private val LIBYA_ZONE: ZoneId = ZoneId.of("Africa/Tripoli")
    private val TIME_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm", Locale.US)

    suspend fun fetchManifest(): Result<RainViewerManifest> = withContext(Dispatchers.IO) {
        runCatching {
            val conn = (URL(MANIFEST_URL).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8_000
                readTimeout = 10_000
                setRequestProperty("Accept", "application/json")
                setRequestProperty("User-Agent", "MihwarWeatherLibya/1.0")
            }
            try {
                if (conn.responseCode !in 200..299) {
                    error("RainViewer HTTP ${conn.responseCode}")
                }
                val raw = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                parseManifestJson(raw)
            } finally {
                conn.disconnect()
            }
        }
    }

    internal fun parseManifestJson(rawJson: String): RainViewerManifest {
        val root = JSONObject(rawJson)
        val host = root.optString("host", "https://tilecache.rainviewer.com").trimEnd('/')

        val satList = mutableListOf<Pair<Long, String>>()
        val infraredArr = root.optJSONObject("satellite")?.optJSONArray("infrared")
        if (infraredArr != null) {
            for (i in 0 until infraredArr.length()) {
                val obj = infraredArr.optJSONObject(i) ?: continue
                val ts = obj.optLong("time", 0L)
                val path = obj.optString("path", "")
                if (ts > 0L && path.isNotBlank()) {
                    // Color scheme 0 = classic high-contrast IR grayscale clouds
                    satList += ts to "$host$path/256/{z}/{x}/{y}/0/0_0.png"
                }
            }
        }

        val rainList = mutableListOf<Pair<Long, String>>()
        val radarObj = root.optJSONObject("radar")
        listOf("past", "nowcast").forEach { key ->
            val arr = radarObj?.optJSONArray(key) ?: return@forEach
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val ts = obj.optLong("time", 0L)
                val path = obj.optString("path", "")
                if (ts > 0L && path.isNotBlank()) {
                    // Color scheme 2 = Universal Blue rain/snow palette, smooth=1, snow=1
                    rainList += ts to "$host$path/256/{z}/{x}/{y}/2/1_1.png"
                }
            }
        }

        return RainViewerManifest(
            host = host,
            satelliteFrames = satList.takeLast(8),
            rainFrames = rainList.takeLast(8)
        )
    }

    /**
     * Builds animated timeline frames for any of the 5 map layers, pairing live RainViewer tiles
     * with live Open-Meteo metrics for the selected Libyan city.
     */
    fun buildFramesForLayer(
        layer: WeatherMapLayer,
        manifest: RainViewerManifest?,
        scenario: WeatherScenario,
        tempUnit: TempUnit,
        windUnit: WindUnit
    ): Pair<List<MapTimelineFrame>, String?> {
        val currentPt = scenario.hourlyPoints.firstOrNull()
        val satFallbackTile = manifest?.satelliteFrames?.lastOrNull()?.second

        return when (layer) {
            WeatherMapLayer.SATELLITE_IR -> {
                val sat = manifest?.satelliteFrames.orEmpty()
                if (sat.isNotEmpty()) {
                    val frames = sat.map { (ts, url) ->
                        MapTimelineFrame(
                            timestampEpochSec = ts,
                            timeLabelAr = formatLibyaTime(ts),
                            tileUrl = url,
                            metricSummaryAr = "غطاء السحب ${currentPt?.cloudCoverPct ?: 0}% • ${scenario.city.nameAr} ${
                                currentPt?.let { UnitFormatter.formatTemp(it.tempC, tempUnit) } ?: "—"
                            }",
                            isLiveTile = true
                        )
                    }
                    frames to null
                } else {
                    buildForecastFallbackFrames(layer, scenario, satFallbackTile, tempUnit, windUnit) to
                        "طبقة الأقمار الحية غير متصلة حالياً — عرض التسلسل الزمني للنماذج"
                }
            }

            WeatherMapLayer.RAIN -> {
                val rain = manifest?.rainFrames.orEmpty()
                if (rain.isNotEmpty()) {
                    val frames = rain.map { (ts, url) ->
                        MapTimelineFrame(
                            timestampEpochSec = ts,
                            timeLabelAr = formatLibyaTime(ts),
                            tileUrl = url,
                            metricSummaryAr = "احتمال المطر ${currentPt?.precipProbPct ?: 0}% • ${currentPt?.rainMm ?: 0.0} مم",
                            isLiveTile = true
                        )
                    }
                    frames to null
                } else {
                    buildForecastFallbackFrames(layer, scenario, satFallbackTile, tempUnit, windUnit) to
                        "طبقة الهطول الحية غير متوفرة حالياً — عرض توقعات النماذج العددية"
                }
            }

            WeatherMapLayer.SNOW -> {
                val notice = if (satFallbackTile == null) {
                    "توقعات الثلوج ومستوى التجمد من Open-Meteo (ICON-EU / ECMWF)"
                } else {
                    "طبقة السحب IR مدمجة مع توقعات الثلج والتجمد فوق ${scenario.city.nameAr}"
                }
                buildForecastFallbackFrames(layer, scenario, satFallbackTile, tempUnit, windUnit) to notice
            }

            WeatherMapLayer.WIND -> {
                val notice = "بيانات سرعة وهبّات الرياح الزمنية من نماذج Open-Meteo لـ ${scenario.city.nameAr}"
                buildForecastFallbackFrames(layer, scenario, satFallbackTile, tempUnit, windUnit) to notice
            }

            WeatherMapLayer.DUST -> {
                val notice = "بيانات الغبار الصحراوي والعمق البصري AOD من نموذج CAMS الأوروبي"
                buildForecastFallbackFrames(layer, scenario, satFallbackTile, tempUnit, windUnit) to notice
            }
        }
    }

    private fun buildForecastFallbackFrames(
        layer: WeatherMapLayer,
        scenario: WeatherScenario,
        backdropTile: String?,
        tempUnit: TempUnit,
        windUnit: WindUnit
    ): List<MapTimelineFrame> {
        val nowSec = System.currentTimeMillis() / 1000L
        return scenario.hourlyPoints.mapIndexed { idx, pt ->
            val summary = when (layer) {
                WeatherMapLayer.SATELLITE_IR ->
                    "سحب ${pt.cloudCoverPct}% • ${UnitFormatter.formatTemp(pt.tempC, tempUnit)}"
                WeatherMapLayer.RAIN ->
                    "احتمال ${pt.precipProbPct}% • مطر ${pt.rainMm} مم"
                WeatherMapLayer.SNOW ->
                    "ثلج ${pt.snowfallCm} سم • تجمد ${pt.freezingLevelMeters} م • ${UnitFormatter.formatTemp(pt.tempC, tempUnit)}"
                WeatherMapLayer.WIND ->
                    "رياح ${UnitFormatter.formatWind(pt.windSpeedKmh, windUnit)} • هبّات ${UnitFormatter.formatWind(pt.windGustsKmh, windUnit)} (${pt.windDirAr})"
                WeatherMapLayer.DUST ->
                    "غبار ${pt.dustUgM3} µg/m³ • AOD ${pt.aerosolOpticalDepth} • رؤية ${pt.visibilityKm} كم"
            }
            MapTimelineFrame(
                timestampEpochSec = nowSec + idx * 3L * 3600L,
                timeLabelAr = pt.hourLabel,
                tileUrl = backdropTile,
                metricSummaryAr = summary,
                isLiveTile = backdropTile != null
            )
        }
    }

    private fun formatLibyaTime(epochSec: Long): String {
        return Instant.ofEpochSecond(epochSec).atZone(LIBYA_ZONE).format(TIME_FMT)
    }
}
