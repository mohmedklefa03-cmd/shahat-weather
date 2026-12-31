package ly.mihwar.weather.data.repository

import ly.mihwar.weather.data.cache.MihwarCacheStore
import ly.mihwar.weather.data.cities.LibyanCities
import ly.mihwar.weather.data.mock.ShahatMockRepository
import ly.mihwar.weather.data.model.LibyanCity
import ly.mihwar.weather.data.model.WeatherMood
import ly.mihwar.weather.data.model.WeatherScenario
import ly.mihwar.weather.data.remote.OpenMeteoClient

/**
 * Offline-first repository combining:
 * 1) Instant Jetpack DataStore cached scenario (opens immediately without internet)
 * 2) Parallel live Open-Meteo (ECMWF + ICON-EU/Global + GFS + CAMS + Marine) fetch
 * 3) Deterministic Arabic 3-chip brief fallback
 */
class WeatherRepository(private val cache: MihwarCacheStore) {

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
            val fresh = OpenMeteoClient.fetchLiveScenario(city)
            cache.saveScenario(fresh)
            fresh
        }
    }
}
