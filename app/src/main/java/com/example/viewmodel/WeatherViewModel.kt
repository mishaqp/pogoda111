package com.example.viewmodel

import android.content.Context
import android.content.SharedPreferences
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.SavedCity
import com.example.data.model.ForecastResponse
import com.example.data.model.GeocodingSearchItem
import com.example.data.model.WeatherResponse
import com.example.data.repository.WeatherRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

sealed interface WeatherUiState {
    object Loading : WeatherUiState
    data class Success(val current: WeatherResponse, val forecast: ForecastResponse) : WeatherUiState
    data class Error(val message: String) : WeatherUiState
}

class WeatherViewModel(
    private val repository: WeatherRepository,
    private val sharedPrefs: SharedPreferences
) : ViewModel() {

    // Theme state (holds dark theme option)
    private val _isDarkTheme = MutableStateFlow(sharedPrefs.getBoolean("dark_theme", true))
    val isDarkTheme: StateFlow<Boolean> = _isDarkTheme.asStateFlow()

    fun toggleTheme(enabled: Boolean) {
        sharedPrefs.edit().putBoolean("dark_theme", enabled).apply()
        _isDarkTheme.value = enabled
    }

    // Units setting: "metric" (Celsius) or "imperial" (Fahrenheit)
    private val _tempUnits = MutableStateFlow(sharedPrefs.getString("temp_units", "metric") ?: "metric")
    val tempUnits: StateFlow<String> = _tempUnits.asStateFlow()

    // Notification Alerts setting
    private val _alertsEnabled = MutableStateFlow(sharedPrefs.getBoolean("weather_alerts", true))
    val alertsEnabled: StateFlow<Boolean> = _alertsEnabled.asStateFlow()

    // Active location coordinates to fetch weather for. Default to Moscow.
    private val _activeLocation = MutableStateFlow<Pair<Double, Double>>(Pair(55.7558, 37.6173))
    val activeLocation: StateFlow<Pair<Double, Double>> = _activeLocation.asStateFlow()

    private val _activeCityName = MutableStateFlow("Москва")
    val activeCityName: StateFlow<String> = _activeCityName.asStateFlow()

    private val _activeCacheId = MutableStateFlow("current_gps")
    val activeCacheId: StateFlow<String> = _activeCacheId.asStateFlow()

    // Active screen weather UI state
    private val _weatherUiState = MutableStateFlow<WeatherUiState>(WeatherUiState.Loading)
    val weatherUiState: StateFlow<WeatherUiState> = _weatherUiState.asStateFlow()

    // Dynamic database lists
    val savedCities: StateFlow<List<SavedCity>> = repository.savedCities
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val userGpsLocation: StateFlow<SavedCity?> = repository.userGpsLocation
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    // Search properties
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _searchResults = MutableStateFlow<List<GeocodingSearchItem>>(emptyList())
    val searchResults: StateFlow<List<GeocodingSearchItem>> = _searchResults.asStateFlow()

    private val _isSearchLoading = MutableStateFlow(false)
    val isSearchLoading: StateFlow<Boolean> = _isSearchLoading.asStateFlow()

    init {
        // Automatically load initial weather
        fetchWeatherForActiveLocation()
    }

    // Is the API operating in offline-mock/demonstration state
    fun isDemoMode(): Boolean = repository.isDemoMode()

    fun updateUnits(units: String) {
        sharedPrefs.edit().putString("temp_units", units).apply()
        _tempUnits.value = units
        fetchWeatherForActiveLocation()
    }

    fun updateAlertsEnabled(enabled: Boolean) {
        sharedPrefs.edit().putBoolean("weather_alerts", enabled).apply()
        _alertsEnabled.value = enabled
    }

    // Set coordinates from coordinates picked or GPS location clicked
    fun selectActiveLocation(lat: Double, lon: Double, name: String, cacheId: String) {
        _activeLocation.value = Pair(lat, lon)
        _activeCityName.value = name
        _activeCacheId.value = cacheId
        fetchWeatherForActiveLocation()
    }

    // Refresh weather details
    fun fetchWeatherForActiveLocation() {
        viewModelScope.launch {
            _weatherUiState.value = WeatherUiState.Loading
            val (lat, lon) = _activeLocation.value
            val units = _tempUnits.value
            val cacheId = _activeCacheId.value

            val currentResult = repository.getCurrentWeather(lat, lon, units, "ru", cacheId)
            val forecastResult = repository.getForecast(lat, lon, units, "ru")

            if (currentResult.isSuccess && forecastResult.isSuccess) {
                _weatherUiState.value = WeatherUiState.Success(
                    current = currentResult.getOrThrow(),
                    forecast = forecastResult.getOrThrow()
                )
            } else {
                val errorMsg = currentResult.exceptionOrNull()?.message 
                    ?: forecastResult.exceptionOrNull()?.message 
                    ?: "Ошибка при получении данных о погоде"
                _weatherUiState.value = WeatherUiState.Error(errorMsg)
            }
        }
    }

    // GPS location retrieved callback
    fun syncGpsLocation(lat: Double, lon: Double, cityName: String, country: String) {
        viewModelScope.launch {
            repository.saveUserLocation(lat, lon, cityName, country)
            selectActiveLocation(lat, lon, cityName, "current_gps")
        }
    }

    // Search city matching input text
    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
        if (query.length >= 2) {
            viewModelScope.launch {
                _isSearchLoading.value = true
                try {
                    val results = repository.searchCity(query)
                    _searchResults.value = results
                } catch (e: Exception) {
                    _searchResults.value = emptyList()
                } finally {
                    _isSearchLoading.value = false
                }
            }
        } else {
            _searchResults.value = emptyList()
        }
    }

    // Persistent storage action: insert selected searched outcome
    fun saveSearchedCity(item: GeocodingSearchItem) {
        viewModelScope.launch {
            val nameRu = item.localNames?.get("ru") ?: item.name
            val city = SavedCity(
                id = "${item.lat},${item.lon}",
                name = nameRu,
                lat = item.lat,
                lon = item.lon,
                country = item.country,
                state = item.state,
                isUserLocation = false,
                timestamp = System.currentTimeMillis()
            )
            repository.saveCity(city)
            // Immediately load weather for this newly added city
            selectActiveLocation(city.lat, city.lon, city.name, city.id)
            // Reset query
            _searchQuery.value = ""
            _searchResults.value = emptyList()
        }
    }

    // Persistent storage action: remove saved entry
    fun deleteSavedCity(cityId: String) {
        viewModelScope.launch {
            repository.removeCity(cityId)
        }
    }
}

class WeatherViewModelFactory(
    private val repository: WeatherRepository,
    private val sharedPrefs: SharedPreferences
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(WeatherViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return WeatherViewModel(repository, sharedPrefs) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
