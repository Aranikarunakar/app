package com.example.ui.screens.admin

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.CropCatalogEntry
import com.example.ui.components.ManaCard
import com.example.ui.components.NoticeBanner
import com.example.ui.components.SectionTitle
import com.example.ui.components.StatusBadge

@Composable
fun AdminCatalogTab(
    entries: List<CropCatalogEntry>,
    onSaveEntry: (CropCatalogEntry) -> Unit,
    onToggleEnabled: (String, String, Boolean) -> Unit,
    onDeleteEntry: (String, String) -> Unit,
) {
    var editingId by remember { mutableStateOf("") }
    var cropName by remember { mutableStateOf("") }
    var diseaseName by remember { mutableStateOf("") }
    var explanationEn by remember { mutableStateOf("") }
    var explanationTe by remember { mutableStateOf("") }
    var organicRemedies by remember { mutableStateOf("") }
    var chemicalGuidance by remember { mutableStateOf("") }
    var recommendations by remember { mutableStateOf("") }
    var enabled by remember { mutableStateOf(true) }
    var deleteConfirm by remember { mutableStateOf<CropCatalogEntry?>(null) }

    fun clearForm() {
        editingId = ""; cropName = ""; diseaseName = ""
        explanationEn = ""; explanationTe = ""; organicRemedies = ""
        chemicalGuidance = ""; recommendations = ""; enabled = true
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            NoticeBanner(
                icon = Icons.Default.Info,
                text = "Manage official crop & disease entries in English and Telugu. Only enabled entries are visible to farmers."
            )
        }

        item {
            ManaCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionTitle(title = if (editingId.isBlank()) "Add Crop / Disease Entry" else "Edit Catalog Entry")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(cropName, { cropName = it }, label = { Text("Crop Name") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(diseaseName, { diseaseName = it }, label = { Text("Disease Name") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(explanationEn, { explanationEn = it }, label = { Text("English Explanation") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(explanationTe, { explanationTe = it }, label = { Text("Telugu Explanation (తెలుగు)") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(organicRemedies, { organicRemedies = it }, label = { Text("Organic Remedies") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(chemicalGuidance, { chemicalGuidance = it }, label = { Text("Chemical Guidance") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(recommendations, { recommendations = it }, label = { Text("Recommendations") }, modifier = Modifier.fillMaxWidth())
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Visible to farmers", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = enabled, onCheckedChange = { enabled = it })
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                if (cropName.isNotBlank() && diseaseName.isNotBlank()) {
                                    onSaveEntry(
                                        CropCatalogEntry(
                                            id = editingId,
                                            cropName = cropName.trim(),
                                            diseaseName = diseaseName.trim(),
                                            explanationEn = explanationEn.trim(),
                                            explanationTe = explanationTe.trim(),
                                            organicRemedies = organicRemedies.trim(),
                                            chemicalGuidance = chemicalGuidance.trim(),
                                            recommendations = recommendations.trim(),
                                            enabled = enabled,
                                        )
                                    )
                                    clearForm()
                                }
                            },
                            enabled = cropName.isNotBlank() && diseaseName.isNotBlank(),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("admin_catalog_save_button")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text(if (editingId.isBlank()) "Save Entry" else "Update Entry")
                        }
                        if (editingId.isNotBlank()) {
                            OutlinedButton(onClick = { clearForm() }, modifier = Modifier.height(48.dp)) {
                                Text("Cancel")
                            }
                        }
                    }
                }
            }
        }

        item { SectionTitle(title = "Crop & Disease Catalog (${entries.size})") }

        if (entries.isEmpty()) {
            item {
                Text(
                    "No catalog entries yet. Add a crop and disease guidance record above.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        items(entries, key = { it.id }) { entry ->
            val label = "${entry.cropName} — ${entry.diseaseName}"
            ManaCard {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(label, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                            StatusBadge(
                                label = if (entry.enabled) "ENABLED" else "DISABLED",
                                containerColor = if (entry.enabled) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                contentColor = if (entry.enabled) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = entry.enabled,
                            onCheckedChange = { onToggleEnabled(entry.id, label, it) }
                        )
                    }
                    if (entry.explanationEn.isNotBlank()) {
                        Text("EN: ${entry.explanationEn.take(140)}", style = MaterialTheme.typography.bodySmall)
                    }
                    if (entry.explanationTe.isNotBlank()) {
                        Text("TE: ${entry.explanationTe.take(140)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (entry.organicRemedies.isNotBlank()) {
                        Text("Organic: ${entry.organicRemedies.take(120)}", style = MaterialTheme.typography.labelSmall)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        IconButton(onClick = {
                            editingId = entry.id
                            cropName = entry.cropName
                            diseaseName = entry.diseaseName
                            explanationEn = entry.explanationEn
                            explanationTe = entry.explanationTe
                            organicRemedies = entry.organicRemedies
                            chemicalGuidance = entry.chemicalGuidance
                            recommendations = entry.recommendations
                            enabled = entry.enabled
                        }) {
                            Icon(Icons.Default.Edit, contentDescription = "Edit catalog entry")
                        }
                        IconButton(onClick = { deleteConfirm = entry }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete catalog entry")
                        }
                    }
                }
            }
        }
    }

    deleteConfirm?.let { entry ->
        val label = "${entry.cropName} — ${entry.diseaseName}"
        AlertDialog(
            onDismissRequest = { deleteConfirm = null },
            title = { Text("Delete Catalog Entry?") },
            text = { Text("Remove '$label' permanently? This action is recorded in the admin activity log.") },
            confirmButton = {
                Button(onClick = {
                    onDeleteEntry(entry.id, label)
                    deleteConfirm = null
                }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { deleteConfirm = null }) { Text("Cancel") } }
        )
    }
}
