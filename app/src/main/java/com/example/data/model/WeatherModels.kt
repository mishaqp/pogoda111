package com.example.data.model

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class Coord(
    val lat: Double,
    val lon: Double
)

@JsonClass(generateAdapter = true)
data class WeatherCondition(
    val id: Int,
    val main: String,
    val description: String,
    val icon: String
)

@JsonClass(generateAdapter = true)
data class MainData(
    val temp: Double,
    @Json(name = "feels_like") val feelsLike: Double,
    @Json(name = "temp_min") val tempMin: Double,
    @Json(name = "temp_max") val tempMax: Double,
    val pressure: Int,
    val humidity: Int
)

@JsonClass(generateAdapter = true)
data class WindData(
    val speed: Double,
    val deg: Int
)

@JsonClass(generateAdapter = true)
data class SysData(
    val country: String?,
    val sunrise: Long?,
    val sunset: Long?
)

@JsonClass(generateAdapter = true)
data class WeatherResponse(
    val id: Long,
    val name: String,
    val coord: Coord,
    val weather: List<WeatherCondition>,
    val main: MainData,
    val wind: WindData,
    val sys: SysData,
    val dt: Long
)

@JsonClass(generateAdapter = true)
data class ForecastItem(
    val dt: Long,
    val main: MainData,
    val weather: List<WeatherCondition>,
    val wind: WindData,
    @Json(name = "dt_txt") val dtTxt: String?
)

@JsonClass(generateAdapter = true)
data class CityData(
    val id: Long,
    val name: String,
    val country: String,
    val timezone: Long,
    val sunrise: Long,
    val sunset: Long
)

@JsonClass(generateAdapter = true)
data class ForecastResponse(
    val list: List<ForecastItem>,
    val city: CityData
)

@JsonClass(generateAdapter = true)
data class GeocodingSearchItem(
    val name: String,
    @Json(name = "local_names") val localNames: Map<String, String>?,
    val lat: Double,
    val lon: Double,
    val country: String,
    val state: String?
)
