package com.example.ui.screens.admin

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
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Dataset
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.ModelTraining
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.BackendCloudStatus
import com.example.model.AppSettings
import com.example.model.CropCatalogEntry
import com.example.model.DatasetRecord
import com.example.model.FarmerProfile
import com.example.model.ModelVersion
import com.example.model.TrainingJob
import com.example.ui.components.ManaCard
import com.example.ui.components.NoticeBanner
import com.example.ui.components.SectionTitle
import com.example.ui.components.StatusBadge
import java.util.Locale

@Composable
fun AdminOverviewTab(
    farmers: List<FarmerProfile>,
    datasets: List<DatasetRecord>,
    trainingJobs: List<TrainingJob>,
    models: List<ModelVersion>,
    catalog: List<CropCatalogEntry>,
    appSettings: AppSettings?,
    backendStatus: BackendCloudStatus?,
    onRefreshBackendStatus: () -> Unit,
    onNavigateTab: (Int) -> Unit,
) {
    val activeModelLabel = appSettings?.activeModelVersion?.ifBlank { "ManaForm Vision AI" } ?: "ManaForm Vision AI"
    val thresholdPct = ((appSettings?.confidenceThreshold ?: 0.70) * 100.0).toInt()
    val latestJob = trainingJobs.firstOrNull()
    val activeFarmersCount = farmers.count { it.accountStatus != "suspended" }
    val suspendedCount = farmers.count { it.accountStatus == "suspended" }
    val publishedModelsCount = models.count { it.status == "PUBLISHED" }
    val completedJobsCount = trainingJobs.count { it.status == "COMPLETED" }
    val totalImagesAcrossDatasets = datasets.sumOf { it.totalImages }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            ManaCard(
                containerColor = if (backendStatus?.reachable == true)
                    MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.surfaceVariant
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(
                                imageVector = if (backendStatus?.reachable == true) Icons.Default.CloudDone else Icons.Default.CloudOff,
                                contentDescription = null,
                                tint = if (backendStatus?.reachable == true) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Cloud Service Status", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                        }
                        StatusBadge(
                            label = if (backendStatus?.reachable == true) "CONNECTED" else "FIREBASE ONLY",
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    Text(
                        text = backendStatus?.message ?: "Checking backend configuration...",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedButton(
                        onClick = onRefreshBackendStatus,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.testTag("admin_refresh_status_button")
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Check Backend Status")
                    }
                }
            }
        }

        item { SectionTitle(title = "Application Statistics") }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                AdminKpiCard(
                    icon = Icons.Default.Group,
                    label = "Registered Farmers",
                    value = farmers.size.toString(),
                    sublabel = "$activeFarmersCount active · $suspendedCount suspended",
                    modifier = Modifier.weight(1f)
                )
                AdminKpiCard(
                    icon = Icons.Default.Dataset,
                    label = "Datasets",
                    value = datasets.size.toString(),
                    sublabel = "$totalImagesAcrossDatasets valid images",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                AdminKpiCard(
                    icon = Icons.Default.ModelTraining,
                    label = "Training Jobs",
                    value = trainingJobs.size.toString(),
                    sublabel = "$completedJobsCount completed",
                    modifier = Modifier.weight(1f)
                )
                AdminKpiCard(
                    icon = Icons.Default.Memory,
                    label = "Model Versions",
                    value = models.size.toString(),
                    sublabel = "$publishedModelsCount published",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            ManaCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Active AI Configuration", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                        Icon(Icons.Default.Tune, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    }
                    Text("Model: $activeModelLabel", style = MaterialTheme.typography.bodyMedium)
                    Text("Confidence Threshold: $thresholdPct%", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("Catalog Entries: ${catalog.size} (${catalog.count { it.enabled }} enabled)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { onNavigateTab(1) },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f).testTag("admin_quick_datasets")
                        ) { Text("Datasets") }
                        OutlinedButton(
                            onClick = { onNavigateTab(2) },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f).testTag("admin_quick_training")
                        ) { Text("Training") }
                    }
                }
            }
        }

        item {
            ManaCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Latest Training Job", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                    if (latestJob == null) {
                        Text(
                            "No training jobs queued yet. Register a dataset ZIP and queue a MobileNetV3 job to start cloud training.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(latestJob.datasetName, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                            StatusBadge(
                                label = latestJob.status,
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                        Text(
                            "${latestJob.architecture} · ${latestJob.epochs} epochs · batch ${latestJob.batchSize}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (latestJob.accuracy != null) {
                            Text(
                                "Accuracy: ${String.format(Locale.US, "%.2f%%", latestJob.accuracy * 100.0)} · F1: ${latestJob.f1Score?.let { String.format(Locale.US, "%.3f", it) } ?: "—"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }

        item {
            NoticeBanner(
                icon = Icons.Default.Memory,
                text = "Note: All statistics reflect live Firestore records only. Leaf scan counts remain private to each farmer's device/account and are not exposed to protect farmer privacy."
            )
        }
    }
}

@Composable
private fun AdminKpiCard(
    icon: ImageVector,
    label: String,
    value: String,
    sublabel: String,
    modifier: Modifier = Modifier,
) {
    ManaCard(modifier = modifier) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
            }
            Text(value, style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold))
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
            Text(sublabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
