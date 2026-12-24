package com.example.ui.screens.admin

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AdminAssetValidator
import com.example.data.ModelValidationReport
import com.example.model.AppSettings
import com.example.model.ModelVersion
import com.example.ui.components.ManaCard
import com.example.ui.components.NoticeBanner
import com.example.ui.components.SectionTitle
import com.example.ui.components.StatusBadge
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.util.Locale

@Composable
fun AdminModelsTab(
    settings: AppSettings?,
    models: List<ModelVersion>,
    onRegisterModel: (ModelVersion) -> Unit,
    onUpdateModelStatus: (String, String, String) -> Unit,
    onPublishModel: (modelId: String, versionTag: String, isRollback: Boolean) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var labelsUri by remember { mutableStateOf<Uri?>(null) }
    var labelsFilename by remember { mutableStateOf("") }
    var validationReport by remember { mutableStateOf<ModelValidationReport?>(null) }
    var validationError by remember { mutableStateOf<String?>(null) }
    var versionTag by remember { mutableStateOf("") }
    var arch by remember { mutableStateOf("MobileNetV3Large") }
    var datasetVer by remember { mutableStateOf("") }
    var inputShape by remember { mutableStateOf("224x224x3") }
    var notes by remember { mutableStateOf("") }

    val labelsPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            labelsUri = uri
            labelsFilename = AdminAssetValidator.queryFileMeta(context, uri).first
        }
    }

    val modelPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            validationError = null
            validationReport = null
            scope.launch {
                val res = withContext(Dispatchers.IO) {
                    AdminAssetValidator.validateModelFile(context, uri, labelsUri)
                }
                res.onSuccess { rep ->
                    validationReport = rep
                    if (versionTag.isBlank()) {
                        versionTag = rep.filename.substringBeforeLast('.')
                    }
                }.onFailure { validationError = it.message ?: "Model file validation failed." }
            }
        }
    }

    val currentPublished = models.firstOrNull { it.status == "PUBLISHED" }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            NoticeBanner(
                icon = Icons.Default.Info,
                text = "Artifacts are verified for valid TFLite/LiteRT (TFL3) binary headers before registration. Publishing updates the active production version and archives the previous model for one-tap rollback."
            )
        }

        if (currentPublished != null || !settings?.activeModelVersion.isNullOrBlank()) {
            item {
                ManaCard(containerColor = MaterialTheme.colorScheme.primaryContainer) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Active Production Model", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                        }
                        Text(
                            currentPublished?.let { "${it.versionTag} (${it.architecture})" }
                                ?: settings?.activeModelVersion.orEmpty(),
                            style = MaterialTheme.typography.bodyMedium
                        )
                        if (currentPublished?.accuracy != null) {
                            Text(
                                "Accuracy: ${String.format(Locale.US, "%.2f%%", currentPublished.accuracy * 100.0)} · F1: ${currentPublished.f1Score?.let { String.format(Locale.US, "%.3f", it) } ?: "—"}",
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                }
            }
        }

        item {
            ManaCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionTitle(title = "Validate & Register .tflite / .litert")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { labelsPicker.launch(arrayOf("text/plain", "*/*")) },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(if (labelsFilename.isBlank()) "1. Labels .txt" else labelsFilename.take(14))
                        }
                        OutlinedButton(
                            onClick = { modelPicker.launch(arrayOf("*/*")) },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f).testTag("admin_model_pick_file")
                        ) {
                            Icon(Icons.Default.CloudUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("2. Model File")
                        }
                    }
                    validationError?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    }
                    validationReport?.let { rep ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Verified, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                "Verified TFL3: ${rep.filename} (${AdminAssetValidator.formatBytes(rep.fileSizeBytes)}) · ${rep.labels.size} labels",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        OutlinedTextField(versionTag, { versionTag = it }, label = { Text("Version Tag") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(arch, { arch = it }, label = { Text("Architecture") }, singleLine = true, modifier = Modifier.weight(1f))
                            OutlinedTextField(inputShape, { inputShape = it }, label = { Text("Input Shape") }, singleLine = true, modifier = Modifier.weight(1f))
                        }
                        OutlinedTextField(datasetVer, { datasetVer = it }, label = { Text("Dataset Version") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(notes, { notes = it }, label = { Text("Validation Notes") }, modifier = Modifier.fillMaxWidth())
                        Button(
                            onClick = {
                                if (versionTag.isNotBlank()) {
                                    val arr = JSONArray()
                                    rep.labels.forEach { arr.put(it) }
                                    onRegisterModel(
                                        ModelVersion(
                                            versionTag = versionTag.trim(),
                                            architecture = arch.trim().ifBlank { "MobileNetV3Large" },
                                            datasetVersion = datasetVer.trim().ifBlank { "manual-upload" },
                                            status = "PENDING_REVIEW",
                                            confidenceThreshold = settings?.confidenceThreshold ?: 0.70,
                                            labelsJson = arr.toString(),
                                            inputShape = inputShape.trim().ifBlank { "224x224x3" },
                                            outputClasses = rep.labels.size.toLong(),
                                            modelSizeBytes = rep.fileSizeBytes,
                                            notes = notes.trim().ifBlank { "TFL3 signature verified on-device." }
                                        )
                                    )
                                    validationReport = null
                                    labelsUri = null
                                    labelsFilename = ""
                                    versionTag = ""
                                    datasetVer = ""
                                    notes = ""
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) { Text("Register Model for Review") }
                    }
                }
            }
        }

        item { SectionTitle(title = "Model Registry & Version History (${models.size})") }

        if (models.isEmpty()) {
            item {
                Text(
                    "No model versions registered yet. Completed Cloud Run jobs or verified TFLite/LiteRT uploads will appear here for approval, publishing, and rollback.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        items(models, key = { it.id }) { m ->
            ManaCard {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${m.versionTag} (${m.architecture})", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                            Text("Dataset: ${m.datasetVersion} · ${m.inputShape} · ${m.outputClasses} classes", style = MaterialTheme.typography.labelSmall)
                        }
                        StatusBadge(
                            label = m.status,
                            containerColor = when (m.status) {
                                "PUBLISHED" -> MaterialTheme.colorScheme.primaryContainer
                                "REJECTED" -> MaterialTheme.colorScheme.errorContainer
                                else -> MaterialTheme.colorScheme.secondaryContainer
                            },
                            contentColor = when (m.status) {
                                "PUBLISHED" -> MaterialTheme.colorScheme.onPrimaryContainer
                                "REJECTED" -> MaterialTheme.colorScheme.onErrorContainer
                                else -> MaterialTheme.colorScheme.onSecondaryContainer
                            }
                        )
                    }
                    if (m.modelSizeBytes > 0L) {
                        Text("Size: ${AdminAssetValidator.formatBytes(m.modelSizeBytes)}", style = MaterialTheme.typography.labelSmall)
                    }
                    if (m.accuracy != null) {
                        Text(
                            "Acc: ${String.format(Locale.US, "%.2f%%", m.accuracy * 100.0)} · Prec: ${m.precision?.let { String.format(Locale.US, "%.2f%%", it * 100.0) } ?: "—"} · F1: ${m.f1Score?.let { String.format(Locale.US, "%.3f", it) } ?: "—"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    if (m.notes.isNotBlank()) {
                        Text(m.notes, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        when (m.status) {
                            "PENDING_REVIEW" -> {
                                Button(onClick = { onUpdateModelStatus(m.id, "APPROVED", "Approved by admin") }) { Text("Approve") }
                                OutlinedButton(onClick = { onUpdateModelStatus(m.id, "REJECTED", "Rejected by admin") }) { Text("Reject") }
                            }
                            "APPROVED" -> {
                                Button(onClick = { onPublishModel(m.id, m.versionTag, false) }) { Text("Publish") }
                                OutlinedButton(onClick = { onUpdateModelStatus(m.id, "REJECTED", "Rejected by admin") }) { Text("Reject") }
                            }
                            "PUBLISHED" -> {
                                OutlinedButton(onClick = { onUpdateModelStatus(m.id, "ARCHIVED", "Archived by admin") }) { Text("Archive") }
                            }
                            "ARCHIVED" -> {
                                OutlinedButton(onClick = { onPublishModel(m.id, m.versionTag, true) }) {
                                    Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Rollback Here")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
