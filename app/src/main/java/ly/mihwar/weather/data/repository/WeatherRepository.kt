package ly.mihwar.weather.data.repository

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import ly.mihwar.weather.data.cache.MihwarCacheStore
import ly.mihwar.weather.data.cities.LibyanCities
import ly.mihwar.weather.data.mock.ShahatMockRepository
import ly.mihwar.weather.data.model.AiBriefTopic
import ly.mihwar.weather.data.model.ContextualAiBrief
import ly.mihwar.weather.data.model.LibyanCity
import ly.mihwar.weather.data.model.MihwarSettings
import ly.mihwar.weather.data.model.WeatherMood
import ly.mihwar.weather.data.model.WeatherScenario
import ly.mihwar.weather.data.remote.OpenMeteoClient
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * Offline-first repository combining:
 * 1) Instant Jetpack DataStore cached scenario + user settings
 * 2) Parallel live Open-Meteo (ECMWF + ICON-EU/Global + GFS + CAMS + Marine) fetch
 * 3) Optional cached 3-hour Cloudflare Worker AI Weather Brief fetch with seamless local fallback
 */
class WeatherRepository(private val cache: MihwarCacheStore) {

    val settingsFlow: Flow<MihwarSettings> = cache.settingsFlow

    suspend fun getSettings(): MihwarSettings = cache.getSettings()

    suspend fun updateSettings(transform: (MihwarSettings) -> MihwarSettings): MihwarSettings =
        cache.updateSettings(transform)

    suspend fun getSelectedCity(): LibyanCity {
        val id = cache.getSelectedCityId()
        return LibyanCities.byId(id)
    }

    suspend fun setSelectedCity(city: LibyanCity) {
        cache.saveSelectedCityId(city.id)
    }

    suspend fun loadInitialScenario(city: LibyanCity): WeatherScenario {
        return cache.loadCachedScenario(city.id)
            ?: ShahatMockRepository.scenarioFor(city, WeatherMood.FOG_MIST).copy(isFromCache = true)
    }

    suspend fun refreshLiveScenario(city: LibyanCity): Result<WeatherScenario> {
        return runCatching {
            val settings = cache.getSettings()
            var fresh = OpenMeteoClient.fetchLiveScenario(city)

            // If user configured a free Cloudflare Worker URL, fetch its shared 3-hour cached brief
            val workerUrl = settings.cloudflareWorkerUrl.trim()
            if (settings.aiBriefEnabled && workerUrl.startsWith("https://")) {
                val remoteBriefs = fetchWorkerCachedBrief(workerUrl, city.id)
                if (remoteBriefs != null && remoteBriefs.isNotEmpty()) {
                    fresh = fresh.copy(
                        aiBriefs = fresh.aiBriefs + remoteBriefs,
                        isAiFromWorker = true
                    )
                }
            }

            cache.saveScenario(fresh)
            fresh
        }
    }

    private suspend fun fetchWorkerCachedBrief(
        baseUrl: String,
        cityId: String
    ): Map<AiBriefTopic, ContextualAiBrief>? = withContext(Dispatchers.IO) {
        runCatching {
            val cleanBase = baseUrl.trimEnd('/')
            val conn = (URL("$cleanBase?city=$cityId").openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 5_000
                readTimeout = 6_000
                setRequestProperty("Accept", "application/json")
            }
            try {
                if (conn.responseCode !in 200..299) return@withContext null
                val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                val root = JSONObject(body)
                val briefsObj = root.optJSONObject("briefs") ?: root
                val map = mutableMapOf<AiBriefTopic, ContextualAiBrief>()
                AiBriefTopic.entries.forEach { topic ->
                    val entry = briefsObj.optJSONObject(topic.name)
                    if (entry != null) {
                        val l1 = entry.optString("line1").ifBlank { entry.optString("l1") }
                        val l2 = entry.optString("line2").ifBlank { entry.optString("l2") }
                        if (l1.isNotBlank() && l2.isNotBlank()) {
                            map[topic] = ContextualAiBrief(topic, l1, l2)
                        }
                    }
                }
                map.takeIf { it.isNotEmpty() }
            } finally {
                conn.disconnect()
            }
        }.getOrNull()
    }
}
