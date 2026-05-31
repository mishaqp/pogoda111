package com.example.receiver

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.local.WeatherDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class WeatherWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val scope = CoroutineScope(Dispatchers.IO)
        scope.launch {
            val db = WeatherDatabase.getDatabase(context.applicationContext)
            val cached = db.weatherDao().getCachedWeatherById("current_gps")

            for (appWidgetId in appWidgetIds) {
                updateAppWidget(context, appWidgetManager, appWidgetId, cached)
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == "com.example.ACTION_UPDATE_WIDGET") {
            val appWidgetManager = AppWidgetManager.getInstance(context)
            val componentName = ComponentName(context, WeatherWidgetProvider::class.java)
            val appWidgetIds = appWidgetManager.getAppWidgetIds(componentName)

            val scope = CoroutineScope(Dispatchers.IO)
            scope.launch {
                val db = WeatherDatabase.getDatabase(context.applicationContext)
                val cached = db.weatherDao().getCachedWeatherById("current_gps")

                for (appWidgetId in appWidgetIds) {
                    updateAppWidget(context, appWidgetManager, appWidgetId, cached)
                }
            }
        }
    }

    private fun updateAppWidget(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        cached: com.example.data.local.CachedWeather?
    ) {
        val views = RemoteViews(context.packageName, R.layout.weather_widget_layout)

        if (cached != null) {
            val degreeSymbol = "°"
            views.setTextViewText(R.id.widget_city, cached.cityName)
            views.setTextViewText(R.id.widget_temp, "${cached.temp.toInt()}$degreeSymbol")
            views.setTextViewText(R.id.widget_desc, cached.description.replaceFirstChar {
                if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString()
            })

            val df = SimpleDateFormat("HH:mm", Locale.getDefault())
            val updateStr = "Обновлено в ${df.format(Date(cached.timestamp))}"
            views.setTextViewText(R.id.widget_time, updateStr)
        } else {
            views.setTextViewText(R.id.widget_city, "Погода")
            views.setTextViewText(R.id.widget_temp, "—")
            views.setTextViewText(R.id.widget_desc, "Нет данных. Откройте приложение")
            views.setTextViewText(R.id.widget_time, "")
        }

        // Intent to launch the main app when clicking on the widget elements
        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        views.setOnClickPendingIntent(R.id.widget_city, pendingIntent)
        views.setOnClickPendingIntent(R.id.widget_temp, pendingIntent)

        appWidgetManager.updateAppWidget(appWidgetId, views)
    }
}
