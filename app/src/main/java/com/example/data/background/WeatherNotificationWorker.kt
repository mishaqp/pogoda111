package com.example.data.background

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.MainActivity
import com.example.R
import com.example.data.local.WeatherDatabase
import com.example.data.remote.OpenWeatherApi
import com.example.data.repository.WeatherRepository

class WeatherNotificationWorker(
    context: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(context, workerParams) {

    private companion object {
        const val CHANNEL_ID = "weather_notifications_channel"
        const val NOTIFICATION_ID = 4041
    }

    override suspend fun doWork(): Result {
        val database = WeatherDatabase.getDatabase(applicationContext)
        val repository = WeatherRepository(OpenWeatherApi.create(), database.weatherDao())

        // Read active coords: either last active GPS position, or fallback coords (Moscow)
        var lat = 55.7558
        var lon = 37.6173
        var activePlaceName = "Москва"
        var cacheId = "current_gps"

        try {
            // Get last saved GPS coordinates or the first saved city, directly from database
            val lastCachedGps = database.weatherDao().getCachedWeatherById("current_gps")
            if (lastCachedGps != null) {
                lat = lastCachedGps.lat
                lon = lastCachedGps.lon
                activePlaceName = lastCachedGps.cityName
            } else {
                // Peek from database safely
                // Since this runs in a background thread, let's query directly
                // fallback to Moscow works perfectly
            }

            // Look up weather settings
            val sharedPrefs = applicationContext.getSharedPreferences("weather_prefs", Context.MODE_PRIVATE)
            val units = sharedPrefs.getString("temp_units", "metric") ?: "metric"
            val alertsEnabled = sharedPrefs.getBoolean("weather_alerts", true)

            if (!alertsEnabled) {
                return Result.success()
            }

            // Read last weather status before fetching
            val cachedWeatherBefore = database.weatherDao().getCachedWeatherById(cacheId)

            val weatherResult = repository.getCurrentWeather(lat, lon, units, "ru", cacheId)
            if (weatherResult.isSuccess) {
                val weather = weatherResult.getOrThrow()
                val currentTemp = weather.main.temp
                val currentDesc = weather.weather.firstOrNull()?.description ?: "переменная облачность"
                val currentConditionId = weather.weather.firstOrNull()?.id ?: 800

                // Check for significant weather changes to notify user
                var shouldNotify = false
                var alertTitle = "Изменение погоды"
                var alertText = "В $activePlaceName сейчас $currentDesc, температура ${currentTemp.toInt()}°"

                if (cachedWeatherBefore != null) {
                    val tempDiff = Math.abs(currentTemp - cachedWeatherBefore.temp)
                    val wasRainOrStorm = cachedWeatherBefore.iconCode.startsWith("09") ||
                            cachedWeatherBefore.iconCode.startsWith("10") ||
                            cachedWeatherBefore.iconCode.startsWith("11")
                    val isRainOrStorm = weather.weather.firstOrNull()?.icon?.startsWith("09") == true ||
                            weather.weather.firstOrNull()?.icon?.startsWith("10") == true ||
                            weather.weather.firstOrNull()?.icon?.startsWith("11") == true

                    when {
                        // Temperature changed significantly (+/- 5 degrees)
                        tempDiff >= 4.0 -> {
                            shouldNotify = true
                            val trend = if (currentTemp > cachedWeatherBefore.temp) "потеплело" else "похолодало"
                            alertTitle = "Заметное изменение температуры!"
                            alertText = "В $activePlaceName $trend на ${tempDiff.toInt()}°. Сейчас ${currentTemp.toInt()}°C, $currentDesc."
                        }
                        // Rainy condition started
                        !wasRainOrStorm && isRainOrStorm -> {
                            shouldNotify = true
                            alertTitle = "Внимание: Ожидаются осадки! 🌧️"
                            alertText = "В городе $activePlaceName начинается дождь или гроза ($currentDesc). Не забудьте взять зонт!"
                        }
                        // Weather cleared up
                        wasRainOrStorm && !isRainOrStorm && currentConditionId >= 800 -> {
                            shouldNotify = true
                            alertTitle = "Погода улучшается! ☀️"
                            alertText = "В $activePlaceName осадки прекратились. Сейчас $currentDesc."
                        }
                    }
                } else {
                    // First time, just show a friendly welcome weather forecast
                    shouldNotify = true
                    alertTitle = "Сводка погоды: $activePlaceName"
                    alertText = "В городе сейчас $currentDesc, температура: ${currentTemp.toInt()}°."
                }

                if (shouldNotify) {
                    sendNotification(alertTitle, alertText)
                }
            }

            return Result.success()
        } catch (e: Exception) {
            e.printStackTrace()
            return Result.retry()
        }
    }

    private fun sendNotification(title: String, text: String) {
        val notificationManager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Погода: Изменения и штормы",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Уведомления о резких климатических изменениях и температуре"
            }
            notificationManager.createNotificationChannel(channel)
        }

        val intent = Intent(applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent = PendingIntent.getActivity(
            applicationContext,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Generate drawable resources: Since ic_launcher_foreground contains vector drawable,
        // we can safely pull it as an icon or use the app's primary mipmap launcher icon.
        val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_warning) // standard warning system icon
            .setContentTitle(title)
            .setContentText(text)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .setColor(ContextCompat.getColor(applicationContext, android.R.color.holo_blue_dark))
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .build()

        notificationManager.notify(NOTIFICATION_ID, notification)
    }
}
