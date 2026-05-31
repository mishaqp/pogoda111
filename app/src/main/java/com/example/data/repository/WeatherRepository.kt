package com.example.data.repository

import com.example.BuildConfig
import com.example.data.local.CachedWeather
import com.example.data.local.SavedCity
import com.example.data.local.WeatherDao
import com.example.data.model.*
import com.example.data.remote.OpenWeatherApi
import kotlinx.coroutines.flow.Flow
import retrofit2.HttpException
import java.io.IOException
import java.util.Locale

class WeatherRepository(
    private val api: OpenWeatherApi,
    private val dao: WeatherDao
) {

    // Retrieve active api key
    val apiKey: String
        get() {
            val key = BuildConfig.OPENWEATHER_API_KEY
            return if (key == "MY_OPENWEATHER_API_KEY" || key.isBlank()) "" else key
        }

    // Is the API key currently in mock demo mode
    fun isDemoMode(): Boolean = apiKey.isEmpty()

    // Database Actions: Saved Cities
    val savedCities: Flow<List<SavedCity>> = dao.getSavedCities()
    val userGpsLocation: Flow<SavedCity?> = dao.getUserLocation()

    suspend fun saveCity(city: SavedCity) {
        dao.insertCity(city)
    }

    suspend fun removeCity(cityId: String) {
        dao.deleteCity(cityId)
    }

    suspend fun saveUserLocation(lat: Double, lon: Double, cityName: String, country: String) {
        val userCity = SavedCity(
            id = "current_gps",
            name = cityName,
            lat = lat,
            lon = lon,
            country = country,
            isUserLocation = true,
            timestamp = System.currentTimeMillis()
        )
        dao.insertCity(userCity)
    }

    // Get reactive flow for cached weather
    fun getCachedWeatherFlow(id: String): Flow<CachedWeather?> {
        return dao.getCachedWeatherFlow(id)
    }

    // Fetch coordinates via Geocoding API or fall back to mock searches
    suspend fun searchCity(query: String): List<GeocodingSearchItem> {
        val key = apiKey
        if (key.isEmpty()) {
            // Generate elegant mock cities based on Russian query
            return generateMockCities(query)
        }

        return try {
            api.searchCityCoordinates(query, 5, key)
        } catch (e: Exception) {
            if (e is HttpException && e.code() == 401) {
                generateMockCities(query)
            } else {
                generateMockCities(query) // Fallback for safety offline/timeout
            }
        }
    }

    // Main weather query with local database cache & graceful demo mode
    suspend fun getCurrentWeather(
        lat: Double,
        lon: Double,
        units: String = "metric",
        lang: String = "ru",
        cacheId: String
    ): Result<WeatherResponse> {
        val key = apiKey
        if (key.isEmpty()) {
            val mockResponse = generateMockCurrentWeather(lat, lon, units, lang, cacheId)
            saveToCache(cacheId, lat, lon, mockResponse)
            return Result.success(mockResponse)
        }

        return try {
            val response = api.getCurrentWeather(lat, lon, key, units, lang)
            saveToCache(cacheId, lat, lon, response)
            Result.success(response)
        } catch (e: Exception) {
            // Offline fallback: try reading from database cache
            val dbCache = dao.getCachedWeatherById(cacheId)
            if (dbCache != null) {
                // Synthesize a response from local cache
                val response = synthesizeFromCache(dbCache)
                Result.success(response)
            } else {
                // If no cache, fall back to simulated data so UI doesn't break
                if (e is HttpException && e.code() == 401) {
                    val mockResponse = generateMockCurrentWeather(lat, lon, units, lang, cacheId)
                    saveToCache(cacheId, lat, lon, mockResponse)
                    Result.success(mockResponse)
                } else {
                    Result.failure(e)
                }
            }
        }
    }

    // Fetch 5-day / 3-hour forecast with demo data fallback
    suspend fun getForecast(
        lat: Double,
        lon: Double,
        units: String = "metric",
        lang: String = "ru"
    ): Result<ForecastResponse> {
        val key = apiKey
        if (key.isEmpty()) {
            return Result.success(generateMockForecast(lat, lon, units, lang))
        }

        return try {
            val response = api.getForecast(lat, lon, key, units, lang)
            Result.success(response)
        } catch (e: Exception) {
            if (e is HttpException && e.code() == 401) {
                Result.success(generateMockForecast(lat, lon, units, lang))
            } else {
                Result.failure(e)
            }
        }
    }

    // Utility to save to Room database cache
    private suspend fun saveToCache(id: String, lat: Double, lon: Double, r: WeatherResponse) {
        val cached = CachedWeather(
            id = id,
            cityName = r.name,
            lat = lat,
            lon = lon,
            temp = r.main.temp,
            tempMin = r.main.tempMin,
            tempMax = r.main.tempMax,
            feelsLike = r.main.feelsLike,
            description = r.weather.firstOrNull()?.description ?: "",
            iconCode = r.weather.firstOrNull()?.icon ?: "01d",
            humidity = r.main.humidity,
            pressure = r.main.pressure,
            windSpeed = r.wind.speed,
            timestamp = System.currentTimeMillis()
        )
        dao.insertCachedWeather(cached)
    }

    // Synthesize OpenWeather API model from DB Cache for display offline
    private fun synthesizeFromCache(c: CachedWeather): WeatherResponse {
        return WeatherResponse(
            id = 0,
            name = c.cityName,
            coord = Coord(c.lat, c.lon),
            weather = listOf(WeatherCondition(800, "Clear", c.description, c.iconCode)),
            main = MainData(c.temp, c.feelsLike, c.tempMin, c.tempMax, c.pressure, c.humidity),
            wind = WindData(c.windSpeed, 180),
            sys = SysData("RU", 0, 0),
            dt = c.timestamp / 1000
        )
    }

    // Generator: Search Results Demo
    private fun generateMockCities(query: String): List<GeocodingSearchItem> {
        val dbCities = listOf(
            GeocodingSearchItem("Москва", mapOf("ru" to "Москва"), 55.7558, 37.6173, "RU", "Moscow Oblast"),
            GeocodingSearchItem("Санкт-Петербург", mapOf("ru" to "Санкт-Петербург"), 59.9343, 30.3351, "RU", "Leningrad Oblast"),
            GeocodingSearchItem("Новосибирск", mapOf("ru" to "Новосибирск"), 55.0084, 82.9357, "RU", "Novosibirsk Oblast"),
            GeocodingSearchItem("Екатеринбург", mapOf("ru" to "Екатеринбург"), 56.8389, 60.6057, "RU", "Sverdlovsk Oblast"),
            GeocodingSearchItem("Казань", mapOf("ru" to "Казань"), 55.8304, 49.0661, "RU", "Tatarstan"),
            GeocodingSearchItem("Сочи", mapOf("ru" to "Сочи"), 43.6028, 39.7342, "RU", "Krasnodar Krai"),
            GeocodingSearchItem("Владивосток", mapOf("ru" to "Владивосток"), 43.1198, 131.8869, "RU", "Primorsky Krai")
        )

        return dbCities.filter {
            it.name.contains(query, ignoreCase = true) ||
            (it.localNames?.get("ru")?.contains(query, ignoreCase = true) == true)
        }
    }

    // Generator: Current Weather Demo
    private fun generateMockCurrentWeather(
        lat: Double,
        lon: Double,
        units: String,
        lang: String,
        cacheId: String
    ): WeatherResponse {
        // Find matching name or default
        val localizedName = when {
            cacheId == "current_gps" -> "Текущая геопозиция"
            lat in 55.7..55.8 && lon in 37.5..37.7 -> "Москва"
            lat in 59.9..60.0 && lon in 30.2..30.4 -> "Санкт-Петербург"
            lat in 43.5..43.7 && lon in 39.6..39.8 -> "Сочи"
            else -> cacheId.substringBefore(",")
        }

        val baseTemp = when {
            lat > 55 -> 14.5 // Cooler
            lat < 45 -> 24.2 // Warmer (Sochi etc)
            else -> 19.8
        }

        // Adjust temp slightly depending on selected unit (Api expects units specification)
        val finalTemp = if (units == "imperial") (baseTemp * 9 / 5) + 32 else baseTemp
        val feelsLike = finalTemp - 1.2
        val tempMin = finalTemp - 3.0
        val tempMax = finalTemp + 4.0

        val rDescription = if (lang == "ru") "переменная облачность" else "scattered clouds"

        return WeatherResponse(
            id = 2026,
            name = localizedName,
            coord = Coord(lat, lon),
            weather = listOf(
                WeatherCondition(
                    id = 802,
                    main = "Clouds",
                    description = rDescription,
                    icon = "03d"
                )
            ),
            main = MainData(
                temp = finalTemp,
                feelsLike = feelsLike,
                tempMin = tempMin,
                tempMax = tempMax,
                pressure = 1012,
                humidity = 58
            ),
            wind = WindData(
                speed = 4.2,
                deg = 240
            ),
            sys = SysData(
                country = "RU",
                sunrise = System.currentTimeMillis() / 1000 - 18000,
                sunset = System.currentTimeMillis() / 1000 + 18000
            ),
            dt = System.currentTimeMillis() / 1000
        )
    }

    // Generator: Forecast Demo
    private fun generateMockForecast(
        lat: Double,
        lon: Double,
        units: String,
        lang: String
    ): ForecastResponse {
        val baseTemp = if (lat > 55) 14.5 else if (lat < 45) 24.2 else 19.8
        val listItems = ArrayList<ForecastItem>()

        val descriptionsRu = listOf("пасмурно", "легкий дождь", "ясно", "переменная облачность", "небольшая морось")
        val descriptionsEn = listOf("overcast clouds", "light rain", "clear sky", "few clouds", "light drizzle")
        val icons = listOf("04d", "10d", "01d", "02d", "09d")

        // 5 forecast points (days ahead)
        for (i in 1..5) {
            val dayTemp = baseTemp + (i % 3 - 1) * 2.5
            val finalTemp = if (units == "imperial") (dayTemp * 9 / 5) + 32 else dayTemp

            val descIdx = Math.abs((lat.toInt() + i)) % icons.size
            val currentDesc = if (lang == "ru") descriptionsRu[descIdx] else descriptionsEn[descIdx]
            val icon = icons[descIdx]

            listItems.add(
                ForecastItem(
                    dt = System.currentTimeMillis() / 1000 + (i * 86400),
                    main = MainData(
                        temp = finalTemp,
                        feelsLike = finalTemp - 0.8,
                        tempMin = finalTemp - 2.0,
                        tempMax = finalTemp + 2.0,
                        pressure = 1011 + i,
                        humidity = 60 + i * 2
                    ),
                    weather = listOf(
                        WeatherCondition(
                            id = 800 + i,
                            main = if (icon == "01d") "Clear" else if (icon == "10d") "Rain" else "Clouds",
                            description = currentDesc,
                            icon = icon
                        )
                    ),
                    wind = WindData(3.0 + i * 0.5, 140 + i * 20),
                    dtTxt = "2026-06-0${i} 12:00:00"
                )
            )
        }

        return ForecastResponse(
            list = listItems,
            city = CityData(2026, "Погода", "RU", 10800, 0, 0)
        )
    }
}
