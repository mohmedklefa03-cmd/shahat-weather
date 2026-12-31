package ly.mihwar.weather.data.cache

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import ly.mihwar.weather.data.cities.LibyanCities
import ly.mihwar.weather.data.model.AiBriefTopic
import ly.mihwar.weather.data.model.ContextualAiBrief
import ly.mihwar.weather.data.model.DailyForecastItem
import ly.mihwar.weather.data.model.HourlyPrecipBar
import ly.mihwar.weather.data.model.HourlyWeatherPoint
import ly.mihwar.weather.data.model.ModelSnapshot
import ly.mihwar.weather.data.model.WeatherMood
import ly.mihwar.weather.data.model.WeatherScenario
import org.json.JSONArray
import org.json.JSONObject

private val Context.mihwarDataStore: DataStore<Preferences> by preferencesDataStore(name = "mihwar_weather_cache")

/**
 * Jetpack DataStore offline cache persisting selected city and full live WeatherScenario
 * (forecast + 3-model comparison + CAMS + Marine + 3-chip AI brief) per Libyan city.
 */
class MihwarCacheStore(private val context: Context) {

    private val selectedCityKey = stringPreferencesKey("selected_city_id")

    private fun cityCacheKey(cityId: String) = stringPreferencesKey("cache_scenario_$cityId")

    suspend fun getSelectedCityId(): String =
        context.mihwarDataStore.data.map { it[selectedCityKey] ?: LibyanCities.defaultCity.id }.first()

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
                    .put("precipProbPct", m.precipProbPct)
                    .put("precipMm", m.precipMm)
                    .put("snowCm", m.snowCm)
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
            ModelSnapshot(
                modelNameAr = m.getString("modelNameAr"),
                modelCode = m.getString("modelCode"),
                tempC = m.getInt("tempC"),
                precipProbPct = m.optInt("precipProbPct", 0),
                precipMm = m.getDouble("precipMm"),
                snowCm = m.getDouble("snowCm"),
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
            isFromCache = true
        )
    }.getOrNull()
}
