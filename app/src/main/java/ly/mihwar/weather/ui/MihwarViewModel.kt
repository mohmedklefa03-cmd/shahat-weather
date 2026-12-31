package ly.mihwar.weather.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ly.mihwar.weather.data.cache.MihwarCacheStore
import ly.mihwar.weather.data.cities.LibyanCities
import ly.mihwar.weather.data.mock.ShahatMockRepository
import ly.mihwar.weather.data.model.LibyanCity
import ly.mihwar.weather.data.model.WeatherMood
import ly.mihwar.weather.data.model.WeatherScenario
import ly.mihwar.weather.data.repository.WeatherRepository

data class MihwarUiState(
    val selectedCity: LibyanCity = LibyanCities.defaultCity,
    val scenario: WeatherScenario = ShahatMockRepository.defaultShahatScenario().copy(isFromCache = true),
    val selectedHourIndex: Int = 0,
    val isRefreshing: Boolean = false,
    val isOfflineFallback: Boolean = false,
    val statusNoteAr: String? = null
)

class MihwarViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = WeatherRepository(MihwarCacheStore(application.applicationContext))

    private val _uiState = MutableStateFlow(MihwarUiState())
    val uiState: StateFlow<MihwarUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val savedCity = repository.getSelectedCity()
            val cached = repository.loadInitialScenario(savedCity)
            _uiState.update {
                it.copy(
                    selectedCity = savedCity,
                    scenario = cached,
                    selectedHourIndex = 0,
                    isOfflineFallback = cached.isFromCache
                )
            }
            refreshCity(savedCity)
        }
    }

    fun selectCity(city: LibyanCity) {
        viewModelScope.launch {
            repository.setSelectedCity(city)
            val cached = repository.loadInitialScenario(city)
            _uiState.update {
                it.copy(
                    selectedCity = city,
                    scenario = cached,
                    selectedHourIndex = 0,
                    isOfflineFallback = cached.isFromCache,
                    statusNoteAr = null
                )
            }
            refreshCity(city)
        }
    }

    fun selectHourIndex(index: Int) {
        _uiState.update { state ->
            val clamped = index.coerceIn(0, (state.scenario.hourlyPoints.lastIndex).coerceAtLeast(0))
            state.copy(selectedHourIndex = clamped)
        }
    }

    fun refreshNow() {
        refreshCity(_uiState.value.selectedCity)
    }

    private fun refreshCity(city: LibyanCity) {
        viewModelScope.launch {
            _uiState.update { it.copy(isRefreshing = true, statusNoteAr = null) }
            val result = repository.refreshLiveScenario(city)
            result.onSuccess { live ->
                _uiState.update {
                    if (it.selectedCity.id != city.id) it
                    else it.copy(
                        scenario = live,
                        selectedHourIndex = 0,
                        isRefreshing = false,
                        isOfflineFallback = false,
                        statusNoteAr = null
                    )
                }
            }.onFailure {
                _uiState.update {
                    if (it.selectedCity.id != city.id) it
                    else it.copy(
                        isRefreshing = false,
                        isOfflineFallback = true,
                        statusNoteAr = "وضع أوفلاين — يتم عرض آخر بيانات محفوظة"
                    )
                }
            }
        }
    }
}
