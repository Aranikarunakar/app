package com.example.ui.screens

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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EventNote
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.data.AppStrings
import com.example.model.AppLanguage
import com.example.model.CropReminder
import com.example.model.DataUiState
import com.example.model.DiseaseScan
import com.example.model.ProfitRecord
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ManaCard
import com.example.ui.components.StatusBadge
import java.util.Locale

@Composable
fun ActivitiesScreen(
    language: AppLanguage,
    scansState: DataUiState<List<DiseaseScan>>,
    reminders: List<CropReminder>,
    profitRecords: List<ProfitRecord>,
    onDeleteScan: (String) -> Unit,
    onToggleReminder: (CropReminder) -> Unit,
    onDeleteReminder: (String) -> Unit,
    onDeleteProfitRecord: (String) -> Unit,
    onOpenLeafScan: () -> Unit,
) {
    val isTe = language == AppLanguage.TE
    val strings = remember(language) { AppStrings.forLanguage(language) }
    var selectedTab by remember { mutableIntStateOf(0) }
    var inspectScan by remember { mutableStateOf<DiseaseScan?>(null) }
    var comparePair by remember { mutableStateOf<Pair<DiseaseScan, DiseaseScan>?>(null) }

    val tabs = listOf(strings.tabScans, strings.tabReminders, strings.tabProfits)

    Column(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Text(
                text = strings.activitiesTitle,
                style = MaterialTheme.typography.headlineLarge
            )
            Text(
                text = strings.activitiesSubtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        PrimaryTabRow(selectedTabIndex = selectedTab) {
            tabs.forEachIndexed { idx, title ->
                Tab(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    text = { Text(title) }
                )
            }
        }

        when (selectedTab) {
            0 -> {
                when (scansState) {
                    is DataUiState.Loading -> {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) { CircularProgressIndicator() }
                    }
                    is DataUiState.Error -> {
                        EmptyStateView(
                            icon = Icons.Default.CameraAlt,
                            title = if (isTe) "చరిత్ర లోడ్ కాలేదు" else "Could Not Load History",
                            description = scansState.message
                        )
                    }
                    is DataUiState.Success -> {
                        val list = scansState.data
                        if (list.isEmpty()) {
                            EmptyStateView(
                                icon = Icons.Default.CameraAlt,
                                title = if (isTe) "ఇంకా స్కాన్‌లు లేవు" else "No Leaf Scans Yet",
                                description = if (isTe)
                                    "మీ మొదటి ఆకు ఫోటోను విశ్లేషించి చరిత్రను ఇక్కడ చూడండి."
                                else
                                    "Scan a crop leaf to save detailed results and track health over time.",
                                action = {
                                    OutlinedButton(onClick = onOpenLeafScan) {
                                        Text(if (isTe) "స్కాన్ ప్రారంభించు" else "Start Leaf Scan")
                                    }
                                }
                            )
                        } else {
                            LazyColumn(
                                contentPadding = PaddingValues(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                if (list.size >= 2) {
                                    item {
                                        OutlinedButton(
                                            onClick = { comparePair = list[0] to list[1] },
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier.fillMaxWidth().testTag("compare_scans_button")
                                        ) {
                                            Icon(Icons.Default.CompareArrows, contentDescription = null)
                                            Spacer(Modifier.width(8.dp))
                                            Text(if (isTe) "ఇటీవలి 2 స్కాన్‌లను పోల్చండి" else "Compare Latest 2 Scans")
                                        }
                                    }
                                }
                                items(list, key = { it.id }) { scan ->
                                    ManaCard(onClick = { inspectScan = scan }) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(scan.cropName, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                                Text(scan.diseaseName, style = MaterialTheme.typography.titleMedium)
                                                Spacer(Modifier.height(4.dp))
                                                StatusBadge(
                                                    label = "${scan.confidencePercent.toInt()}% match",
                                                    containerColor = if (scan.healthy) MaterialTheme.colorScheme.primaryContainer
                                                    else MaterialTheme.colorScheme.tertiaryContainer,
                                                    contentColor = if (scan.healthy) MaterialTheme.colorScheme.onPrimaryContainer
                                                    else MaterialTheme.colorScheme.onTertiaryContainer
                                                )
                                            }
                                            IconButton(onClick = { onDeleteScan(scan.id) }) {
                                                Icon(Icons.Default.Delete, contentDescription = "Delete scan", tint = MaterialTheme.colorScheme.error)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            1 -> {
                if (reminders.isEmpty()) {
                    EmptyStateView(
                        icon = Icons.Default.EventNote,
                        title = if (isTe) "రిమైండర్లు లేవు" else "No Crop Reminders",
                        description = if (isTe)
                            "పంట క్యాలెండర్ నుండి నీటిపారుదల లేదా ఎరువుల రిమైండర్లను జోడించండి."
                        else
                            "Add irrigation, fertilizer, or harvest reminders from the Crop Calendar."
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(reminders, key = { it.id }) { r ->
                            ManaCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Checkbox(checked = r.completed, onCheckedChange = { onToggleReminder(r) })
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = r.activityTitle,
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                textDecoration = if (r.completed) TextDecoration.LineThrough else TextDecoration.None
                                            )
                                        )
                                        Text(
                                            text = "${r.cropName} · ${r.dueDateIso}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(onClick = { onDeleteReminder(r.id) }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete reminder")
                                    }
                                }
                            }
                        }
                    }
                }
            }
            2 -> {
                if (profitRecords.isEmpty()) {
                    EmptyStateView(
                        icon = Icons.Default.Calculate,
                        title = if (isTe) "సేవ్ చేసిన లెక్కింపులు లేవు" else "No Saved Profit Records",
                        description = if (isTe)
                            "లాభం & ఖర్చుల కాలిక్యులేటర్ నుండి మీ అంచనాలను సేవ్ చేయండి."
                        else
                            "Save estimates from the Profit & Expense Calculator to review them here."
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(profitRecords, key = { it.id }) { rec ->
                            ManaCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${rec.cropName} (${rec.fieldSize} ${rec.areaUnit})", style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            "Cost: ₹%,.0f · Revenue: ₹%,.0f".format(Locale.US, rec.totalExpenses, rec.expectedRevenue),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            "Profit: ₹%,.0f".format(Locale.US, rec.expectedProfit),
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = if (rec.expectedProfit >= 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                                        )
                                    }
                                    IconButton(onClick = { onDeleteProfitRecord(rec.id) }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete profit record")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    inspectScan?.let { scan ->
        AlertDialog(
            onDismissRequest = { inspectScan = null },
            title = { Text("${scan.cropName} — ${scan.diseaseName}") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    DiseaseResultDetailCard(scan = scan, language = language)
                }
            },
            confirmButton = {
                TextButton(onClick = { inspectScan = null }) { Text(strings.btnClose) }
            }
        )
    }

    comparePair?.let { (a, b) ->
        AlertDialog(
            onDismissRequest = { comparePair = null },
            title = { Text(if (isTe) "స్కాన్‌ల పోలిక" else "Scan Comparison") },
            text = {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(if (isTe) "తాజా స్కాన్" else "Latest", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        Text(a.cropName, style = MaterialTheme.typography.titleSmall)
                        Text(a.diseaseName, style = MaterialTheme.typography.bodySmall)
                        Text("${a.confidencePercent.toInt()}% match", style = MaterialTheme.typography.labelSmall)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(if (isTe) "మునుపటి స్కాన్" else "Previous", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(b.cropName, style = MaterialTheme.typography.titleSmall)
                        Text(b.diseaseName, style = MaterialTheme.typography.bodySmall)
                        Text("${b.confidencePercent.toInt()}% match", style = MaterialTheme.typography.labelSmall)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { comparePair = null }) { Text(strings.btnDone) }
            }
        )
    }
}
