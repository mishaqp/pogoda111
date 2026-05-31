package com.example

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.example.data.background.WeatherNotificationWorker
import com.example.data.local.WeatherDatabase
import com.example.data.remote.OpenWeatherApi
import com.example.data.repository.WeatherRepository
import com.example.ui.screens.WeatherScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.viewmodel.WeatherViewModel
import com.example.viewmodel.WeatherViewModelFactory
import com.google.android.gms.location.LocationServices
import java.util.concurrent.TimeUnit

class MainActivity : ComponentActivity() {

    private val db by lazy { WeatherDatabase.getDatabase(applicationContext) }
    private val api by lazy { OpenWeatherApi.create() }
    private val repository by lazy { WeatherRepository(api, db.weatherDao()) }
    private val sharedPrefs by lazy { getSharedPreferences("weather_prefs", Context.MODE_PRIVATE) }

    private val viewModel: WeatherViewModel by viewModels {
        WeatherViewModelFactory(repository, sharedPrefs)
    }

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val coarseGranted = permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        val fineGranted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true
        val postNotificationsGranted = permissions[Manifest.permission.POST_NOTIFICATIONS] == true

        if (coarseGranted || fineGranted) {
            fetchCurrentLocation()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Schedule periodic weather metrics checks
        scheduleWeatherWorker()

        // Check and fetch initial GPS location if permitted
        if (hasLocationPermission()) {
            fetchCurrentLocation()
        } else {
            // Self-trigger permission dialogue for geolocation and alerts
            requestLocationAndNotificationsPermissions()
        }

        setContent {
            MyApplicationTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    WeatherScreen(
                        viewModel = viewModel,
                        onRequestLocationPermission = { requestLocationAndNotificationsPermissions() },
                        hasLocationPermission = hasLocationPermission()
                    )
                }
            }
        }
    }

    private fun hasLocationPermission(): Boolean {
        val coarse = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION)
        val fine = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
        return coarse == PackageManager.PERMISSION_GRANTED || fine == PackageManager.PERMISSION_GRANTED
    }

    private fun requestLocationAndNotificationsPermissions() {
        val permissions = mutableListOf(
            Manifest.permission.ACCESS_COARSE_LOCATION,
            Manifest.permission.ACCESS_FINE_LOCATION
        )
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            permissions.add(Manifest.permission.POST_NOTIFICATIONS)
        }
        requestPermissionLauncher.launch(permissions.toTypedArray())
    }

    private fun fetchCurrentLocation() {
        if (!hasLocationPermission()) return

        try {
            val fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)
            fusedLocationClient.lastLocation
                .addOnSuccessListener { location: Location? ->
                    if (location != null) {
                        val lat = location.latitude
                        val lon = location.longitude

                        // Spawn background address lookup
                        var cityName = "Текущая геопозиция"
                        var country = "RU"

                        try {
                            val geocoder = Geocoder(this, java.util.Locale.getDefault())
                            // Standard geocoding lookup
                            val addresses = geocoder.getFromLocation(lat, lon, 1)
                            if (!addresses.isNullOrEmpty()) {
                                cityName = addresses[0].locality 
                                    ?: addresses[0].subAdminArea 
                                    ?: addresses[0].adminArea 
                                    ?: "Текущая геопозиция"
                                country = addresses[0].countryCode ?: "RU"
                            }
                        } catch (e: Exception) {
                            e.printStackTrace()
                        }

                        // update view model and trigger cache
                        viewModel.syncGpsLocation(lat, lon, cityName, country)

                        // Trigger widget update broadcast so widget is synchronized
                        val updateWidgetIntent = Intent("com.example.ACTION_UPDATE_WIDGET").apply {
                            setPackage(packageName)
                        }
                        sendBroadcast(updateWidgetIntent)
                    }
                }
        } catch (e: SecurityException) {
            e.printStackTrace()
        }
    }

    private fun scheduleWeatherWorker() {
        val workRequest = PeriodicWorkRequestBuilder<WeatherNotificationWorker>(
            2, TimeUnit.HOURS
        ).build()

        WorkManager.getInstance(applicationContext).enqueueUniquePeriodicWork(
            "WeatherAlertsPeriodicWork",
            ExistingPeriodicWorkPolicy.KEEP,
            workRequest
        )
    }

    override fun onResume() {
        super.onResume()
        // Attempt to sync background updates whenever user opens the screen
        if (hasLocationPermission()) {
            fetchCurrentLocation()
        }
    }
}
