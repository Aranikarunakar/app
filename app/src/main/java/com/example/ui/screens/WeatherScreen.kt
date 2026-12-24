package com.example.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.WbTwilight
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.WeatherService
import com.example.model.AppLanguage
import com.example.model.WeatherLocation
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ManaCard
import com.example.ui.components.NoticeBanner
import com.example.ui.components.SectionTitle
import com.example.ui.components.SubScreenHeader
import com.example.ui.theme.SunAmber
import com.example.ui.theme.WaterBlue
import com.example.viewmodel.WeatherUiState
import com.google.android.gms.location.LocationServices

@SuppressLint("MissingPermission")
@Composable
fun WeatherScreen(
    language: AppLanguage,
    weatherState: WeatherUiState,
    searchResults: List<WeatherLocation>,
    onSearchLocations: (String) -> Unit,
    onSelectLocation: (WeatherLocation) -> Unit,
    onClearSearch: () -> Unit,
    onRefresh: () -> Unit,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val isTe = language == AppLanguage.TE
    var searchQuery by remember { mutableStateOf("") }

    fun fetchGpsLocation() {
        try {
            val client = LocationServices.getFusedLocationProviderClient(context)
            client.lastLocation.addOnSuccessListener { loc ->
                if (loc != null) {
                    onSelectLocation(WeatherLocation("My Location", "", loc.latitude, loc.longitude))
                }
            }
        } catch (_: Exception) { }
    }

    val locationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        if (perms[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        ) {
            fetchGpsLocation()
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        SubScreenHeader(
            title = if (isTe) "వాతావరణ నివేదిక" else "Weather Report",
            subtitle = "Live forecast via Open-Meteo",
            onBack = onBack,
            trailing = {
                IconButton(
                    onClick = {
                        val hasFine = ContextCompat.checkSelfPermission(
                            context, Manifest.permission.ACCESS_FINE_LOCATION
                        ) == PackageManager.PERMISSION_GRANTED
                        if (hasFine) fetchGpsLocation()
                        else locationLauncher.launch(
                            arrayOf(
                                Manifest.permission.ACCESS_FINE_LOCATION,
                                Manifest.permission.ACCESS_COARSE_LOCATION
                            )
                        )
                    },
                    modifier = Modifier.testTag("weather_gps_button")
                ) {
                    Icon(Icons.Default.MyLocation, contentDescription = "Use GPS location")
                }
                IconButton(onClick = onRefresh, modifier = Modifier.testTag("weather_refresh_button")) {
                    Icon(Icons.Default.Refresh, contentDescription = "Refresh weather")
                }
            }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Search village/town
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = {
                        searchQuery = it
                        onSearchLocations(it)
                    },
                    placeholder = { Text(if (isTe) "గ్రామం లేదా పట్టణం వెతకండి..." else "Search village or city...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().testTag("weather_location_search")
                )
                if (searchResults.isNotEmpty()) {
                    Spacer(Modifier.height(6.dp))
                    ManaCard {
                        Column(modifier = Modifier.padding(vertical = 4.dp)) {
                            searchResults.forEach { loc ->
                                Surface(
                                    onClick = {
                                        onSelectLocation(loc)
                                        searchQuery = ""
                                        onClearSearch()
                                    },
                                    color = Color.Transparent,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                                        Text(loc.name, style = MaterialTheme.typography.titleSmall)
                                        if (loc.region.isNotBlank()) {
                                            Text(
                                                loc.region,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            when (weatherState) {
                is WeatherUiState.Loading -> {
                    item {
                        Box(
                            modifier = Modifier.fillMaxWidth().padding(48.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator()
                        }
                    }
                }
                is WeatherUiState.Error -> {
                    item {
                        EmptyStateView(
                            icon = Icons.Default.Cloud,
                            title = if (isTe) "వాతావరణం లోడ్ కాలేదు" else "Weather Unavailable",
                            description = weatherState.message,
                            action = {
                                Button(onClick = onRefresh) {
                                    Text(if (isTe) "మళ్లీ ప్రయత్నించండి" else "Retry")
                                }
                            }
                        )
                    }
                }
                is WeatherUiState.Success -> {
                    val w = weatherState.report
                    item {
                        Surface(
                            shape = RoundedCornerShape(26.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .background(
                                        Brush.linearGradient(
                                            colors = listOf(Color(0xFF154B6B), Color(0xFF174D32))
                                        )
                                    )
                                    .padding(22.dp)
                            ) {
                                Text(
                                    text = w.locationLabel,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color(0xFFF9FBF7)
                                )
                                Spacer(Modifier.height(6.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column {
                                        Text(
                                            text = "${w.currentTempC.toInt()}°C",
                                            style = MaterialTheme.typography.displayLarge.copy(fontWeight = FontWeight.Bold),
                                            color = Color.White
                                        )
                                        Text(
                                            text = WeatherService.weatherCodeToLabel(w.weatherCode, isTe),
                                            style = MaterialTheme.typography.titleSmall,
                                            color = Color(0xFFF9FBF7)
                                        )
                                    }
                                    Icon(
                                        imageVector = if (w.rainProbability >= 50) Icons.Default.Cloud else Icons.Default.WbSunny,
                                        contentDescription = null,
                                        tint = if (w.rainProbability >= 50) Color(0xFFB3E5FC) else Color(0xFFFFD54F),
                                        modifier = Modifier.size(64.dp)
                                    )
                                }
                                Spacer(Modifier.height(14.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    HeroMetric(Icons.Default.Thermostat, if (isTe) "అనిపించేది" else "Feels like", "${w.feelsLikeC.toInt()}°C")
                                    HeroMetric(Icons.Default.WaterDrop, if (isTe) "తేమ" else "Humidity", "${w.humidityPercent}%")
                                    HeroMetric(Icons.Default.Air, if (isTe) "గాలి" else "Wind", "${w.windSpeedKmh.toInt()} km/h")
                                }
                                Spacer(Modifier.height(12.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    HeroMetric(Icons.Default.WbTwilight, if (isTe) "సూర్యోదయం" else "Sunrise", w.sunrise)
                                    HeroMetric(Icons.Default.WbTwilight, if (isTe) "సూర్యాస్తమయం" else "Sunset", w.sunset)
                                    HeroMetric(Icons.Default.Cloud, if (isTe) "వర్షం" else "Rain", "${w.rainProbability}%")
                                }
                                Spacer(Modifier.height(12.dp))
                                Text(
                                    text = "Source: ${w.sourceName} · Updated ${w.updatedAtLabel}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFF0F6F2)
                                )
                            }
                        }
                    }

                    // Farm advisories
                    item {
                        SectionTitle(title = if (isTe) "వ్యవసాయ వాతావరణ సలహాలు" else "Farming Advisories")
                        Spacer(Modifier.height(8.dp))
                        WeatherService.farmAdvisories(w, isTe).forEach { tip ->
                            NoticeBanner(
                                icon = Icons.Default.Eco,
                                text = tip,
                                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(bottom = 8.dp)
                            )
                        }
                    }

                    // Hourly forecast
                    item {
                        SectionTitle(title = if (isTe) "గంటలవారీ అంచనా" else "Hourly Forecast")
                        Spacer(Modifier.height(8.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(w.hourly.take(12)) { h ->
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    tonalElevation = 1.dp,
                                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(h.timeLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Spacer(Modifier.height(6.dp))
                                        Icon(
                                            imageVector = if (h.rainProbability >= 50) Icons.Default.Cloud else Icons.Default.WbSunny,
                                            contentDescription = null,
                                            tint = if (h.rainProbability >= 50) WaterBlue else SunAmber,
                                            modifier = Modifier.size(22.dp)
                                        )
                                        Spacer(Modifier.height(6.dp))
                                        Text("${h.temperatureC.toInt()}°", style = MaterialTheme.typography.titleSmall)
                                        Text("${h.rainProbability}%", style = MaterialTheme.typography.labelSmall, color = WaterBlue)
                                    }
                                }
                            }
                        }
                    }

                    // 7-Day forecast
                    item {
                        SectionTitle(title = if (isTe) "7-రోజుల అంచనా" else "7-Day Forecast")
                        Spacer(Modifier.height(8.dp))
                        ManaCard {
                            Column(modifier = Modifier.padding(14.dp)) {
                                w.daily.forEachIndexed { idx, d ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            d.dayLabel,
                                            style = MaterialTheme.typography.titleSmall,
                                            modifier = Modifier.width(60.dp)
                                        )
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = if (d.rainProbability >= 50) Icons.Default.Cloud else Icons.Default.WbSunny,
                                                contentDescription = null,
                                                tint = if (d.rainProbability >= 50) WaterBlue else SunAmber,
                                                modifier = Modifier.size(20.dp)
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                "${d.rainProbability}%",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = WaterBlue,
                                                modifier = Modifier.width(36.dp)
                                            )
                                        }
                                        Text(
                                            "${d.minTempC.toInt()}° / ${d.maxTempC.toInt()}°C",
                                            style = MaterialTheme.typography.titleSmall
                                        )
                                    }
                                    if (idx < w.daily.lastIndex) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(1.dp)
                                                .background(MaterialTheme.colorScheme.outlineVariant)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}

@Composable
private fun HeroMetric(icon: ImageVector, label: String, value: String) {
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = Color(0xCCFFFFFF), modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(4.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = Color(0xCCFFFFFF))
        }
        Text(value, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = Color.White)
    }
}
