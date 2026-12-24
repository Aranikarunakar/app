package com.example.ui.screens

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AppStrings
import com.example.data.WeatherService
import com.example.model.AppLanguage
import com.example.model.CropReminder
import com.example.model.DiseaseAlert
import com.example.model.DiseaseScan
import com.example.model.FarmerProfile
import com.example.model.UserProfile
import com.example.ui.components.ManaCard
import com.example.ui.components.SectionTitle
import com.example.ui.components.StatusBadge
import com.example.ui.theme.LeafSecondaryContainer
import com.example.ui.theme.SunAmber
import com.example.ui.theme.WaterBlue
import com.example.ui.theme.WaterContainer
import com.example.viewmodel.WeatherUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun DashboardScreen(
    farmerProfile: FarmerProfile?,
    profile: UserProfile?,
    language: AppLanguage,
    weatherState: WeatherUiState,
    recentScans: List<DiseaseScan>,
    alerts: List<DiseaseAlert>,
    reminders: List<CropReminder>,
    onOpenLeafScan: () -> Unit,
    onOpenWeather: () -> Unit,
    onOpenIrrigation: () -> Unit,
    onOpenFertilizer: () -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenProfit: () -> Unit,
    onOpenShops: () -> Unit,
    onOpenMarket: () -> Unit,
    onOpenAlerts: () -> Unit,
    onOpenAssistant: () -> Unit,
    onRefreshWeather: () -> Unit,
) {
    val isTe = language == AppLanguage.TE
    val strings = remember(language) { AppStrings.forLanguage(language) }
    val dateLabel = remember {
        SimpleDateFormat("EEE, dd MMM yyyy", Locale.getDefault()).format(Date())
    }
    val rawName = farmerProfile?.farmerName?.ifBlank { null }
        ?: profile?.fullName?.ifBlank { null }
        ?: "Farmer"
    val farmerName = rawName.substringBefore(" ").ifBlank { rawName }
    val locationLabel = when {
        !farmerProfile?.district.isNullOrBlank() && !farmerProfile?.state.isNullOrBlank() ->
            "${farmerProfile?.district}, ${farmerProfile?.state}"
        !farmerProfile?.district.isNullOrBlank() -> farmerProfile?.district.orEmpty()
        !profile?.village.isNullOrBlank() -> profile?.village.orEmpty()
        else -> "ManaForm Field"
    }
    val pendingReminders = reminders.count { !it.completed }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Hero Welcome Banner with sunlit farmland image
        item {
            Surface(
                shape = RoundedCornerShape(26.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(178.dp),
                shadowElevation = 2.dp
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Image(
                        painter = painterResource(id = R.drawable.img_hero_farm),
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    colorStops = arrayOf(
                                        0.0f to Color(0xD90E381E),
                                        0.6f to Color(0x99134627),
                                        1.0f to Color(0x44134627),
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color(0x40FFFFFF)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Default.LocationOn,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = locationLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            IconButton(
                                onClick = onOpenAlerts,
                                modifier = Modifier.testTag("dashboard_alerts_button")
                            ) {
                                Box {
                                    Icon(
                                        Icons.Default.Notifications,
                                        contentDescription = "Disease Alerts",
                                        tint = Color.White
                                    )
                                    if (alerts.isNotEmpty() || pendingReminders > 0) {
                                        Box(
                                            modifier = Modifier
                                                .size(9.dp)
                                                .clip(CircleShape)
                                                .background(SunAmber)
                                                .align(Alignment.TopEnd)
                                        )
                                    }
                                }
                            }
                        }

                        Column {
                            Text(
                                text = "${strings.greetingPrefix}, $farmerName",
                                style = MaterialTheme.typography.headlineLarge,
                                color = Color.White
                            )
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = dateLabel,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xE6FFFFFF)
                            )
                        }
                    }
                }
            }
        }

        // 2. Live Weather Summary Card (Open-Meteo)
        item {
            ManaCard(
                onClick = onOpenWeather,
                modifier = Modifier.testTag("dashboard_weather_card")
            ) {
                when (weatherState) {
                    is WeatherUiState.Loading -> {
                        Row(
                            modifier = Modifier.padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = strings.loadingWeather,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                    is WeatherUiState.Error -> {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = strings.weatherLabel,
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = weatherState.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = onRefreshWeather) {
                                Icon(Icons.Default.Refresh, contentDescription = "Retry weather")
                            }
                        }
                    }
                    is WeatherUiState.Success -> {
                        val w = weatherState.report
                        Column(modifier = Modifier.padding(18.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(46.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(WaterContainer),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = if (w.rainProbability >= 50) Icons.Default.Cloud else Icons.Default.WbSunny,
                                            contentDescription = null,
                                            tint = if (w.rainProbability >= 50) WaterBlue else SunAmber,
                                            modifier = Modifier.size(26.dp)
                                        )
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column {
                                        Text(
                                            text = "${w.currentTempC.toInt()}°C",
                                            style = MaterialTheme.typography.headlineMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = WeatherService.weatherCodeToLabel(w.weatherCode, isTe),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = w.locationLabel,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${w.sourceName} · ${w.updatedAtLabel}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Spacer(Modifier.height(14.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                WeatherChip(Icons.Default.WaterDrop, strings.humidityLabel, "${w.humidityPercent}%")
                                WeatherChip(Icons.Default.Cloud, strings.rainLabel, "${w.rainProbability}%")
                                WeatherChip(Icons.Default.Air, strings.windLabel, "${w.windSpeedKmh.toInt()} km/h")
                            }
                        }
                    }
                }
            }
        }

        // 3. Featured AI Leaf Disease Scan Shortcut Card
        item {
            ManaCard(
                onClick = onOpenLeafScan,
                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                modifier = Modifier.testTag("dashboard_leaf_scan_card")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_leaf_scan_card),
                        contentDescription = "Scan crop leaf",
                        modifier = Modifier
                            .size(92.dp)
                            .clip(RoundedCornerShape(16.dp)),
                        contentScale = ContentScale.Crop
                    )
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        StatusBadge(
                            label = strings.aiLeafScanBadge,
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = strings.checkLeafHealth,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = strings.checkLeafDesc,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                            maxLines = 2
                        )
                    }
                    Icon(
                        imageVector = Icons.Default.CameraAlt,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(start = 6.dp).size(26.dp)
                    )
                }
            }
        }

        // 4. Quick Farming Tools Grid (2 rows x 3 cols)
        item {
            SectionTitle(title = strings.smartFarmTools)
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickToolTile(
                    icon = Icons.Default.WaterDrop,
                    label = strings.toolIrrigation,
                    tint = WaterBlue,
                    bg = WaterContainer,
                    onClick = onOpenIrrigation,
                    modifier = Modifier.weight(1f).testTag("tool_irrigation")
                )
                QuickToolTile(
                    icon = Icons.Default.Science,
                    label = strings.toolFertilizer,
                    tint = MaterialTheme.colorScheme.primary,
                    bg = LeafSecondaryContainer,
                    onClick = onOpenFertilizer,
                    modifier = Modifier.weight(1f).testTag("tool_fertilizer")
                )
                QuickToolTile(
                    icon = Icons.Default.CalendarMonth,
                    label = strings.toolCalendar,
                    tint = SunAmber,
                    bg = MaterialTheme.colorScheme.tertiaryContainer,
                    onClick = onOpenCalendar,
                    modifier = Modifier.weight(1f).testTag("tool_calendar")
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickToolTile(
                    icon = Icons.Default.Calculate,
                    label = strings.toolProfit,
                    tint = MaterialTheme.colorScheme.primary,
                    bg = LeafSecondaryContainer,
                    onClick = onOpenProfit,
                    modifier = Modifier.weight(1f).testTag("tool_profit")
                )
                QuickToolTile(
                    icon = Icons.Default.TrendingUp,
                    label = strings.toolMarket,
                    tint = SunAmber,
                    bg = MaterialTheme.colorScheme.tertiaryContainer,
                    onClick = onOpenMarket,
                    modifier = Modifier.weight(1f).testTag("tool_market")
                )
                QuickToolTile(
                    icon = Icons.Default.Storefront,
                    label = strings.toolShops,
                    tint = WaterBlue,
                    bg = WaterContainer,
                    onClick = onOpenShops,
                    modifier = Modifier.weight(1f).testTag("tool_shops")
                )
            }
        }

        // 5. Regional Verified Disease Alert (if any)
        if (alerts.isNotEmpty()) {
            item {
                val top = alerts.first()
                ManaCard(
                    onClick = onOpenAlerts,
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.6f)
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.Warning,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${top.cropName} · ${top.diseaseName}",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                            Text(
                                text = "${top.locationLabel} · ${top.alertDateIso}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.8f)
                            )
                        }
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                    }
                }
            }
        }

        // 6. Ask AI Assistant Banner
        item {
            ManaCard(
                onClick = onOpenAssistant,
                modifier = Modifier.testTag("dashboard_assistant_card")
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_manaform_logo_fg),
                            contentDescription = null,
                            tint = Color.Unspecified,
                            modifier = Modifier.size(44.dp).clip(CircleShape)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.askAiTitle,
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = strings.askAiDesc,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        // 7. Recent Leaf Scans Preview
        if (recentScans.isNotEmpty()) {
            item {
                SectionTitle(title = strings.recentScansTitle)
                Spacer(Modifier.height(8.dp))
                recentScans.take(3).forEach { scan ->
                    ManaCard(modifier = Modifier.padding(bottom = 8.dp)) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${scan.cropName} — ${scan.diseaseName}",
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${scan.confidencePercent.toInt()}% match",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            StatusBadge(
                                label = when {
                                    scan.healthy -> strings.statusHealthy
                                    scan.uncertain -> strings.statusUncertain
                                    else -> strings.statusDetected
                                },
                                containerColor = when {
                                    scan.healthy -> MaterialTheme.colorScheme.primaryContainer
                                    scan.uncertain -> MaterialTheme.colorScheme.surfaceVariant
                                    else -> MaterialTheme.colorScheme.tertiaryContainer
                                },
                                contentColor = when {
                                    scan.healthy -> MaterialTheme.colorScheme.onPrimaryContainer
                                    scan.uncertain -> MaterialTheme.colorScheme.onSurfaceVariant
                                    else -> MaterialTheme.colorScheme.onTertiaryContainer
                                }
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun WeatherChip(icon: ImageVector, label: String, value: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.width(5.dp))
        Column {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold))
        }
    }
}

@Composable
private fun QuickToolTile(
    icon: ImageVector,
    label: String,
    tint: Color,
    bg: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(92.dp),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(bg),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.height(7.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
