package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.drawBehind
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.local.SavedCity
import com.example.data.model.ForecastItem
import com.example.data.model.GeocodingSearchItem
import com.example.data.model.WeatherResponse
import com.example.viewmodel.WeatherUiState
import com.example.viewmodel.WeatherViewModel
import java.util.Locale

@OptIn(ExperimentalAnimationApi::class)
@Composable
fun WeatherScreen(
    viewModel: WeatherViewModel,
    onRequestLocationPermission: () -> Unit,
    hasLocationPermission: Boolean
) {
    val context = LocalContext.current
    val isDarkTheme by viewModel.isDarkTheme.collectAsStateWithLifecycle()
    val tempUnits by viewModel.tempUnits.collectAsStateWithLifecycle()
    val alertsEnabled by viewModel.alertsEnabled.collectAsStateWithLifecycle()
    val activeCityName by viewModel.activeCityName.collectAsStateWithLifecycle()
    val weatherUiState by viewModel.weatherUiState.collectAsStateWithLifecycle()
    val savedCities by viewModel.savedCities.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val searchResults by viewModel.searchResults.collectAsStateWithLifecycle()
    val isSearchLoading by viewModel.isSearchLoading.collectAsStateWithLifecycle()

    var showSettingsState by remember { mutableStateOf(false) }
    var showSearchState by remember { mutableStateOf(false) }

    // Dynamic background selection (Elegant Dark theme matching HTML)
    val backgroundBrush = if (isDarkTheme) {
        Brush.verticalGradient(
            colors = listOf(
                Color(0x11, 0x13, 0x18, 0xFF), // bg-[#111318]
                Color(0x1B, 0x1D, 0x24, 0xFF), // Radial/Vertical Transition midpoint
                Color(0x11, 0x13, 0x18, 0xFF)
            )
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(
                Color(0xF0, 0xF4, 0xF9, 0xFF), // Sky-clean light background
                Color(0xE2, 0xE8, 0xF0, 0xFF),
                Color(0xFF, 0xFF, 0xFF, 0xFF)
            )
        )
    }

    val textPrimary = if (isDarkTheme) Color(0xE2, 0xE2, 0xE6, 0xFF) else Color(0x1E, 0x29, 0x3B, 0xFF)
    val textSecondary = if (isDarkTheme) Color(0x90, 0x90, 0x94, 0xFF) else Color(0x64, 0x74, 0x8B, 0xFF)
    val cardBackground = if (isDarkTheme) Color(0x1D, 0x1E, 0x24, 0xFF) else Color.White
    val cardBorder = if (isDarkTheme) Color(0x2F, 0x30, 0x36, 0xFF) else Color(0xE2, 0xE8, 0xF0, 0xFF)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundBrush)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header Action Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.LocationOn,
                        contentDescription = "Локация",
                        tint = if (isDarkTheme) Color(0xD1, 0xE4, 0xFF, 0xFF) else Color(0x1D, 0x7E, 0xE5, 0xFF),
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = activeCityName,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold,
                            color = textPrimary,
                            fontSize = 20.sp
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row {
                    IconButton(
                        onClick = { showSearchState = !showSearchState },
                        modifier = Modifier.testTag("search_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Поиск города",
                            tint = textPrimary
                        )
                    }
                    IconButton(
                        onClick = { showSettingsState = !showSettingsState },
                        modifier = Modifier.testTag("settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "Настройки",
                            tint = textPrimary
                        )
                    }
                }
            }

            // Status Bar / Notification Area from Elegant Dark theme
            if (alertsEnabled) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.Start,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .background(Color(0xFFD1E4FF), shape = RoundedCornerShape(50))
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .background(Color(0xFF00315C), shape = RoundedCornerShape(50))
                                .padding(horizontal = 6.dp, vertical = 1.dp)
                        ) {
                            Text(
                                text = "ALERT",
                                color = Color(0xFFD1E4FF),
                                fontSize = 9.sp,
                                fontWeight = FontWeight.ExtraBold,
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                        Text(
                            text = "Rain in 20m • Осадки под наблюдением",
                            color = Color(0xFF00315C),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = showSearchState,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                SearchSection(
                    query = searchQuery,
                    onQueryChange = { viewModel.updateSearchQuery(it) },
                    searchResults = searchResults,
                    isLoading = isSearchLoading,
                    onResultClick = {
                        viewModel.saveSearchedCity(it)
                        showSearchState = false
                    },
                    textPrimary = textPrimary,
                    textSecondary = textSecondary,
                    cardBackground = cardBackground,
                    cardBorder = cardBorder
                )
            }

            AnimatedVisibility(
                visible = showSettingsState,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                SettingsSection(
                    isDarkTheme = isDarkTheme,
                    onThemeToggle = { viewModel.toggleTheme(it) },
                    tempUnits = tempUnits,
                    onUnitsChange = { viewModel.updateUnits(it) },
                    alertsEnabled = alertsEnabled,
                    onAlertsToggle = { viewModel.updateAlertsEnabled(it) },
                    savedCities = savedCities,
                    onCitySelect = { city ->
                        viewModel.selectActiveLocation(city.lat, city.lon, city.name, city.id)
                        showSettingsState = false
                    },
                    onCityDelete = { id -> viewModel.deleteSavedCity(id) },
                    hasLocationPermission = hasLocationPermission,
                    onRequestPermission = onRequestLocationPermission,
                    textPrimary = textPrimary,
                    textSecondary = textSecondary,
                    cardBackground = cardBackground,
                    cardBorder = cardBorder
                )
            }

            // Demo notice banner when no key is entered in secrets
            if (viewModel.isDemoMode()) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF, 0xEE, 0xC3, 0xFF)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = "Демо режим",
                            tint = Color(0xCA, 0x8A, 0x04, 0xFF),
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Симуляция: Ключ OpenWeatherMap API не настроен в AI Studio. Отображается реалистичная интерактивная погода по координатам.",
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = Color(0x71, 0x3F, 0x12, 0xFF),
                                fontWeight = FontWeight.Medium,
                                fontSize = 11.sp
                            )
                        )
                    }
                }
            }

            // Weather Display State Router
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                when (val state = weatherUiState) {
                    is WeatherUiState.Loading -> {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(
                                color = if (isDarkTheme) Color(0x3D, 0x9B, 0xFF, 0xFF) else Color(0x1D, 0x7E, 0xE5, 0xFF)
                            )
                        }
                    }
                    is WeatherUiState.Success -> {
                        WeatherDashboard(
                            current = state.current,
                            forecastList = state.forecast.list,
                            tempUnits = tempUnits,
                            textPrimary = textPrimary,
                            textSecondary = textSecondary,
                            cardBackground = cardBackground,
                            cardBorder = cardBorder,
                            onRefresh = { viewModel.fetchWeatherForActiveLocation() }
                        )
                    }
                    is WeatherUiState.Error -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Default.Warning,
                                contentDescription = "Ошибка связи",
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(48.dp)
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "Ошибка получения погоды",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = textPrimary
                                )
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = state.message,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    color = textSecondary,
                                    textAlign = TextAlign.Center
                                )
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Button(
                                onClick = { viewModel.fetchWeatherForActiveLocation() },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isDarkTheme) Color(0x3D, 0x9B, 0xFF, 0xFF) else Color(0x1D, 0x7E, 0xE5, 0xFF)
                                )
                            ) {
                                Text("Повторить попытку")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SearchSection(
    query: String,
    onQueryChange: (String) -> Unit,
    searchResults: List<GeocodingSearchItem>,
    isLoading: Boolean,
    onResultClick: (GeocodingSearchItem) -> Unit,
    textPrimary: Color,
    textSecondary: Color,
    cardBackground: Color,
    cardBorder: Color
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        colors = CardDefaults.cardColors(containerColor = cardBackground),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, cardBorder)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("search_field"),
                placeholder = { Text("Поиск города (например: Сочи или Казань)") },
                leadingIcon = { Icon(Icons.Default.Search, "Поиск") },
                trailingIcon = {
                    if (isLoading) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    } else if (query.isNotEmpty()) {
                        IconButton(onClick = { onQueryChange("") }) {
                            Icon(Icons.Default.Close, "Очистить")
                        }
                    }
                },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = textPrimary,
                    unfocusedBorderColor = cardBorder,
                    focusedTextColor = textPrimary,
                    unfocusedTextColor = textPrimary
                )
            )

            Spacer(modifier = Modifier.height(8.dp))

            if (searchResults.isNotEmpty()) {
                Column {
                    Text(
                        text = "Найденные автозаполнения:",
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = textSecondary,
                            fontWeight = FontWeight.Bold
                        ),
                        modifier = Modifier.padding(vertical = 4.dp)
                    )
                    searchResults.forEach { result ->
                        val localName = result.localNames?.get("ru") ?: result.name
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onResultClick(result) }
                                .padding(vertical = 12.dp, horizontal = 4.dp)
                                .testTag("search_result_item"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    text = localName,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        color = textPrimary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                )
                                Text(
                                    text = "${result.country} | Шир: ${String.format("%.2f", result.lat)}, Долg: ${String.format("%.2f", result.lon)}",
                                    style = MaterialTheme.typography.bodySmall.copy(color = textSecondary)
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = "Выбрать",
                                tint = textSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        HorizontalDivider(color = cardBorder.copy(alpha = 0.5f))
                    }
                }
            } else if (query.length >= 2 && !isLoading) {
                Text(
                    text = "Ничего не найдено",
                    style = MaterialTheme.typography.bodyMedium.copy(color = textSecondary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 16.dp),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
fun SettingsSection(
    isDarkTheme: Boolean,
    onThemeToggle: (Boolean) -> Unit,
    tempUnits: String,
    onUnitsChange: (String) -> Unit,
    alertsEnabled: Boolean,
    onAlertsToggle: (Boolean) -> Unit,
    savedCities: List<SavedCity>,
    onCitySelect: (SavedCity) -> Unit,
    onCityDelete: (String) -> Unit,
    hasLocationPermission: Boolean,
    onRequestPermission: () -> Unit,
    textPrimary: Color,
    textSecondary: Color,
    cardBackground: Color,
    cardBorder: Color
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        colors = CardDefaults.cardColors(containerColor = cardBackground),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, cardBorder)
    ) {
        Column(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth()
        ) {
            Text(
                text = "Настройки и Управление:",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    color = textPrimary
                )
            )
            Spacer(modifier = Modifier.height(12.dp))

            // Dark Theme Toggle Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = if (isDarkTheme) "🌙" else "☀️",
                        fontSize = 18.sp,
                        modifier = Modifier.width(24.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Тёмное оформление",
                        style = MaterialTheme.typography.bodyMedium.copy(color = textPrimary)
                    )
                }
                Switch(
                    checked = isDarkTheme,
                    onCheckedChange = onThemeToggle,
                    modifier = Modifier.testTag("theme_switch")
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Metric units scale configuration
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "🌡️",
                        fontSize = 18.sp,
                        modifier = Modifier.width(24.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Единицы измерения",
                        style = MaterialTheme.typography.bodyMedium.copy(color = textPrimary)
                    )
                }

                Row {
                    Button(
                        onClick = { onUnitsChange("metric") },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (tempUnits == "metric") textPrimary else cardBorder
                        ),
                        shape = RoundedCornerShape(topStart = 8.dp, bottomStart = 8.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 2.dp),
                        modifier = Modifier
                            .height(32.dp)
                            .testTag("unit_metric_button")
                    ) {
                        Text("°C", color = if (tempUnits == "metric") cardBackground else textPrimary)
                    }
                    Button(
                        onClick = { onUnitsChange("imperial") },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (tempUnits == "imperial") textPrimary else cardBorder
                        ),
                        shape = RoundedCornerShape(topEnd = 8.dp, bottomEnd = 8.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 2.dp),
                        modifier = Modifier
                            .height(32.dp)
                            .testTag("unit_imperial_button")
                    ) {
                        Text("°F", color = if (tempUnits == "imperial") cardBackground else textPrimary)
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Background weather monitoring notification check
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "🔔",
                        fontSize = 18.sp,
                        modifier = Modifier.width(24.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "Уведомления об изменениях",
                            style = MaterialTheme.typography.bodyMedium.copy(color = textPrimary)
                        )
                        Text(
                            text = "Контроль осадков и скачков температур",
                            style = MaterialTheme.typography.bodySmall.copy(color = textSecondary, fontSize = 11.sp)
                        )
                    }
                }
                Switch(
                    checked = alertsEnabled,
                    onCheckedChange = onAlertsToggle,
                    modifier = Modifier.testTag("alerts_switch")
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // GPS location triggers
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Text(
                        text = "📍",
                        fontSize = 18.sp,
                        modifier = Modifier.width(24.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "Определение геопозиции по GPS",
                            style = MaterialTheme.typography.bodyMedium.copy(color = textPrimary)
                        )
                        Text(
                            text = if (hasLocationPermission) "Включено" else "Доступ закрыт",
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = if (hasLocationPermission) Color(0x34, 0xD3, 0x99, 0xFF) else Color(0xF8, 0x71, 0x71, 0xFF),
                                fontSize = 11.sp
                            )
                        )
                    }
                }

                if (!hasLocationPermission) {
                    Button(
                        onClick = onRequestPermission,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isDarkTheme) Color(0x3D, 0x9B, 0xFF, 0xFF) else Color(0x1D, 0x7E, 0xE5, 0xFF)
                        ),
                        modifier = Modifier
                            .height(32.dp)
                            .testTag("request_permission_button")
                    ) {
                        Text("Включить GPS", fontSize = 11.sp)
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider(color = cardBorder)
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "Избранные города:",
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.Bold,
                    color = textPrimary
                )
            )

            if (savedCities.isEmpty()) {
                Text(
                    text = "Нет добавленных городов. Воспользуйтесь поиском, чтобы закрепить.",
                    style = MaterialTheme.typography.bodyMedium.copy(color = textSecondary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    textAlign = TextAlign.Center
                )
            } else {
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(savedCities, key = { it.id }) { city ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = cardBorder),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .widthIn(min = 110.dp, max = 150.dp)
                                .clickable { onCitySelect(city) }
                                .testTag("saved_city_chip")
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = city.name,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            color = textPrimary,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(
                                        onClick = { onCityDelete(city.id) },
                                        modifier = Modifier
                                            .size(24.dp)
                                            .testTag("delete_city_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Delete,
                                            contentDescription = "Удалить",
                                            tint = Color(0xEF, 0x44, 0x44, 0xFF),
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = city.country,
                                    style = MaterialTheme.typography.bodySmall.copy(color = textSecondary)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun WeatherDashboard(
    current: WeatherResponse,
    forecastList: List<ForecastItem>,
    tempUnits: String,
    textPrimary: Color,
    textSecondary: Color,
    cardBackground: Color,
    cardBorder: Color,
    onRefresh: () -> Unit
) {
    val currentCondition = current.weather.firstOrNull()
    val desc = currentCondition?.description ?: "ясно"
    val temp = current.main.temp.toInt()
    val feelsLike = current.main.feelsLike.toInt()
    val highTemp = current.main.tempMax.toInt()
    val lowTemp = current.main.tempMin.toInt()

    val degreeSymbol = "°"

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("weather_dashboard_column"),
        contentPadding = PaddingValues(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Large Temperature and icon Callout
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                val iconCode = currentCondition?.icon ?: "01d"
                val iconUrl = "https://openweathermap.org/img/wn/$iconCode@4x.png"

                // Styled circular glow matching Design HTML opacity blur circle
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(140.dp)
                        .drawBehind {
                            drawCircle(
                                color = Color(0xFFD1E4FF).copy(alpha = 0.08f),
                                radius = this.size.width / 2f
                            )
                        }
                ) {
                    AsyncImage(
                        model = iconUrl,
                        contentDescription = desc,
                        modifier = Modifier
                            .size(120.dp)
                            .testTag("weather_large_icon")
                    )
                }

                // Styled thin display temperature matching tracking layout
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.testTag("current_temp_text_row")
                ) {
                    Text(
                        text = "$temp",
                        style = MaterialTheme.typography.displayLarge.copy(
                            color = textPrimary,
                            fontWeight = FontWeight.Light,
                            fontSize = 80.sp,
                            letterSpacing = (-2).sp
                        ),
                        modifier = Modifier.testTag("current_temp_text")
                    )
                    Text(
                        text = "°",
                        style = MaterialTheme.typography.displayLarge.copy(
                            color = Color(0xFFD1E4FF),
                            fontWeight = FontWeight.Normal,
                            fontSize = 32.sp
                        ),
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }

                Text(
                    text = desc.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString() },
                    style = MaterialTheme.typography.titleMedium.copy(
                        color = textPrimary,
                        fontWeight = FontWeight.SemiBold
                    ),
                    modifier = Modifier.testTag("weather_desc_text")
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = "Ощущается как: $feelsLike$degreeSymbol | Макс: $highTemp$degreeSymbol • Мин: $lowTemp$degreeSymbol",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = textSecondary,
                        fontWeight = FontWeight.Normal
                    ),
                    modifier = Modifier.testTag("weather_feels_like_text")
                )
            }
        }

        // Additional physical climate vectors
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Humidity card
                WeatherMetricItem(
                    title = "Влажность",
                    value = "${current.main.humidity}%",
                    iconString = "💧",
                    tint = Color(0x60, 0xA5, 0xFA, 0xFF),
                    modifier = Modifier.weight(1f),
                    cardBackground = cardBackground,
                    cardBorder = cardBorder,
                    textPrimary = textPrimary,
                    textSecondary = textSecondary
                )

                // Wind speed card
                val windSpeedLabel = if (tempUnits == "metric") "м/с" else "миль/ч"
                WeatherMetricItem(
                    title = "Ветер",
                    value = "${current.wind.speed} $windSpeedLabel",
                    iconString = "💨",
                    tint = Color(0x34, 0xD3, 0x99, 0xFF),
                    modifier = Modifier.weight(1f),
                    cardBackground = cardBackground,
                    cardBorder = cardBorder,
                    textPrimary = textPrimary,
                    textSecondary = textSecondary
                )

                // Air static pressure card
                val pressureHg = (current.main.pressure * 0.750062).toInt()
                WeatherMetricItem(
                    title = "Давление",
                    value = "$pressureHg мм",
                    iconString = "🧭",
                    tint = Color(0xFB, 0xBF, 0x24, 0xFF),
                    modifier = Modifier.weight(1f),
                    cardBackground = cardBackground,
                    cardBorder = cardBorder,
                    textPrimary = textPrimary,
                    textSecondary = textSecondary
                )
            }
        }

        // Forecast Title and Content Section
        item {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Прогноз на 5 дней:",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = textPrimary
                        )
                    )
                    IconButton(onClick = onRefresh, modifier = Modifier.size(32.dp)) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Обновить погоду",
                            tint = textPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                // Filter 5-day forecasts elegantly (8 measurements per 24 hours)
                val cleanForecast = forecastList.chunked(8).mapNotNull { it.firstOrNull() }

                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(cleanForecast) { item ->
                        ForecastCard(
                            item = item,
                            degreeSymbol = degreeSymbol,
                            cardBackground = cardBackground,
                            cardBorder = cardBorder,
                            textPrimary = textPrimary,
                            textSecondary = textSecondary
                        )
                    }
                }
            }
        }

        // Widget Mini Preview from Elegant Dark theme (pure craftsmanship showcase)
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Start
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .background(Color(0xFF, 0xD1, 0xE4, 0xFF), shape = RoundedCornerShape(50))
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Виджет экрана Домой (Android)".uppercase(),
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = textSecondary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            letterSpacing = 1.sp
                        )
                    )
                }

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onRefresh() },
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF, 0xD1, 0xE4, 0xFF))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "$temp$degreeSymbol",
                                style = MaterialTheme.typography.titleLarge.copy(
                                    color = Color(0x00, 0x31, 0x5C, 0xFF),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 24.sp
                                )
                            )
                            Text(
                                text = "${current.name} • ${desc.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString() }}",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = Color(0x00, 0x31, 0x5C, 0xFF),
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 11.sp
                                )
                            )
                        }
                        val iconCode = currentCondition?.icon ?: "01d"
                        val iconUrl = "https://openweathermap.org/img/wn/$iconCode@2x.png"
                        AsyncImage(
                            model = iconUrl,
                            contentDescription = desc,
                            modifier = Modifier.size(40.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun WeatherMetricItem(
    title: String,
    value: String,
    iconString: String,
    tint: Color,
    modifier: Modifier = Modifier,
    cardBackground: Color,
    cardBorder: Color,
    textPrimary: Color,
    textSecondary: Color
) {
    Card(
        modifier = modifier.testTag("metric_item_${title.lowercase()}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = cardBackground),
        border = BorderStroke(1.dp, cardBorder)
    ) {
        Column(
            modifier = Modifier
                .padding(12.dp)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = title.uppercase(),
                style = MaterialTheme.typography.bodySmall.copy(
                    color = textSecondary,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "$iconString $value",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    color = textPrimary,
                    fontSize = 14.sp
                )
            )
        }
    }
}

@Composable
fun ForecastCard(
    item: ForecastItem,
    degreeSymbol: String,
    cardBackground: Color,
    cardBorder: Color,
    textPrimary: Color,
    textSecondary: Color
) {
    val sdfSource = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.US)
    val sdfTarget = java.text.SimpleDateFormat("EEEE", java.util.Locale("ru"))
    val dayOfWeek = try {
        val date = sdfSource.parse(item.dtTxt ?: "")
        sdfTarget.format(date).replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString() }
    } catch (e: Exception) {
        val dtDate = java.util.Date(item.dt * 1000)
        sdfTarget.format(dtDate).replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString() }
    }

    val cond = item.weather.firstOrNull()
    val desc = cond?.description ?: "облачно"
    val iconCode = cond?.icon ?: "01d"
    val iconUrl = "https://openweathermap.org/img/wn/$iconCode@2x.png"

    Card(
        colors = CardDefaults.cardColors(containerColor = cardBackground),
        modifier = Modifier
            .width(115.dp)
            .testTag("forecast_day_card"),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, cardBorder)
    ) {
        Column(
            modifier = Modifier
                .padding(12.dp)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = dayOfWeek,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = FontWeight.Bold,
                    color = textPrimary,
                    fontSize = 13.sp
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            AsyncImage(
                model = iconUrl,
                contentDescription = desc,
                modifier = Modifier.size(48.dp)
            )

            Text(
                text = "${item.main.temp.toInt()}$degreeSymbol",
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontWeight = FontWeight.ExtraBold,
                    color = textPrimary
                )
            )

            Text(
                text = desc,
                style = MaterialTheme.typography.bodySmall.copy(
                    color = textSecondary,
                    fontSize = 10.sp,
                    textAlign = TextAlign.Center
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
