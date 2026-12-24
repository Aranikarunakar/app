package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddAlert
import androidx.compose.material.icons.filled.Agriculture
import androidx.compose.material.icons.filled.Grass
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.TrendingDown
import androidx.compose.material.icons.filled.TrendingFlat
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AgronomyCalculators
import com.example.model.AppLanguage
import com.example.model.CropReminder
import com.example.model.DiseaseAlert
import com.example.model.MarketPrice
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ManaCard
import com.example.ui.components.StatusBadge
import com.example.ui.components.SubScreenHeader
import com.example.ui.theme.AlertRed
import com.example.ui.theme.ForestPrimary
import com.example.ui.theme.SunAmber
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun CropCalendarScreen(
    language: AppLanguage,
    onAddReminder: (CropReminder) -> Unit,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)
    val isTe = language == AppLanguage.TE
    var selectedGuide by remember { mutableStateOf(AgronomyCalculators.cropGuides.first()) }
    val todayIso = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }

    Column(modifier = Modifier.fillMaxSize()) {
        SubScreenHeader(
            title = if (isTe) "పంట క్యాలెండర్" else "Crop Calendar",
            subtitle = "${selectedGuide.durationDays} days lifecycle",
            onBack = onBack
        )
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AgronomyCalculators.cropGuides.forEach { guide ->
                        FilterChip(
                            selected = guide.nameEn == selectedGuide.nameEn,
                            onClick = { selectedGuide = guide },
                            label = { Text(if (isTe) guide.nameTe else guide.nameEn) }
                        )
                    }
                }
            }

            items(selectedGuide.stages) { stage ->
                ManaCard {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isTe) stage.titleTe else stage.titleEn,
                                style = MaterialTheme.typography.titleMedium
                            )
                            StatusBadge(
                                label = stage.dayRange,
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = if (isTe) stage.activityTe else stage.activityEn,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = {
                                onAddReminder(
                                    CropReminder(
                                        cropName = selectedGuide.nameEn,
                                        stageTitle = stage.titleEn,
                                        activityTitle = "${stage.titleEn}: ${stage.activityEn.take(90)}",
                                        dueDateIso = todayIso,
                                        category = stage.category,
                                        completed = false,
                                        notes = stage.dayRange
                                    )
                                )
                            },
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.AddAlert, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text(if (isTe) "రిమైండర్ జోడించు" else "Add Reminder")
                        }
                    }
                }
            }

            item {
                ManaCard(containerColor = MaterialTheme.colorScheme.tertiaryContainer) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            if (isTe) "కోత సూచన" else "Harvest Guidance",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            if (isTe) selectedGuide.harvestTipTe else selectedGuide.harvestTipEn,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
            item { Spacer(Modifier.height(20.dp)) }
        }
    }
}

@Composable
fun NearbyShopsScreen(
    language: AppLanguage,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val isTe = language == AppLanguage.TE

    val categories = listOf(
        Triple("Fertilizer Shops", "ఎరువుల షాపులు", "fertilizer shop near me"),
        Triple("Seed Stores", "విత్తనాల షాపులు", "agricultural seed store near me"),
        Triple("Crop Protection Stores", "పురుగుమందుల షాపులు", "pesticide shop near me"),
        Triple("Farm Equipment", "వ్యవసాయ పరికరాలు", "agricultural equipment store near me"),
        Triple("Plant Nurseries", "నర్సరీలు", "plant nursery near me"),
    )

    fun openMapsSearch(query: String) {
        val uri = Uri.parse("geo:0,0?q=${Uri.encode(query)}")
        val intent = Intent(Intent.ACTION_VIEW, uri).apply {
            setPackage("com.google.android.apps.maps")
        }
        try {
            context.startActivity(intent)
        } catch (_: Exception) {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/maps/search/?api=1&query=${Uri.encode(query)}")))
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        SubScreenHeader(
            title = if (isTe) "సమీప వ్యవసాయ షాపులు" else "Nearby Agri Shops",
            subtitle = if (isTe) "Google Maps ద్వారా నిజమైన షాపుల వివరాలు" else "Live business lookup via Google Maps",
            onBack = onBack
        )
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                ManaCard(containerColor = MaterialTheme.colorScheme.primaryContainer) {
                    Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(10.dp))
                        Text(
                            if (isTe) "కచ్చితమైన దూరం, చిరునామా మరియు ఫోన్ నంబర్ల కోసం దిగువ కేటగిరీని ఎంచుకొని Google Maps లో తెరవండి."
                            else "Select a supplier category below to view real nearby shops, addresses, hours, and directions in Google Maps.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
            items(categories) { (en, te, query) ->
                ManaCard(onClick = { openMapsSearch(query) }) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Storefront, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(12.dp))
                            Text(if (isTe) te else en, style = MaterialTheme.typography.titleMedium)
                        }
                        Icon(Icons.Default.OpenInNew, contentDescription = "Open in Maps", tint = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }
}

@Composable
fun MarketPricesScreen(
    language: AppLanguage,
    prices: List<MarketPrice>,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)
    val isTe = language == AppLanguage.TE
    var query by remember { mutableStateOf("") }
    val filtered = remember(prices, query) {
        if (query.isBlank()) prices
        else prices.filter {
            it.cropName.contains(query, ignoreCase = true) ||
                it.marketName.contains(query, ignoreCase = true) ||
                it.marketLocation.contains(query, ignoreCase = true)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        SubScreenHeader(
            title = if (isTe) "మార్కెట్ ధరలు" else "Market Information",
            subtitle = if (isTe) "ధృవీకరించబడిన మూలం & తేదీతో" else "Verified source & reporting date",
            onBack = onBack
        )
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text(if (isTe) "పంట లేదా మార్కెట్ వెతకండి..." else "Search crop or market...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().testTag("market_search_input")
                )
            }
            if (filtered.isEmpty()) {
                item {
                    EmptyStateView(
                        icon = Icons.Default.Agriculture,
                        title = if (isTe) "ధృవీకరించిన ధరలు ఇంకా అందుబాటులో లేవు" else "No Reported Prices Yet",
                        description = if (isTe)
                            "అధికారిక మూలం మరియు తేదీతో ధరలు ప్రచురించబడినప్పుడు ఇక్కడ కనిపిస్తాయి."
                        else
                            "Verified mandi price updates with source and date will appear here once published."
                    )
                }
            } else {
                items(filtered, key = { it.id }) { p ->
                    ManaCard {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(p.cropName, style = MaterialTheme.typography.titleMedium)
                                Text("${p.marketName} · ${p.marketLocation}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("Source: ${p.sourceName} · ${p.priceDateIso}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("₹%,.0f".format(Locale.US, p.pricePerUnit), style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.primary)
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = when (p.trend) {
                                            "up" -> Icons.Default.TrendingUp
                                            "down" -> Icons.Default.TrendingDown
                                            else -> Icons.Default.TrendingFlat
                                        },
                                        contentDescription = null,
                                        tint = when (p.trend) {
                                            "up" -> ForestPrimary
                                            "down" -> AlertRed
                                            else -> SunAmber
                                        }
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text("/ ${p.unit}", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DiseaseAlertsScreen(
    language: AppLanguage,
    alerts: List<DiseaseAlert>,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)
    val isTe = language == AppLanguage.TE

    Column(modifier = Modifier.fillMaxSize()) {
        SubScreenHeader(
            title = if (isTe) "సమీప వ్యాధి హెచ్చరికలు" else "Disease Alerts",
            subtitle = if (isTe) "ధృవీకరించబడిన ప్రాంతీయ సమాచారం" else "Verified regional advisories",
            onBack = onBack
        )
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (alerts.isEmpty()) {
                item {
                    EmptyStateView(
                        icon = Icons.Default.Grass,
                        title = if (isTe) "ప్రస్తుతం హెచ్చరికలు లేవు" else "No Active Regional Alerts",
                        description = if (isTe)
                            "మీ ప్రాంతానికి సంబంధించిన ధృవీకరించిన పంట వ్యాధి హెచ్చరికలు ఇక్కడ కనిపిస్తాయి."
                        else
                            "Verified crop disease alerts and preventive guidance for your region will appear here."
                    )
                }
            } else {
                items(alerts, key = { it.id }) { a ->
                    ManaCard {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Warning, contentDescription = null, tint = SunAmber)
                                    Spacer(Modifier.width(8.dp))
                                    Text("${a.cropName} — ${a.diseaseName}", style = MaterialTheme.typography.titleMedium)
                                }
                                StatusBadge(
                                    label = a.severity.uppercase(),
                                    containerColor = if (a.severity == "high") MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.tertiaryContainer,
                                    contentColor = if (a.severity == "high") MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onTertiaryContainer
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            Text("${a.locationLabel} · ${a.alertDateIso}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.height(6.dp))
                            Text(a.guidance, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }
    }
}
