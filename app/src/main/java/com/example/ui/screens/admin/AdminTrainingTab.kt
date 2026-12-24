package com.example.ui.screens.admin

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.AdminAssetValidator
import com.example.model.DatasetRecord
import com.example.model.TrainingJob
import com.example.model.TrainingLogEntry
import com.example.ui.components.ManaCard
import com.example.ui.components.NoticeBanner
import com.example.ui.components.SectionTitle
import com.example.ui.components.StatusBadge
import java.util.Locale

private val ARCHITECTURES = listOf("MobileNetV3Large", "MobileNetV3Small", "EfficientNetB0", "ResNet50V2", "Custom")

@Composable
fun AdminTrainingTab(
    datasets: List<DatasetRecord>,
    jobs: List<TrainingJob>,
    selectedJobLogs: List<TrainingLogEntry>,
    onObserveJobLogs: (String) -> Unit,
    onQueueJob: (TrainingJob) -> Unit,
    onCancelJob: (String) -> Unit,
) {
    val context = LocalContext.current
    var selectedDatasetId by remember { mutableStateOf("") }
    var datasetName by remember { mutableStateOf("") }
    var modelVersionTag by remember { mutableStateOf("") }
    var arch by remember { mutableStateOf("MobileNetV3Large") }
    var epochs by remember { mutableStateOf("20") }
    var batchSize by remember { mutableStateOf("32") }
    var imageSize by remember { mutableStateOf("224") }
    var learningRate by remember { mutableStateOf("0.001") }
    var valSplit by remember { mutableStateOf("0.2") }
    var inspectingJob by remember { mutableStateOf<TrainingJob?>(null) }

    LaunchedEffect(inspectingJob?.id) {
        onObserveJobLogs(inspectingJob?.id.orEmpty())
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            NoticeBanner(
                icon = Icons.Default.Info,
                text = "Training runs on the configured Google Cloud Run TensorFlow/Keras worker. Metrics (accuracy, precision, recall, F1, loss, confusion matrix) appear only when reported by a real job — never fabricated."
            )
        }

        item {
            ManaCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionTitle(title = "Configure & Start Cloud Training")

                    if (datasets.isNotEmpty()) {
                        Text("Pick Registered Dataset", style = MaterialTheme.typography.labelMedium)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            datasets.forEach { ds ->
                                FilterChip(
                                    selected = selectedDatasetId == ds.id,
                                    onClick = {
                                        selectedDatasetId = ds.id
                                        datasetName = "${ds.filename} (${ds.versionTag})"
                                    },
                                    label = { Text("${ds.versionTag} · ${ds.totalImages} imgs") }
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = datasetName,
                        onValueChange = { datasetName = it },
                        label = { Text("Dataset Archive / Version Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = modelVersionTag,
                        onValueChange = { modelVersionTag = it },
                        label = { Text("Target Model Version Tag (e.g. mn3-v2.0)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text("Model Architecture (MobileNetV3 primary)", style = MaterialTheme.typography.labelMedium)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ARCHITECTURES.forEach { a ->
                            FilterChip(selected = arch == a, onClick = { arch = a }, label = { Text(a) })
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(epochs, { epochs = it }, label = { Text("Epochs") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                        OutlinedTextField(batchSize, { batchSize = it }, label = { Text("Batch") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                        OutlinedTextField(imageSize, { imageSize = it }, label = { Text("Img px") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(learningRate, { learningRate = it }, label = { Text("Learn Rate") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                        OutlinedTextField(valSplit, { valSplit = it }, label = { Text("Val Split") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                    }

                    Button(
                        onClick = {
                            if (datasetName.isNotBlank()) {
                                onQueueJob(
                                    TrainingJob(
                                        datasetName = datasetName.trim(),
                                        datasetId = selectedDatasetId,
                                        architecture = arch,
                                        epochs = (epochs.toLongOrNull() ?: 20L).coerceIn(1L, 200L),
                                        batchSize = (batchSize.toLongOrNull() ?: 32L).coerceIn(4L, 256L),
                                        imageSize = (imageSize.toLongOrNull() ?: 224L).coerceIn(96L, 512L),
                                        learningRate = (learningRate.toDoubleOrNull() ?: 0.001).coerceIn(0.00001, 1.0),
                                        validationSplit = (valSplit.toDoubleOrNull() ?: 0.2).coerceIn(0.05, 0.45),
                                        modelVersionTag = modelVersionTag.trim(),
                                        status = "QUEUED",
                                        notes = "Queued from ManaForm Admin Dashboard; awaiting Cloud Run worker pickup."
                                    )
                                )
                                modelVersionTag = ""
                            }
                        },
                        enabled = datasetName.isNotBlank(),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("admin_start_training_button")
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Start Training Job")
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SectionTitle(title = "Training History (${jobs.size})")
                if (jobs.isNotEmpty()) {
                    OutlinedButton(
                        onClick = {
                            val csv = AdminAssetValidator.buildTrainingReportCsv(jobs)
                            AdminAssetValidator.shareTextReport(context, "ManaForm Training History CSV", csv, "text/csv")
                        },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.testTag("admin_export_training_csv")
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("CSV")
                    }
                }
            }
        }

        items(jobs, key = { it.id }) { job ->
            ManaCard {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(job.datasetName, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), modifier = Modifier.weight(1f))
                        StatusBadge(
                            label = job.status,
                            containerColor = when (job.status) {
                                "COMPLETED" -> MaterialTheme.colorScheme.primaryContainer
                                "FAILED", "CANCELLED" -> MaterialTheme.colorScheme.errorContainer
                                else -> MaterialTheme.colorScheme.secondaryContainer
                            },
                            contentColor = when (job.status) {
                                "COMPLETED" -> MaterialTheme.colorScheme.onPrimaryContainer
                                "FAILED", "CANCELLED" -> MaterialTheme.colorScheme.onErrorContainer
                                else -> MaterialTheme.colorScheme.onSecondaryContainer
                            }
                        )
                    }
                    Text(
                        "${job.architecture} · ${job.epochs} ep · batch ${job.batchSize} · ${job.imageSize}px · LR ${job.learningRate}",
                        style = MaterialTheme.typography.bodySmall
                    )
                    if (job.accuracy != null || job.f1Score != null) {
                        Text(
                            "Acc: ${pct(job.accuracy)} · Prec: ${pct(job.precision)} · Rec: ${pct(job.recall)} · F1: ${pct(job.f1Score)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    if (job.notes.isNotBlank()) {
                        Text(job.notes, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { inspectingJob = job }) {
                            Icon(Icons.Default.Visibility, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text("View Results")
                        }
                        if (job.status in listOf("QUEUED", "PREPARING", "TRAINING")) {
                            OutlinedButton(onClick = { onCancelJob(job.id) }) { Text("Cancel") }
                        }
                    }
                }
            }
        }
    }

    inspectingJob?.let { job ->
        AlertDialog(
            onDismissRequest = { inspectingJob = null },
            title = { Text("${job.architecture} Results") },
            text = {
                Column(
                    modifier = Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text("Dataset: ${job.datasetName}", style = MaterialTheme.typography.bodySmall)
                    Text("Status: ${job.status}", style = MaterialTheme.typography.labelMedium)
                    if (job.modelVersionTag.isNotBlank()) {
                        Text("Model Tag: ${job.modelVersionTag}", style = MaterialTheme.typography.bodySmall)
                    }
                    if (job.accuracy != null) {
                        Text("Accuracy: ${pct(job.accuracy)}", style = MaterialTheme.typography.bodySmall)
                        Text("Precision: ${pct(job.precision)}", style = MaterialTheme.typography.bodySmall)
                        Text("Recall: ${pct(job.recall)}", style = MaterialTheme.typography.bodySmall)
                        Text("F1 Score: ${pct(job.f1Score)}", style = MaterialTheme.typography.bodySmall)
                        Text("Train Loss: ${fmt(job.trainLoss)} · Val Loss: ${fmt(job.valLoss)}", style = MaterialTheme.typography.bodySmall)
                    } else {
                        Text(
                            "Evaluation metrics will appear here once the Cloud Run training worker finishes evaluating this job.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (job.confusionMatrixJson.isNotBlank()) {
                        Text("Confusion Matrix (JSON):", style = MaterialTheme.typography.labelMedium)
                        Text(job.confusionMatrixJson, style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace))
                    }
                    Spacer(Modifier.height(6.dp))
                    Text("Training Logs (${selectedJobLogs.size})", style = MaterialTheme.typography.labelMedium)
                    if (selectedJobLogs.isEmpty()) {
                        Text("No worker log entries recorded yet.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        selectedJobLogs.forEach { entry ->
                            Text("› ${entry.message}", style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace))
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val json = AdminAssetValidator.buildTrainingReportJson(job)
                    AdminAssetValidator.shareTextReport(context, "Training Report ${job.id}", json, "application/json")
                }) { Text("Export JSON") }
            },
            dismissButton = { TextButton(onClick = { inspectingJob = null }) { Text("Close") } }
        )
    }
}

private fun pct(v: Double?): String = if (v == null) "—" else String.format(Locale.US, "%.2f%%", v * 100.0)
private fun fmt(v: Double?): String = if (v == null) "—" else String.format(Locale.US, "%.4f", v)
