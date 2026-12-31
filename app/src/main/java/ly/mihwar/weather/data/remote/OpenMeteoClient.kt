package ly.mihwar.weather.data.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import ly.mihwar.weather.data.engine.ArabicWeatherBriefGenerator
import ly.mihwar.weather.data.engine.ModelAgreementCalculator
import ly.mihwar.weather.data.model.DailyForecastItem
import ly.mihwar.weather.data.model.HourlyPrecipBar
import ly.mihwar.weather.data.model.HourlyWeatherPoint
import ly.mihwar.weather.data.model.LibyanCity
import ly.mihwar.weather.data.model.ModelSnapshot
import ly.mihwar.weather.data.model.WeatherMood
import ly.mihwar.weather.data.model.WeatherScenario
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.floor
import kotlin.math.roundToInt

/**
 * 100% Free-Tier Parallel Open-Meteo Client:
 * - ECMWF (`ecmwf_ifs025`)
 * - DWD ICON (`icon_eu` automatically for latitude >= 30°N including Shahat, `icon_global` for south)
 * - NOAA GFS (`gfs_seamless`)
 * - CAMS Air Quality API (`dust`, `pm10`, `pm2_5`, `aerosol_optical_depth`)
 * - Open-Meteo Marine API (`wave_height`) for coastal Libyan cities
 * Attribution: CC BY 4.0 (Open-Meteo, ECMWF, DWD, NOAA, CAMS).
 */
object OpenMeteoClient {

    private val LIBYA_ZONE: ZoneId = ZoneId.of("Africa/Tripoli")

    private const val FORECAST_BASE = "https://api.open-meteo.com/v1/forecast"
    private const val AIR_QUALITY_BASE = "https://air-quality-api.open-meteo.com/v1/air-quality"
    private const val MARINE_BASE = "https://marine-api.open-meteo.com/v1/marine"

    private const val HOURLY_VARS =
        "temperature_2m,apparent_temperature,precipitation_probability,precipitation,rain," +
            "snowfall,snow_depth,weather_code,surface_pressure,cloud_cover,visibility," +
            "wind_speed_10m,wind_gusts_10m,wind_direction_10m,relative_humidity_2m," +
            "dew_point_2m,uv_index,freezing_level_height"

    private const val DAILY_VARS =
        "weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max," +
            "precipitation_sum,snowfall_sum,sunrise,sunset,uv_index_max"

    suspend fun fetchLiveScenario(city: LibyanCity): WeatherScenario = coroutineScope {
        val lat = String.format(Locale.US, "%.4f", city.latitude)
        val lon = String.format(Locale.US, "%.4f", city.longitude)
        val iconModel = city.preferredIconModel

        val ecmwfUrl = "$FORECAST_BASE?latitude=$lat&longitude=$lon&models=ecmwf_ifs025" +
            "&hourly=$HOURLY_VARS&daily=$DAILY_VARS&timezone=Africa%2FTripoli&forecast_days=7"
        val iconUrl = "$FORECAST_BASE?latitude=$lat&longitude=$lon&models=$iconModel" +
            "&hourly=$HOURLY_VARS&daily=$DAILY_VARS&timezone=Africa%2FTripoli&forecast_days=7"
        val gfsUrl = "$FORECAST_BASE?latitude=$lat&longitude=$lon&models=gfs_seamless" +
            "&hourly=$HOURLY_VARS&daily=$DAILY_VARS&timezone=Africa%2FTripoli&forecast_days=7"
        val camsUrl = "$AIR_QUALITY_BASE?latitude=$lat&longitude=$lon" +
            "&hourly=dust,pm10,pm2_5,aerosol_optical_depth&timezone=Africa%2FTripoli&forecast_days=3"
        val marineUrl = "$MARINE_BASE?latitude=$lat&longitude=$lon" +
            "&hourly=wave_height&timezone=Africa%2FTripoli&forecast_days=3"

        // Fetch all 3 global weather models + CAMS + optional Marine strictly in parallel
        val ecmwfDef = async(Dispatchers.IO) { fetchJsonOrNull(ecmwfUrl) }
        val iconDef = async(Dispatchers.IO) { fetchJsonOrNull(iconUrl) }
        val gfsDef = async(Dispatchers.IO) { fetchJsonOrNull(gfsUrl) }
        val camsDef = async(Dispatchers.IO) { fetchJsonOrNull(camsUrl) }
        val marineDef = async(Dispatchers.IO) {
            if (city.isCoastal) fetchJsonOrNull(marineUrl) else null
        }

        val ecmwfJson = ecmwfDef.await()
        val iconJson = iconDef.await()
        val gfsJson = gfsDef.await()
        val camsJson = camsDef.await()
        val marineJson = marineDef.await()

        require(ecmwfJson != null || iconJson != null || gfsJson != null) {
            "تعذّر الاتصال بخوادم Open-Meteo"
        }

        parseCombinedScenario(
            city = city,
            ecmwfJson = ecmwfJson,
            iconJson = iconJson,
            gfsJson = gfsJson,
            camsJson = camsJson,
            marineJson = marineJson,
            nowLibya = LocalDateTime.now(LIBYA_ZONE),
            fetchedAtMs = System.currentTimeMillis()
        )
    }

    /**
     * Pure parser exposed for unit testing Open-Meteo + CAMS + Marine fusion without network I/O.
     */
    fun parseCombinedScenario(
        city: LibyanCity,
        ecmwfJson: JSONObject?,
        iconJson: JSONObject?,
        gfsJson: JSONObject?,
        camsJson: JSONObject?,
        marineJson: JSONObject?,
        nowLibya: LocalDateTime,
        fetchedAtMs: Long
    ): WeatherScenario {
        // Primary ordering: ICON-EU for northern Libya (~6.5 km precision) backed by ECMWF & GFS
        val orderedForecasts = if (city.latitude >= 30.0) {
            listOfNotNull(iconJson, ecmwfJson, gfsJson)
        } else {
            listOfNotNull(ecmwfJson, iconJson, gfsJson)
        }
        val primary = orderedForecasts.first()
        val hourlyPrimary = primary.getJSONObject("hourly")
        val timeArr = hourlyPrimary.getJSONArray("time")

        // Find index matching current Libya hour
        val currentHourPrefix = nowLibya.format(DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH", Locale.US))
        var startIdx = 0
        for (i in 0 until timeArr.length()) {
            if (timeArr.optString(i).startsWith(currentHourPrefix)) {
                startIdx = i
                break
            }
        }

        val camsHourly = camsJson?.optJSONObject("hourly")
        val marineHourly = marineJson?.optJSONObject("hourly")

        // Build 8 scrubbed timeline points spanning next 21 hours (every 3h: الآن, +3h, +6h ... +21h)
        val scrubberIndices = (0 until 8).map { step -> (startIdx + step * 3).coerceAtMost(timeArr.length() - 1) }

        val hourlyPoints = scrubberIndices.mapIndexed { step, idx ->
            val iso = timeArr.optString(idx)
            val label = if (step == 0) "الآن" else iso.substringAfter('T', "00:00").take(5)

            val temp = blendDouble(orderedForecasts, "temperature_2m", idx) ?: 15.0
            val feels = blendDouble(orderedForecasts, "apparent_temperature", idx) ?: temp
            val precipProb = (blendDouble(orderedForecasts, "precipitation_probability", idx) ?: 0.0)
                .roundToInt().coerceIn(0, 100)
            val rain = round1(blendDouble(orderedForecasts, "rain", idx)
                ?: blendDouble(orderedForecasts, "precipitation", idx) ?: 0.0)
            val snow = round1(blendDouble(orderedForecasts, "snowfall", idx) ?: 0.0)
            val snowDepthCm = round1((blendDouble(orderedForecasts, "snow_depth", idx) ?: 0.0) * 100.0)
            val freezingLevel = (blendDouble(orderedForecasts, "freezing_level_height", idx) ?: 2200.0)
                .roundToInt().coerceAtLeast(0)
            val wind = (blendDouble(orderedForecasts, "wind_speed_10m", idx) ?: 12.0).roundToInt()
            val gusts = (blendDouble(orderedForecasts, "wind_gusts_10m", idx) ?: (wind * 1.35)).roundToInt()
            val windDeg = blendDouble(orderedForecasts, "wind_direction_10m", idx) ?: 0.0
            val hum = (blendDouble(orderedForecasts, "relative_humidity_2m", idx) ?: 60.0)
                .roundToInt().coerceIn(0, 100)
            val dew = (blendDouble(orderedForecasts, "dew_point_2m", idx) ?: (temp - 5.0)).roundToInt()
            val pressure = (blendDouble(orderedForecasts, "surface_pressure", idx) ?: 1015.0).roundToInt()
            val visMeters = blendDouble(orderedForecasts, "visibility", idx) ?: 15000.0
            val visKm = round1((visMeters / 1000.0).coerceIn(0.1, 25.0))
            val clouds = (blendDouble(orderedForecasts, "cloud_cover", idx) ?: 30.0)
                .roundToInt().coerceIn(0, 100)
            val uv = (blendDouble(orderedForecasts, "uv_index", idx) ?: 0.0).roundToInt().coerceIn(0, 12)
            val wmo = (firstNonNullDouble(orderedForecasts, "weather_code", idx) ?: 0.0).roundToInt()

            val dust = (camsHourly?.optDoubleAt("dust", idx) ?: 18.0).roundToInt().coerceAtLeast(0)
            val pm10 = (camsHourly?.optDoubleAt("pm10", idx) ?: 22.0).roundToInt().coerceAtLeast(0)
            val pm25 = (camsHourly?.optDoubleAt("pm2_5", idx) ?: 9.0).roundToInt().coerceAtLeast(0)
            val aod = round2(camsHourly?.optDoubleAt("aerosol_optical_depth", idx) ?: 0.12)
            val wave = if (city.isCoastal) {
                marineHourly?.optDoubleAt("wave_height", idx)?.let { round1(it) }
            } else null

            val mood = classifyMood(wmo, temp, snow, rain, visKm, dust, aod)
            val conditionAr = conditionArabicFor(wmo, mood, snow, rain, visKm, dust)

            HourlyWeatherPoint(
                hourLabel = label,
                mood = mood,
                tempC = temp.roundToInt(),
                feelsLikeC = feels.roundToInt(),
                conditionAr = conditionAr,
                precipProbPct = precipProb,
                rainMm = rain,
                snowfallCm = snow,
                snowDepthCm = snowDepthCm,
                freezingLevelMeters = freezingLevel,
                windSpeedKmh = wind,
                windGustsKmh = gusts,
                windDirAr = compassArabic(windDeg),
                humidityPct = hum,
                dewPointC = dew,
                pressureHpa = pressure,
                visibilityKm = visKm,
                cloudCoverPct = clouds,
                uvIndex = uv,
                dustUgM3 = dust,
                pm10UgM3 = pm10,
                pm25UgM3 = pm25,
                aerosolOpticalDepth = aod,
                coastalWaveMeters = wave
            )
        }

        // Build 12 hourly precip/snow probability bars (next 24h in 2h steps) for Models Screen
        val precipBars = (0 until 12).map { step ->
            val idx = (startIdx + step * 2).coerceAtMost(timeArr.length() - 1)
            val lbl = if (step == 0) "الآن" else timeArr.optString(idx).substringAfter('T', "00:00").take(2)
            HourlyPrecipBar(
                hourLabel = lbl,
                precipProbPct = (blendDouble(orderedForecasts, "precipitation_probability", idx) ?: 0.0)
                    .roundToInt().coerceIn(0, 100),
                rainMm = round1(blendDouble(orderedForecasts, "rain", idx)
                    ?: blendDouble(orderedForecasts, "precipitation", idx) ?: 0.0),
                snowCm = round1(blendDouble(orderedForecasts, "snowfall", idx) ?: 0.0)
            )
        }

        // Build side-by-side snapshots for the 3 core global models
        val models = listOf(
            extractModelSnapshot("ECMWF الأوروبي", "ecmwf_ifs025", ecmwfJson, startIdx),
            extractModelSnapshot(city.preferredIconLabelAr, city.preferredIconModel, iconJson, startIdx),
            extractModelSnapshot("GFS الأمريكي", "gfs_seamless", gfsJson, startIdx)
        )
        val agreement = ModelAgreementCalculator.compute(models)

        // Build 7-day outlook from ECMWF/primary daily arrays
        val dailyPrimary = (ecmwfJson ?: primary).optJSONObject("daily")
            ?: primary.getJSONObject("daily")
        val dailyTimes = dailyPrimary.optJSONArray("time") ?: JSONArray()
        val dailyOutlook = (0 until minOf(7, dailyTimes.length())).map { d ->
            val dateStr = dailyTimes.optString(d)
            val date = runCatching { LocalDate.parse(dateStr) }.getOrDefault(nowLibya.toLocalDate().plusDays(d.toLong()))
            val wmo = (dailyPrimary.optDoubleAt("weather_code", d) ?: 0.0).roundToInt()
            val minT = (dailyPrimary.optDoubleAt("temperature_2m_min", d) ?: 10.0).roundToInt()
            val maxT = (dailyPrimary.optDoubleAt("temperature_2m_max", d) ?: 18.0).roundToInt()
            val pProb = (dailyPrimary.optDoubleAt("precipitation_probability_max", d)
                ?: gfsJson?.optJSONObject("daily")?.optDoubleAt("precipitation_probability_max", d)
                ?: 0.0).roundToInt().coerceIn(0, 100)
            val snowSum = dailyPrimary.optDoubleAt("snowfall_sum", d) ?: 0.0
            val rainSum = dailyPrimary.optDoubleAt("precipitation_sum", d) ?: 0.0
            val dayMood = classifyMood(wmo, minT.toDouble(), snowSum, rainSum, 12.0, 20, 0.15)
            DailyForecastItem(
                dayNameAr = if (d == 0) "اليوم" else arabicDayOfWeek(date.dayOfWeek),
                mood = dayMood,
                precipProbPct = pProb,
                isSnow = snowSum > 0.2 || dayMood == WeatherMood.SNOW_FROST,
                minTempC = minT,
                maxTempC = maxT
            )
        }

        val todayHi = dailyOutlook.firstOrNull()?.maxTempC ?: hourlyPoints.maxOf { it.tempC }
        val todayLo = dailyOutlook.firstOrNull()?.minTempC ?: hourlyPoints.minOf { it.tempC }
        val sunrise = dailyPrimary.optJSONArray("sunrise")?.optString(0)?.substringAfter('T', "07:00")?.take(5) ?: "07:15"
        val sunset = dailyPrimary.optJSONArray("sunset")?.optString(0)?.substringAfter('T', "18:00")?.take(5) ?: "18:05"

        val nowPoint = hourlyPoints.first()
        val hazardBadge = buildHazardBadge(city, nowPoint, hourlyPoints)
        val briefs = ArabicWeatherBriefGenerator.generate(
            city = city,
            hourly = hourlyPoints,
            daily = dailyOutlook,
            agreementPct = agreement.confidencePct
        )

        return WeatherScenario(
            city = city,
            defaultMood = nowPoint.mood,
            hiTempC = todayHi,
            loTempC = todayLo,
            modelAgreementPct = agreement.confidencePct,
            modelSpreadTempC = agreement.tempSpreadC,
            modelAgreementVerdictAr = agreement.verdictAr,
            hazardBadgeAr = hazardBadge,
            aiBriefs = briefs,
            sunriseTime = sunrise,
            sunsetTime = sunset,
            moonPhaseAr = moonPhaseArabic(nowLibya.toLocalDate()),
            hourlyPoints = hourlyPoints,
            dailyOutlook = dailyOutlook,
            models = models,
            hourlyPrecipBars = precipBars,
            fetchedAtEpochMs = fetchedAtMs,
            isFromCache = false
        )
    }

    private fun extractModelSnapshot(
        nameAr: String,
        code: String,
        root: JSONObject?,
        startIdx: Int
    ): ModelSnapshot {
        if (root == null) {
            return ModelSnapshot(nameAr, code, 0, available = false)
        }
        val hourly = root.optJSONObject("hourly")
        val daily = root.optJSONObject("daily")
        val temp = (hourly?.optDoubleAt("temperature_2m", startIdx) ?: 15.0).roundToInt()
        val feels = (hourly?.optDoubleAt("apparent_temperature", startIdx) ?: temp.toDouble()).roundToInt()
        val wind = (hourly?.optDoubleAt("wind_speed_10m", startIdx) ?: 12.0).roundToInt()
        val prob = (hourly?.optDoubleAt("precipitation_probability", startIdx)
            ?: daily?.optDoubleAt("precipitation_probability_max", 0)
            ?: 0.0).roundToInt().coerceIn(0, 100)

        // 24h precipitation & snowfall totals from hourly slice (fallback to daily sum)
        var rain24 = 0.0
        var snow24 = 0.0
        var peakGust = (hourly?.optDoubleAt("wind_gusts_10m", startIdx) ?: (wind * 1.3))
        if (hourly != null) {
            for (i in startIdx until (startIdx + 24)) {
                rain24 += (hourly.optDoubleAt("precipitation", i) ?: 0.0)
                snow24 += (hourly.optDoubleAt("snowfall", i) ?: 0.0)
                val g = hourly.optDoubleAt("wind_gusts_10m", i) ?: 0.0
                if (g > peakGust) peakGust = g
            }
        }
        if (rain24 == 0.0) rain24 = daily?.optDoubleAt("precipitation_sum", 0) ?: 0.0
        if (snow24 == 0.0) snow24 = daily?.optDoubleAt("snowfall_sum", 0) ?: 0.0

        return ModelSnapshot(
            modelNameAr = nameAr,
            modelCode = code,
            tempC = temp,
            feelsLikeC = feels,
            precipProbPct = prob,
            precipMm = round1(rain24),
            snowCm = round1(snow24),
            windSpeedKmh = wind,
            windGustKmh = peakGust.roundToInt(),
            available = true
        )
    }

    private fun buildHazardBadge(
        city: LibyanCity,
        now: HourlyWeatherPoint,
        nextHours: List<HourlyWeatherPoint>
    ): String? {
        val minT = nextHours.minOf { it.tempC }
        val maxSnow = nextHours.maxOf { it.snowfallCm }
        val maxGust = nextHours.maxOf { it.windGustsKmh }
        val maxDust = nextHours.maxOf { it.dustUgM3 }
        val minVis = nextHours.minOf { it.visibilityKm }
        return when {
            maxSnow > 0.3 || minT <= 1 -> "تنبيه صقيع وثلوج — مرتفعات ${city.nameAr}"
            maxDust >= 220 || now.aerosolOpticalDepth >= 0.75 -> "موجة قبلي وغبار CAMS مرتفع"
            now.rainMm >= 5.0 || maxGust >= 55 -> "أمطار نشطة وهبّات $maxGust كم/س"
            minVis <= 0.8 -> "ضباب كثيف — رؤية ${(minVis * 1000).roundToInt()} م"
            else -> null
        }
    }

    fun classifyMood(
        wmo: Int,
        tempC: Double,
        snowCm: Double,
        rainMm: Double,
        visKm: Double,
        dustUgM3: Int,
        aod: Double
    ): WeatherMood = when {
        snowCm > 0.1 || wmo in listOf(71, 73, 75, 77, 85, 86) || (tempC <= 1.0 && rainMm > 0.2) ->
            WeatherMood.SNOW_FROST
        wmo in listOf(51, 53, 55, 56, 57, 61, 63, 65, 66, 67, 80, 81, 82, 95, 96, 99) || rainMm >= 0.8 ->
            WeatherMood.RAIN_STORM
        dustUgM3 >= 200 || aod >= 0.70 ->
            WeatherMood.DUST_GHIBLI
        wmo in listOf(45, 48) || visKm <= 1.5 ->
            WeatherMood.FOG_MIST
        else ->
            WeatherMood.CLEAR_SUNNY
    }

    private fun conditionArabicFor(
        wmo: Int,
        mood: WeatherMood,
        snowCm: Double,
        rainMm: Double,
        visKm: Double,
        dustUgM3: Int
    ): String = when (mood) {
        WeatherMood.SNOW_FROST -> if (snowCm >= 1.5) "تساقط ثلوج متوسطة" else "زخات ثلجية وصقيع"
        WeatherMood.RAIN_STORM -> when {
            wmo in listOf(95, 96, 99) -> "عواصف رعدية وأمطار"
            rainMm >= 5.0 || wmo in listOf(65, 82) -> "أمطار غزيرة"
            else -> "زخات مطرية متفرقة"
        }
        WeatherMood.DUST_GHIBLI -> if (dustUgM3 >= 350) "رياح قبليّة وغبار كثيف" else "عوالق ترابية وغبار"
        WeatherMood.FOG_MIST -> if (visKm <= 0.6) "ضباب جبلي كثيف" else "شبورة وضباب خفيف"
        WeatherMood.CLEAR_SUNNY -> when (wmo) {
            0 -> "سماء صافية"
            1 -> "صحو غالباً"
            2 -> "غائم جزئياً"
            3 -> "سماء غائمة"
            else -> "أجواء مستقرة"
        }
    }

    private fun compassArabic(deg: Double): String {
        val dirs = listOf("شمالي", "شمالي شرقي", "شرقي", "جنوبي شرقي", "جنوبي", "جنوبي غربي", "غربي", "شمالي غربي")
        val idx = (((deg % 360.0) + 360.0) % 360.0 / 45.0).roundToInt() % 8
        return dirs[idx]
    }

    private fun arabicDayOfWeek(dow: DayOfWeek): String = when (dow) {
        DayOfWeek.SATURDAY -> "السبت"
        DayOfWeek.SUNDAY -> "الأحد"
        DayOfWeek.MONDAY -> "الإثنين"
        DayOfWeek.TUESDAY -> "الثلاثاء"
        DayOfWeek.WEDNESDAY -> "الأربعاء"
        DayOfWeek.THURSDAY -> "الخميس"
        DayOfWeek.FRIDAY -> "الجمعة"
    }

    private fun moonPhaseArabic(date: LocalDate): String {
        var y = date.year
        var m = date.monthValue
        if (m <= 2) { y -= 1; m += 12 }
        val a = floor(y / 100.0)
        val b = 2 - a + floor(a / 4.0)
        val jd = floor(365.25 * (y + 4716)) + floor(30.6001 * (m + 1)) + date.dayOfMonth + b - 1524.0
        val synodic = 29.530588853
        val phase = (((jd - 2451550.1) % synodic) + synodic) % synodic / synodic
        return when {
            phase < 0.04 || phase > 0.96 -> "محاق"
            phase < 0.22 -> "هلال متزايد"
            phase < 0.28 -> "تربيع أول"
            phase < 0.47 -> "أحدب متزايد"
            phase < 0.53 -> "بدر مكتمل"
            phase < 0.72 -> "أحدب متناقص"
            phase < 0.78 -> "تربيع أخير"
            else -> "هلال متناقص"
        }
    }

    private fun blendDouble(sources: List<JSONObject>, field: String, idx: Int): Double? {
        val vals = sources.mapNotNull { it.optJSONObject("hourly")?.optDoubleAt(field, idx) }
        if (vals.isEmpty()) return null
        return vals.average()
    }

    private fun firstNonNullDouble(sources: List<JSONObject>, field: String, idx: Int): Double? =
        sources.firstNotNullOfOrNull { it.optJSONObject("hourly")?.optDoubleAt(field, idx) }

    private fun JSONObject.optDoubleAt(key: String, idx: Int): Double? {
        val arr = optJSONArray(key) ?: return null
        if (idx !in 0 until arr.length() || arr.isNull(idx)) return null
        val v = arr.optDouble(idx, Double.NaN)
        return if (v.isNaN()) null else v
    }

    private fun fetchJsonOrNull(urlStr: String): JSONObject? = runCatching {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 9_000
            readTimeout = 10_000
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "MihwarWeatherLibya/1.0")
        }
        try {
            if (conn.responseCode !in 200..299) return null
            val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            JSONObject(body)
        } finally {
            conn.disconnect()
        }
    }.getOrNull()

    private fun round1(v: Double): Double = (v * 10.0).roundToInt() / 10.0
    private fun round2(v: Double): Double = (v * 100.0).roundToInt() / 100.0
}
