package com.example.ui.screens.admin

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import com.example.data.AdminAssetValidator
import com.example.model.AdminActivityLog
import com.example.ui.components.ManaCard
import com.example.ui.components.NoticeBanner
import com.example.ui.components.SectionTitle
import com.example.ui.components.StatusBadge
import java.text.SimpleDateFormat
import java.util.Locale

private val LOG_FILTERS = listOf("all", "dataset", "training_job", "model", "crop_catalog", "farmer", "settings")

@Composable
fun AdminLogsTab(logs: List<AdminActivityLog>) {
    val context = LocalContext.current
    var filter by remember { mutableStateOf("all") }
    val fmt = remember { SimpleDateFormat("dd MMM HH:mm", Locale.US) }

    val filtered = remember(logs, filter) {
        if (filter == "all") logs else logs.filter { it.targetType == filter }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            NoticeBanner(
                icon = Icons.Default.History,
                text = "Immutable administrator audit trail enforced by Firestore security rules. Records cannot be edited or deleted by clients."
            )
        }

        item {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                LOG_FILTERS.forEach { f ->
                    FilterChip(
                        selected = filter == f,
                        onClick = { filter = f },
                        label = { Text(f.replace('_', ' ').uppercase(Locale.US)) }
                    )
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SectionTitle(title = "Activity Logs (${filtered.size})")
                if (filtered.isNotEmpty()) {
                    OutlinedButton(
                        onClick = {
                            val csv = AdminAssetValidator.buildActivityLogsCsv(filtered)
                            AdminAssetValidator.shareTextReport(context, "ManaForm Admin Activity Logs CSV", csv, "text/csv")
                        },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.testTag("admin_export_logs_csv")
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("CSV")
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                Text(
                    "No activity logs recorded for this filter yet.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        items(filtered, key = { it.id }) { log ->
            val timeText = log.createdAt?.toDate()?.let { fmt.format(it) } ?: "Pending"
            ManaCard {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatusBadge(
                            label = log.action,
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(timeText, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(log.summary, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium))
                    Text(
                        "${log.actorEmail} · ${log.targetType}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
