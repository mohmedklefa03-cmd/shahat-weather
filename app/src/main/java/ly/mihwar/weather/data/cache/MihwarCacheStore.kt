package ly.mihwar.weather.data.cache

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import ly.mihwar.weather.data.cities.LibyanCities
import ly.mihwar.weather.data.model.AiBriefTopic
import ly.mihwar.weather.data.model.ContextualAiBrief
import ly.mihwar.weather.data.model.DailyForecastItem
import ly.mihwar.weather.data.model.HourlyPrecipBar
import ly.mihwar.weather.data.model.HourlyWeatherPoint
import ly.mihwar.weather.data.model.MihwarSettings
import ly.mihwar.weather.data.model.ModelSnapshot
import ly.mihwar.weather.data.model.TempUnit
import ly.mihwar.weather.data.model.WeatherMood
import ly.mihwar.weather.data.model.WeatherScenario
import ly.mihwar.weather.data.model.WindUnit
import org.json.JSONArray
import org.json.JSONObject

private val Context.mihwarDataStore: DataStore<Preferences> by preferencesDataStore(name = "mihwar_weather_cache")

/**
 * Jetpack DataStore offline store persisting:
 * - Full user settings (units, ordered saved cities, default city, WorkManager alerts, Reduced Motion, AI Worker URL)
 * - Selected active city
 * - Full serialized WeatherScenario per city for instant offline startup & Glance widgets
 */
class MihwarCacheStore(private val context: Context) {

    private val selectedCityKey = stringPreferencesKey("selected_city_id")
    private val defaultCityKey = stringPreferencesKey("default_city_id")
    private val savedCitiesKey = stringPreferencesKey("saved_cities_csv")
    private val tempUnitKey = stringPreferencesKey("temp_unit")
    private val windUnitKey = stringPreferencesKey("wind_unit")
    private val alertRainKey = booleanPreferencesKey("alert_heavy_rain")
    private val alertFrostKey = booleanPreferencesKey("alert_snow_frost")
    private val alertDustKey = booleanPreferencesKey("alert_dust_ghibli")
    private val alertWindKey = booleanPreferencesKey("alert_strong_wind")
    private val alertDailyKey = booleanPreferencesKey("alert_daily_brief")
    private val reducedMotionKey = booleanPreferencesKey("reduced_motion")
    private val aiBriefEnabledKey = booleanPreferencesKey("ai_brief_enabled")
    private val workerUrlKey = stringPreferencesKey("cloudflare_worker_url")

    private fun cityCacheKey(cityId: String) = stringPreferencesKey("cache_scenario_$cityId")

    val settingsFlow: Flow<MihwarSettings> = context.mihwarDataStore.data.map { prefs ->
        val defaultSaved = listOf("shahat", "al_bayda", "susa", "benghazi", "tripoli")
        val savedCsv = prefs[savedCitiesKey]
        val savedList = if (savedCsv.isNullOrBlank()) {
            defaultSaved
        } else {
            savedCsv.split(',').filter { it.isNotBlank() }.distinct().ifEmpty { defaultSaved }
        }
        val defCity = prefs[defaultCityKey] ?: savedList.firstOrNull() ?: LibyanCities.defaultCity.id
        MihwarSettings(
            tempUnit = runCatching { TempUnit.valueOf(prefs[tempUnitKey] ?: "") }.getOrDefault(TempUnit.CELSIUS),
            windUnit = runCatching { WindUnit.valueOf(prefs[windUnitKey] ?: "") }.getOrDefault(WindUnit.KMH),
            savedCityIds = savedList,
            defaultCityId = defCity,
            alertHeavyRain = prefs[alertRainKey] ?: true,
            alertSnowFrost = prefs[alertFrostKey] ?: true,
            alertDustGhibli = prefs[alertDustKey] ?: true,
            alertStrongWind = prefs[alertWindKey] ?: true,
            alertDailyBrief = prefs[alertDailyKey] ?: false,
            reducedMotion = prefs[reducedMotionKey] ?: false,
            aiBriefEnabled = prefs[aiBriefEnabledKey] ?: true,
            cloudflareWorkerUrl = prefs[workerUrlKey] ?: ""
        )
    }

    suspend fun getSettings(): MihwarSettings = settingsFlow.first()

    suspend fun updateSettings(transform: (MihwarSettings) -> MihwarSettings): MihwarSettings {
        val next = transform(getSettings())
        context.mihwarDataStore.edit { prefs ->
            prefs[tempUnitKey] = next.tempUnit.name
            prefs[windUnitKey] = next.windUnit.name
            prefs[savedCitiesKey] = next.savedCityIds.distinct().joinToString(",")
            prefs[defaultCityKey] = next.defaultCityId
            prefs[alertRainKey] = next.alertHeavyRain
            prefs[alertFrostKey] = next.alertSnowFrost
            prefs[alertDustKey] = next.alertDustGhibli
            prefs[alertWindKey] = next.alertStrongWind
            prefs[alertDailyKey] = next.alertDailyBrief
            prefs[reducedMotionKey] = next.reducedMotion
            prefs[aiBriefEnabledKey] = next.aiBriefEnabled
            prefs[workerUrlKey] = next.cloudflareWorkerUrl.trim()
        }
        return next
    }

    suspend fun getSelectedCityId(): String =
        context.mihwarDataStore.data.map {
            it[selectedCityKey] ?: it[defaultCityKey] ?: LibyanCities.defaultCity.id
        }.first()

    suspend fun saveSelectedCityId(cityId: String) {
        context.mihwarDataStore.edit { it[selectedCityKey] = cityId }
    }

    suspend fun saveScenario(scenario: WeatherScenario) {
        val raw = ScenarioJsonCodec.encode(scenario)
        context.mihwarDataStore.edit { it[cityCacheKey(scenario.city.id)] = raw }
    }

    suspend fun loadCachedScenario(cityId: String): WeatherScenario? {
        val raw = context.mihwarDataStore.data.map { it[cityCacheKey(cityId)] }.first() ?: return null
        return ScenarioJsonCodec.decode(raw)?.copy(isFromCache = true)
    }
}

/**
 * Pure JSON serializer/deserializer for offline DataStore caching (fully unit-testable on JVM).
 */
object ScenarioJsonCodec {

    fun encode(s: WeatherScenario): String {
        val o = JSONObject()
        o.put("cityId", s.city.id)
        o.put("defaultMood", s.defaultMood.name)
        o.put("hiTempC", s.hiTempC)
        o.put("loTempC", s.loTempC)
        o.put("modelAgreementPct", s.modelAgreementPct)
        o.put("modelSpreadTempC", s.modelSpreadTempC)
        o.put("modelAgreementVerdictAr", s.modelAgreementVerdictAr)
        if (s.hazardBadgeAr != null) o.put("hazardBadgeAr", s.hazardBadgeAr)
        o.put("sunriseTime", s.sunriseTime)
        o.put("sunsetTime", s.sunsetTime)
        o.put("moonPhaseAr", s.moonPhaseAr)
        o.put("fetchedAtEpochMs", s.fetchedAtEpochMs)
        o.put("isAiFromWorker", s.isAiFromWorker)

        val briefsObj = JSONObject()
        s.aiBriefs.forEach { (topic, b) ->
            briefsObj.put(
                topic.name,
                JSONObject().put("l1", b.decisionLine1).put("l2", b.decisionLine2)
            )
        }
        o.put("aiBriefs", briefsObj)

        val hArr = JSONArray()
        s.hourlyPoints.forEach { h ->
            hArr.put(
                JSONObject()
                    .put("hourLabel", h.hourLabel)
                    .put("mood", h.mood.name)
                    .put("tempC", h.tempC)
                    .put("feelsLikeC", h.feelsLikeC)
                    .put("conditionAr", h.conditionAr)
                    .put("precipProbPct", h.precipProbPct)
                    .put("rainMm", h.rainMm)
                    .put("snowfallCm", h.snowfallCm)
                    .put("snowDepthCm", h.snowDepthCm)
                    .put("freezingLevelMeters", h.freezingLevelMeters)
                    .put("windSpeedKmh", h.windSpeedKmh)
                    .put("windGustsKmh", h.windGustsKmh)
                    .put("windDirAr", h.windDirAr)
                    .put("humidityPct", h.humidityPct)
                    .put("dewPointC", h.dewPointC)
                    .put("pressureHpa", h.pressureHpa)
                    .put("visibilityKm", h.visibilityKm)
                    .put("cloudCoverPct", h.cloudCoverPct)
                    .put("uvIndex", h.uvIndex)
                    .put("dustUgM3", h.dustUgM3)
                    .put("pm10UgM3", h.pm10UgM3)
                    .put("pm25UgM3", h.pm25UgM3)
                    .put("aerosolOpticalDepth", h.aerosolOpticalDepth)
                    .apply { if (h.coastalWaveMeters != null) put("coastalWaveMeters", h.coastalWaveMeters) }
            )
        }
        o.put("hourlyPoints", hArr)

        val dArr = JSONArray()
        s.dailyOutlook.forEach { d ->
            dArr.put(
                JSONObject()
                    .put("dayNameAr", d.dayNameAr)
                    .put("mood", d.mood.name)
                    .put("precipProbPct", d.precipProbPct)
                    .put("isSnow", d.isSnow)
                    .put("minTempC", d.minTempC)
                    .put("maxTempC", d.maxTempC)
            )
        }
        o.put("dailyOutlook", dArr)

        val mArr = JSONArray()
        s.models.forEach { m ->
            mArr.put(
                JSONObject()
                    .put("modelNameAr", m.modelNameAr)
                    .put("modelCode", m.modelCode)
                    .put("tempC", m.tempC)
                    .put("feelsLikeC", m.feelsLikeC)
                    .put("precipProbPct", m.precipProbPct)
                    .put("precipMm", m.precipMm)
                    .put("snowCm", m.snowCm)
                    .put("windSpeedKmh", m.windSpeedKmh)
                    .put("windGustKmh", m.windGustKmh)
                    .put("available", m.available)
            )
        }
        o.put("models", mArr)

        val bArr = JSONArray()
        s.hourlyPrecipBars.forEach { b ->
            bArr.put(
                JSONObject()
                    .put("hourLabel", b.hourLabel)
                    .put("precipProbPct", b.precipProbPct)
                    .put("rainMm", b.rainMm)
                    .put("snowCm", b.snowCm)
            )
        }
        o.put("hourlyPrecipBars", bArr)

        return o.toString()
    }

    fun decode(raw: String): WeatherScenario? = runCatching {
        val o = JSONObject(raw)
        val city = LibyanCities.byId(o.getString("cityId"))
        val briefs = mutableMapOf<AiBriefTopic, ContextualAiBrief>()
        val bo = o.getJSONObject("aiBriefs")
        AiBriefTopic.entries.forEach { t ->
            bo.optJSONObject(t.name)?.let { item ->
                briefs[t] = ContextualAiBrief(t, item.getString("l1"), item.getString("l2"))
            }
        }

        val hArr = o.getJSONArray("hourlyPoints")
        val hourly = (0 until hArr.length()).map { i ->
            val h = hArr.getJSONObject(i)
            HourlyWeatherPoint(
                hourLabel = h.getString("hourLabel"),
                mood = WeatherMood.valueOf(h.getString("mood")),
                tempC = h.getInt("tempC"),
                feelsLikeC = h.getInt("feelsLikeC"),
                conditionAr = h.getString("conditionAr"),
                precipProbPct = h.getInt("precipProbPct"),
                rainMm = h.getDouble("rainMm"),
                snowfallCm = h.getDouble("snowfallCm"),
                snowDepthCm = h.getDouble("snowDepthCm"),
                freezingLevelMeters = h.getInt("freezingLevelMeters"),
                windSpeedKmh = h.getInt("windSpeedKmh"),
                windGustsKmh = h.getInt("windGustsKmh"),
                windDirAr = h.getString("windDirAr"),
                humidityPct = h.getInt("humidityPct"),
                dewPointC = h.getInt("dewPointC"),
                pressureHpa = h.getInt("pressureHpa"),
                visibilityKm = h.getDouble("visibilityKm"),
                cloudCoverPct = h.getInt("cloudCoverPct"),
                uvIndex = h.getInt("uvIndex"),
                dustUgM3 = h.getInt("dustUgM3"),
                pm10UgM3 = h.getInt("pm10UgM3"),
                pm25UgM3 = h.getInt("pm25UgM3"),
                aerosolOpticalDepth = h.getDouble("aerosolOpticalDepth"),
                coastalWaveMeters = if (h.has("coastalWaveMeters")) h.getDouble("coastalWaveMeters") else null
            )
        }

        val dArr = o.getJSONArray("dailyOutlook")
        val daily = (0 until dArr.length()).map { i ->
            val d = dArr.getJSONObject(i)
            DailyForecastItem(
                dayNameAr = d.getString("dayNameAr"),
                mood = WeatherMood.valueOf(d.getString("mood")),
                precipProbPct = d.getInt("precipProbPct"),
                isSnow = d.getBoolean("isSnow"),
                minTempC = d.getInt("minTempC"),
                maxTempC = d.getInt("maxTempC")
            )
        }

        val mArr = o.getJSONArray("models")
        val models = (0 until mArr.length()).map { i ->
            val m = mArr.getJSONObject(i)
            val t = m.getInt("tempC")
            ModelSnapshot(
                modelNameAr = m.getString("modelNameAr"),
                modelCode = m.getString("modelCode"),
                tempC = t,
                feelsLikeC = m.optInt("feelsLikeC", t),
                precipProbPct = m.optInt("precipProbPct", 0),
                precipMm = m.getDouble("precipMm"),
                snowCm = m.getDouble("snowCm"),
                windSpeedKmh = m.optInt("windSpeedKmh", 12),
                windGustKmh = m.getInt("windGustKmh"),
                available = m.optBoolean("available", true)
            )
        }

        val bArr = o.optJSONArray("hourlyPrecipBars") ?: JSONArray()
        val bars = (0 until bArr.length()).map { i ->
            val b = bArr.getJSONObject(i)
            HourlyPrecipBar(
                hourLabel = b.getString("hourLabel"),
                precipProbPct = b.getInt("precipProbPct"),
                rainMm = b.getDouble("rainMm"),
                snowCm = b.getDouble("snowCm")
            )
        }

        WeatherScenario(
            city = city,
            defaultMood = WeatherMood.valueOf(o.getString("defaultMood")),
            hiTempC = o.getInt("hiTempC"),
            loTempC = o.getInt("loTempC"),
            modelAgreementPct = o.getInt("modelAgreementPct"),
            modelSpreadTempC = o.optDouble("modelSpreadTempC", 1.0),
            modelAgreementVerdictAr = o.optString("modelAgreementVerdictAr", "توافق مرتفع"),
            hazardBadgeAr = if (o.has("hazardBadgeAr")) o.getString("hazardBadgeAr") else null,
            aiBriefs = briefs,
            sunriseTime = o.getString("sunriseTime"),
            sunsetTime = o.getString("sunsetTime"),
            moonPhaseAr = o.getString("moonPhaseAr"),
            hourlyPoints = hourly,
            dailyOutlook = daily,
            models = models,
            hourlyPrecipBars = bars,
            fetchedAtEpochMs = o.optLong("fetchedAtEpochMs", 0L),
            isFromCache = true,
            isAiFromWorker = o.optBoolean("isAiFromWorker", false)
        )
    }.getOrNull()
}
