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
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import com.example.model.AppLanguage
import com.example.model.FarmerProfile
import com.example.ui.components.ManaCard
import com.example.ui.components.NoticeBanner
import com.example.ui.components.SectionTitle
import com.example.ui.components.StatusBadge
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun AdminFarmersTab(
    farmers: List<FarmerProfile>,
    onUpdateAccountStatus: (farmerId: String, farmerName: String, newStatus: String) -> Unit,
) {
    var query by remember { mutableStateOf("") }
    var statusTarget by remember { mutableStateOf<FarmerProfile?>(null) }
    val dateFmt = remember { SimpleDateFormat("dd MMM yyyy", Locale.US) }

    val filtered = remember(farmers, query) {
        val q = query.trim().lowercase(Locale.US)
        if (q.isBlank()) farmers
        else farmers.filter { f ->
            f.farmerName.lowercase(Locale.US).contains(q) ||
                f.phoneNumber.contains(q) ||
                f.state.lowercase(Locale.US).contains(q) ||
                f.district.lowercase(Locale.US).contains(q)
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
                text = "Farmer records synced to Firestore appear here. Private personal logs (leaf scans, chat history, profit records) remain isolated from admin browsing."
            )
        }

        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                label = { Text("Search name, phone, state, or district") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().testTag("admin_farmer_search_input")
            )
        }

        item { SectionTitle(title = "Registered Farmers (${filtered.size} / ${farmers.size})") }

        if (filtered.isEmpty()) {
            item {
                Text(
                    if (farmers.isEmpty()) "No cloud-synced farmer profiles found yet." else "No farmers match your search.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        items(filtered, key = { it.id.ifBlank { it.farmerId } }) { farmer ->
            val isSuspended = farmer.accountStatus == "suspended"
            val langLabel = AppLanguage.fromCode(farmer.preferredLanguage).label
            val regDate = farmer.registrationDate?.toDate()?.let { dateFmt.format(it) } ?: "—"

            ManaCard {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(farmer.farmerName, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                            Text("${farmer.countryCode} ${farmer.phoneNumber} · $langLabel", style = MaterialTheme.typography.bodySmall)
                        }
                        StatusBadge(
                            label = if (isSuspended) "SUSPENDED" else "ACTIVE",
                            containerColor = if (isSuspended) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primaryContainer,
                            contentColor = if (isSuspended) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    Text(
                        "${farmer.district}, ${farmer.state} · Joined $regDate",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(2.dp))
                    OutlinedButton(
                        onClick = { statusTarget = farmer },
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(
                            if (isSuspended) Icons.Default.CheckCircle else Icons.Default.Block,
                            contentDescription = null
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(if (isSuspended) "Reactivate Account" else "Suspend Account")
                    }
                }
            }
        }
    }

    statusTarget?.let { farmer ->
        val nextStatus = if (farmer.accountStatus == "suspended") "active" else "suspended"
        val docId = farmer.id.ifBlank { farmer.farmerId }
        AlertDialog(
            onDismissRequest = { statusTarget = null },
            title = { Text(if (nextStatus == "suspended") "Suspend Farmer Account?" else "Reactivate Farmer Account?") },
            text = {
                Text("Update status for ${farmer.farmerName} (${farmer.district}, ${farmer.state}) to '$nextStatus'. This change is logged in the immutable audit trail.")
            },
            confirmButton = {
                Button(onClick = {
                    onUpdateAccountStatus(docId, farmer.farmerName, nextStatus)
                    statusTarget = null
                }) { Text(if (nextStatus == "suspended") "Suspend" else "Reactivate") }
            },
            dismissButton = { TextButton(onClick = { statusTarget = null }) { Text("Cancel") } }
        )
    }
}
