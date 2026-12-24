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
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.example.data.DatasetValidationReport
import com.example.model.DatasetRecord
import com.example.ui.components.ManaCard
import com.example.ui.components.NoticeBanner
import com.example.ui.components.SectionTitle
import com.example.ui.components.StatusBadge
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject

@Composable
fun AdminDatasetsTab(
    datasets: List<DatasetRecord>,
    isBackendConfigured: Boolean,
    onRegisterDataset: (DatasetRecord, Uri?) -> Unit,
    onUpdateDatasetVersion: (String, String, String) -> Unit,
    onDeleteDataset: (String, String) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedUri by remember { mutableStateOf<Uri?>(null) }
    var isValidating by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }
    var report by remember { mutableStateOf<DatasetValidationReport?>(null) }
    var versionTag by remember { mutableStateOf("v1.0") }
    var notes by remember { mutableStateOf("") }
    var editingDataset by remember { mutableStateOf<DatasetRecord?>(null) }
    var deleteConfirm by remember { mutableStateOf<DatasetRecord?>(null) }

    val zipPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            selectedUri = uri
            validationError = null
            report = null
            isValidating = true
            scope.launch {
                val res = withContext(Dispatchers.IO) {
                    AdminAssetValidator.validateDatasetZip(context, uri)
                }
                isValidating = false
                res.onSuccess { report = it }
                    .onFailure { validationError = it.message ?: "Dataset validation failed." }
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            NoticeBanner(
                icon = Icons.Default.Info,
                text = if (isBackendConfigured) {
                    "ZIP archives are checked on-device for path traversal, zip bombs, duplicates, and corrupted images before uploading to Cloud Storage via FastAPI."
                } else {
                    "FastAPI/GCS is not yet configured. Archives are genuinely validated on-device and cataloged in Firestore as VALIDATED_LOCAL until backend upload credentials are set."
                }
            )
        }

        item {
            ManaCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionTitle(title = "Validate & Register Dataset ZIP")
                    OutlinedButton(
                        onClick = { zipPicker.launch(arrayOf("application/zip", "application/x-zip-compressed")) },
                        enabled = !isValidating,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("admin_dataset_pick_zip")
                    ) {
                        if (isValidating) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(8.dp))
                            Text("Scanning Archive Integrity...")
                        } else {
                            Icon(Icons.Default.CloudUpload, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Select Dataset ZIP Archive")
                        }
                    }

                    validationError?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    }

                    report?.let { r ->
                        ManaCard(containerColor = MaterialTheme.colorScheme.primaryContainer) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Verified, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(r.filename, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                                }
                                Text("Size: ${AdminAssetValidator.formatBytes(r.fileSizeBytes)}", style = MaterialTheme.typography.labelSmall)
                                Text("Valid unique images: ${r.totalImages} across ${r.classCounts.size} categories", style = MaterialTheme.typography.bodySmall)
                                Text(
                                    "Corrupted: ${r.corruptedCount} · Duplicates skipped: ${r.duplicateCount} · Unsupported: ${r.unsupportedCount}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (r.classCounts.isNotEmpty()) {
                                    Spacer(Modifier.height(4.dp))
                                    r.classCounts.entries.take(12).forEach { (cls, count) ->
                                        Text("• $cls: $count images", style = MaterialTheme.typography.labelSmall)
                                    }
                                    if (r.classCounts.size > 12) {
                                        Text("...and ${r.classCounts.size - 12} more categories", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }

                        OutlinedTextField(
                            value = versionTag,
                            onValueChange = { versionTag = it },
                            label = { Text("Dataset Version Tag (e.g. v1.0)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = notes,
                            onValueChange = { notes = it },
                            label = { Text("Notes / Crop Scope (optional)") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(
                            onClick = {
                                val record = DatasetRecord(
                                    filename = r.filename,
                                    versionTag = versionTag.trim().ifBlank { "v1.0" },
                                    status = if (isBackendConfigured) "UPLOADING" else "VALIDATED_LOCAL",
                                    totalImages = r.totalImages,
                                    corruptedCount = r.corruptedCount,
                                    duplicateCount = r.duplicateCount,
                                    unsupportedCount = r.unsupportedCount,
                                    classCount = r.classCounts.size.toLong(),
                                    classCountsJson = r.classCountsJson,
                                    fileSizeBytes = r.fileSizeBytes,
                                    notes = notes.trim(),
                                )
                                onRegisterDataset(record, selectedUri)
                                report = null
                                selectedUri = null
                                notes = ""
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("admin_dataset_save_button")
                        ) {
                            Text(if (isBackendConfigured) "Validate & Upload to Cloud Storage" else "Save Validated Dataset Record")
                        }
                    }
                }
            }
        }

        item { SectionTitle(title = "Managed Datasets (${datasets.size})") }

        if (datasets.isEmpty()) {
            item {
                Text(
                    "No datasets registered yet. Select a folder-organized crop leaf ZIP archive above to inspect and register it.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        items(datasets, key = { it.id }) { ds ->
            val previewClasses = remember(ds.classCountsJson) {
                runCatching {
                    val obj = JSONObject(ds.classCountsJson)
                    buildList {
                        val keys = obj.keys()
                        while (keys.hasNext()) {
                            val k = keys.next()
                            add("$k (${obj.optInt(k, 0)})")
                        }
                    }.take(6)
                }.getOrDefault(emptyList())
            }
            ManaCard {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(ds.filename, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                            Text("Version: ${ds.versionTag} · ${AdminAssetValidator.formatBytes(ds.fileSizeBytes)}", style = MaterialTheme.typography.labelSmall)
                        }
                        StatusBadge(
                            label = ds.status,
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    Text(
                        "${ds.totalImages} valid images · ${ds.classCount} categories · ${ds.corruptedCount} corrupt · ${ds.duplicateCount} duplicates · ${ds.unsupportedCount} unsupported",
                        style = MaterialTheme.typography.bodySmall
                    )
                    if (previewClasses.isNotEmpty()) {
                        Text(
                            previewClasses.joinToString(" · "),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (ds.gcsPath.isNotBlank()) {
                        Text("GCS: ${ds.gcsPath}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                    if (ds.notes.isNotBlank()) {
                        Text(ds.notes, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                        IconButton(onClick = { editingDataset = ds }) {
                            Icon(Icons.Default.Edit, contentDescription = "Edit dataset version")
                        }
                        IconButton(onClick = { deleteConfirm = ds }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete dataset")
                        }
                    }
                }
            }
        }
    }

    editingDataset?.let { ds ->
        var editVer by remember(ds.id) { mutableStateOf(ds.versionTag) }
        var editNotes by remember(ds.id) { mutableStateOf(ds.notes) }
        AlertDialog(
            onDismissRequest = { editingDataset = null },
            title = { Text("Manage Dataset Version") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(ds.filename, style = MaterialTheme.typography.labelMedium)
                    OutlinedTextField(editVer, { editVer = it }, label = { Text("Version Tag") }, singleLine = true)
                    OutlinedTextField(editNotes, { editNotes = it }, label = { Text("Notes") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    onUpdateDatasetVersion(ds.id, editVer.trim().ifBlank { ds.versionTag }, editNotes.trim())
                    editingDataset = null
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { editingDataset = null }) { Text("Cancel") } }
        )
    }

    deleteConfirm?.let { ds ->
        AlertDialog(
            onDismissRequest = { deleteConfirm = null },
            title = { Text("Delete Dataset Record?") },
            text = { Text("Remove ${ds.filename} (${ds.versionTag}) from the registry? This action is logged in the audit trail.") },
            confirmButton = {
                Button(onClick = {
                    onDeleteDataset(ds.id, ds.filename)
                    deleteConfirm = null
                }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { deleteConfirm = null }) { Text("Cancel") } }
        )
    }
}
