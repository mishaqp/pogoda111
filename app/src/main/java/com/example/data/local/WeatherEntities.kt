package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "saved_cities")
data class SavedCity(
    @PrimaryKey val id: String, // String representation formatted as "lat,lon" for uniqueness
    val name: String,
    val lat: Double,
    val lon: Double,
    val country: String,
    val state: String? = null,
    val isUserLocation: Boolean = false, // True if represents current GPS obtained location
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "cached_weather")
data class CachedWeather(
    @PrimaryKey val id: String, // "current_gps" or the formatted city coordinate "lat,lon"
    val cityName: String,
    val lat: Double,
    val lon: Double,
    val temp: Double,
    val tempMin: Double,
    val tempMax: Double,
    val feelsLike: Double,
    val description: String,
    val iconCode: String,
    val humidity: Int,
    val pressure: Int,
    val windSpeed: Double,
    val timestamp: Long = System.currentTimeMillis()
)
