package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface WeatherDao {

    // Saved Cities
    @Query("SELECT * FROM saved_cities WHERE isUserLocation = 0 ORDER BY timestamp DESC")
    fun getSavedCities(): Flow<List<SavedCity>>

    @Query("SELECT * FROM saved_cities WHERE isUserLocation = 1 LIMIT 1")
    fun getUserLocation(): Flow<SavedCity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCity(city: SavedCity)

    @Query("DELETE FROM saved_cities WHERE id = :cityId")
    suspend fun deleteCity(cityId: String)

    // Cached Weather
    @Query("SELECT * FROM cached_weather WHERE id = :id")
    suspend fun getCachedWeatherById(id: String): CachedWeather?

    @Query("SELECT * FROM cached_weather WHERE id = :id")
    fun getCachedWeatherFlow(id: String): Flow<CachedWeather?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCachedWeather(weather: CachedWeather)
}
