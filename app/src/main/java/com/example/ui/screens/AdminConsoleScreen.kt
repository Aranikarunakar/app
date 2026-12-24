package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.BackendCloudStatus
import com.example.model.AdminActivityLog
import com.example.model.AppSettings
import com.example.model.CropCatalogEntry
import com.example.model.DatasetRecord
import com.example.model.DiseaseAlert
import com.example.model.FarmerProfile
import com.example.model.MarketPrice
import com.example.model.ModelVersion
import com.example.model.TrainingJob
import com.example.model.TrainingLogEntry
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ManaCard
import com.example.ui.components.SectionTitle
import com.example.ui.components.SubScreenHeader
import com.example.ui.screens.admin.AdminCatalogTab
import com.example.ui.screens.admin.AdminDatasetsTab
import com.example.ui.screens.admin.AdminFarmersTab
import com.example.ui.screens.admin.AdminLogsTab
import com.example.ui.screens.admin.AdminModelsTab
import com.example.ui.screens.admin.AdminOverviewTab
import com.example.ui.screens.admin.AdminSettingsTab
import com.example.ui.screens.admin.AdminTrainingTab
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun AdminConsoleScreen(
    isAdmin: Boolean,
    appSettings: AppSettings?,
    datasets: List<DatasetRecord>,
    trainingJobs: List<TrainingJob>,
    selectedJobLogs: List<TrainingLogEntry>,
    models: List<ModelVersion>,
    cropCatalog: List<CropCatalogEntry>,
    farmers: List<FarmerProfile>,
    activityLogs: List<AdminActivityLog>,
    alerts: List<DiseaseAlert>,
    marketPrices: List<MarketPrice>,
    backendStatus: BackendCloudStatus?,
    isBackendConfigured: Boolean,
    onStartAdminStreams: () -> Unit,
    onRefreshBackendStatus: () -> Unit,
    onRegisterDataset: (DatasetRecord, Uri?) -> Unit,
    onUpdateDatasetVersion: (String, String, String) -> Unit,
    onDeleteDataset: (String, String) -> Unit,
    onObserveJobLogs: (String) -> Unit,
    onQueueTrainingJob: (TrainingJob) -> Unit,
    onCancelJob: (String) -> Unit,
    onRegisterModel: (ModelVersion) -> Unit,
    onUpdateModelStatus: (String, String, String) -> Unit,
    onPublishModel: (String, String, Boolean) -> Unit,
    onSaveCatalogEntry: (CropCatalogEntry) -> Unit,
    onToggleCatalogEnabled: (String, String, Boolean) -> Unit,
    onDeleteCatalogEntry: (String, String) -> Unit,
    onUpdateFarmerStatus: (String, String, String) -> Unit,
    onSaveExtendedSettings: (AppSettings) -> Unit,
    onPublishAlert: (DiseaseAlert) -> Unit,
    onDeleteAlert: (String) -> Unit,
    onPublishMarketPrice: (MarketPrice) -> Unit,
    onDeleteMarketPrice: (String) -> Unit,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)

    if (!isAdmin) {
        Column(modifier = Modifier.fillMaxSize()) {
            SubScreenHeader(title = "Access Restricted", onBack = onBack)
            EmptyStateView(
                icon = Icons.Default.Info,
                title = "Administrator Access Required",
                description = "This area is restricted to verified ManaForm administrators."
            )
        }
        return
    }

    LaunchedEffect(Unit) { onStartAdminStreams() }

    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf(
        "Overview", "Datasets", "Training", "Models",
        "Catalog", "Farmers", "Alerts", "Market", "Settings", "Logs"
    )

    Column(modifier = Modifier.fillMaxSize()) {
        SubScreenHeader(
            title = "Admin Dashboard",
            subtitle = "ML Pipeline · Datasets · Farmers · Audit",
            onBack = onBack
        )
        PrimaryScrollableTabRow(
            selectedTabIndex = selectedTab,
            edgePadding = 12.dp,
            modifier = Modifier.testTag("admin_tab_row")
        ) {
            tabs.forEachIndexed { idx, label ->
                Tab(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    text = { Text(label) },
                    modifier = Modifier.testTag("admin_tab_${label.lowercase(Locale.US)}")
                )
            }
        }
        when (selectedTab) {
            0 -> AdminOverviewTab(
                farmers = farmers,
                datasets = datasets,
                trainingJobs = trainingJobs,
                models = models,
                catalog = cropCatalog,
                appSettings = appSettings,
                backendStatus = backendStatus,
                onRefreshBackendStatus = onRefreshBackendStatus,
                onNavigateTab = { selectedTab = it }
            )
            1 -> AdminDatasetsTab(
                datasets = datasets,
                isBackendConfigured = isBackendConfigured,
                onRegisterDataset = onRegisterDataset,
                onUpdateDatasetVersion = onUpdateDatasetVersion,
                onDeleteDataset = onDeleteDataset
            )
            2 -> AdminTrainingTab(
                datasets = datasets,
                jobs = trainingJobs,
                selectedJobLogs = selectedJobLogs,
                onObserveJobLogs = onObserveJobLogs,
                onQueueJob = onQueueTrainingJob,
                onCancelJob = onCancelJob
            )
            3 -> AdminModelsTab(
                settings = appSettings,
                models = models,
                onRegisterModel = onRegisterModel,
                onUpdateModelStatus = onUpdateModelStatus,
                onPublishModel = onPublishModel
            )
            4 -> AdminCatalogTab(
                entries = cropCatalog,
                onSaveEntry = onSaveCatalogEntry,
                onToggleEnabled = onToggleCatalogEnabled,
                onDeleteEntry = onDeleteCatalogEntry
            )
            5 -> AdminFarmersTab(
                farmers = farmers,
                onUpdateAccountStatus = onUpdateFarmerStatus
            )
            6 -> AdminAlertsTab(alerts, onPublishAlert, onDeleteAlert)
            7 -> AdminMarketTab(marketPrices, onPublishMarketPrice, onDeleteMarketPrice)
            8 -> AdminSettingsTab(
                settings = appSettings,
                onSaveExtendedSettings = onSaveExtendedSettings
            )
            9 -> AdminLogsTab(logs = activityLogs)
        }
    }
}

@Composable
private fun AdminAlertsTab(
    alerts: List<DiseaseAlert>,
    onPublish: (DiseaseAlert) -> Unit,
    onDelete: (String) -> Unit,
) {
    var crop by remember { mutableStateOf("") }
    var disease by remember { mutableStateOf("") }
    var location by remember { mutableStateOf("") }
    var guidance by remember { mutableStateOf("") }
    var severity by remember { mutableStateOf("moderate") }
    val todayIso = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            ManaCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionTitle(title = "Publish Verified Alert")
                    OutlinedTextField(crop, { crop = it }, label = { Text("Crop Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(disease, { disease = it }, label = { Text("Disease Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(location, { location = it }, label = { Text("District / Region (No private GPS)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(guidance, { guidance = it }, label = { Text("Preventive Guidance") }, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("low", "moderate", "high").forEach { s ->
                            FilterChip(selected = severity == s, onClick = { severity = s }, label = { Text(s.uppercase()) })
                        }
                    }
                    Button(
                        onClick = {
                            if (crop.isNotBlank() && disease.isNotBlank() && location.isNotBlank() && guidance.isNotBlank()) {
                                onPublish(
                                    DiseaseAlert(
                                        cropName = crop, diseaseName = disease, locationLabel = location,
                                        alertDateIso = todayIso, guidance = guidance, severity = severity, verified = true
                                    )
                                )
                                crop = ""; disease = ""; location = ""; guidance = ""
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Publish Alert") }
                }
            }
        }
        items(alerts, key = { it.id }) { a ->
            ManaCard {
                Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${a.cropName} — ${a.diseaseName}", style = MaterialTheme.typography.titleSmall)
                        Text("${a.locationLabel} · ${a.alertDateIso}", style = MaterialTheme.typography.labelSmall)
                    }
                    IconButton(onClick = { onDelete(a.id) }) { Icon(Icons.Default.Delete, contentDescription = "Delete alert") }
                }
            }
        }
    }
}

@Composable
private fun AdminMarketTab(
    prices: List<MarketPrice>,
    onPublish: (MarketPrice) -> Unit,
    onDelete: (String) -> Unit,
) {
    var crop by remember { mutableStateOf("") }
    var market by remember { mutableStateOf("") }
    var location by remember { mutableStateOf("") }
    var priceText by remember { mutableStateOf("") }
    var unit by remember { mutableStateOf("Quintal") }
    var source by remember { mutableStateOf("Agmarknet") }
    var trend by remember { mutableStateOf("stable") }
    val todayIso = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            ManaCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionTitle(title = "Add Verified Market Price")
                    OutlinedTextField(crop, { crop = it }, label = { Text("Crop Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(market, { market = it }, label = { Text("Market / Mandi Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(location, { location = it }, label = { Text("District / Location") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(priceText, { priceText = it }, label = { Text("Price (₹)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                        OutlinedTextField(unit, { unit = it }, label = { Text("Unit") }, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(source, { source = it }, label = { Text("Official Source") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("up", "stable", "down").forEach { t ->
                            FilterChip(selected = trend == t, onClick = { trend = t }, label = { Text(t.uppercase()) })
                        }
                    }
                    Button(
                        onClick = {
                            val p = priceText.toDoubleOrNull() ?: 0.0
                            if (crop.isNotBlank() && market.isNotBlank() && source.isNotBlank() && p > 0) {
                                onPublish(
                                    MarketPrice(
                                        cropName = crop, marketName = market, marketLocation = location.ifBlank { market },
                                        pricePerUnit = p, unit = unit.ifBlank { "Quintal" },
                                        sourceName = source, priceDateIso = todayIso, trend = trend
                                    )
                                )
                                crop = ""; market = ""; location = ""; priceText = ""
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Save Verified Price") }
                }
            }
        }
        items(prices, key = { it.id }) { p ->
            ManaCard {
                Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${p.cropName} — ₹${p.pricePerUnit.toInt()}/${p.unit}", style = MaterialTheme.typography.titleSmall)
                        Text("${p.marketName} · ${p.sourceName} (${p.priceDateIso})", style = MaterialTheme.typography.labelSmall)
                    }
                    IconButton(onClick = { onDelete(p.id) }) { Icon(Icons.Default.Delete, contentDescription = "Delete price") }
                }
            }
        }
    }
}
