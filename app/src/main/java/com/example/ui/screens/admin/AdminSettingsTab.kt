package com.example.ui.screens.admin

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.AppLanguage
import com.example.model.AppSettings
import com.example.ui.components.ManaCard
import com.example.ui.components.NoticeBanner
import com.example.ui.components.SectionTitle
import org.json.JSONArray

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminSettingsTab(
    settings: AppSettings?,
    onSaveExtendedSettings: (AppSettings) -> Unit,
) {
    var threshold by remember(settings?.confidenceThreshold) {
        mutableFloatStateOf((settings?.confidenceThreshold ?: 0.70).toFloat())
    }
    var activeModelVersion by remember(settings?.activeModelVersion) {
        mutableStateOf(settings?.activeModelVersion ?: "ManaForm Vision AI")
    }
    var fallbackMessage by remember(settings?.uncertainFallbackMessage) {
        mutableStateOf(
            settings?.uncertainFallbackMessage?.ifBlank {
                "Result confidence is below the approved threshold. Please retake a clear close-up leaf photo in daylight."
            } ?: "Result confidence is below the approved threshold. Please retake a clear close-up leaf photo in daylight."
        )
    }
    var defaultLanguage by remember(settings?.defaultLanguage) {
        mutableStateOf(settings?.defaultLanguage?.ifBlank { "en" } ?: "en")
    }
    var defaultNotifications by remember(settings?.defaultNotificationsEnabled) {
        mutableStateOf(settings?.defaultNotificationsEnabled ?: true)
    }
    var enabledCodes by remember(settings?.enabledLanguagesJson) {
        val parsed = runCatching {
            val raw = settings?.enabledLanguagesJson.orEmpty()
            if (raw.isBlank()) AppLanguage.supportedCodes.toSet()
            else {
                val arr = JSONArray(raw)
                buildSet {
                    for (i in 0 until arr.length()) add(arr.getString(i))
                }.ifEmpty { AppLanguage.supportedCodes.toSet() }
            }
        }.getOrDefault(AppLanguage.supportedCodes.toSet())
        mutableStateOf(parsed)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            NoticeBanner(
                icon = Icons.Default.Info,
                text = "Global settings apply directly to the ManaForm leaf disease scanner and new farmer defaults. Only administrators can modify these controls."
            )
        }

        item {
            ManaCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionTitle(title = "Confidence Threshold & AI Controls")
                    Text(
                        "Minimum Confidence Threshold: ${(threshold * 100).toInt()}%",
                        style = MaterialTheme.typography.titleSmall
                    )
                    Slider(
                        value = threshold,
                        onValueChange = { threshold = it },
                        valueRange = 0.40f..0.95f
                    )
                    OutlinedTextField(
                        value = activeModelVersion,
                        onValueChange = { activeModelVersion = it },
                        label = { Text("Active AI Model Label") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = fallbackMessage,
                        onValueChange = { fallbackMessage = it.take(500) },
                        label = { Text("Uncertain Prediction Fallback Message") },
                        supportingText = { Text("${fallbackMessage.length}/500 characters") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        item {
            ManaCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionTitle(title = "Supported Languages")
                    Text("Tap to enable or disable languages offered in ManaForm:", style = MaterialTheme.typography.bodySmall)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AppLanguage.entries.forEach { lang ->
                            val isOn = lang.code in enabledCodes
                            FilterChip(
                                selected = isOn,
                                onClick = {
                                    enabledCodes = if (isOn && enabledCodes.size > 1) {
                                        enabledCodes - lang.code
                                    } else {
                                        enabledCodes + lang.code
                                    }
                                    if (defaultLanguage !in enabledCodes) {
                                        defaultLanguage = enabledCodes.first()
                                    }
                                },
                                label = { Text(lang.label) }
                            )
                        }
                    }

                    SectionTitle(title = "Default Language")
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AppLanguage.entries.filter { it.code in enabledCodes }.forEach { lang ->
                            FilterChip(
                                selected = defaultLanguage == lang.code,
                                onClick = { defaultLanguage = lang.code },
                                label = { Text(lang.label) }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Default Notifications Enabled", style = MaterialTheme.typography.bodyMedium)
                            Text("Applied to newly registered farmers", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = defaultNotifications,
                            onCheckedChange = { defaultNotifications = it }
                        )
                    }
                }
            }
        }

        item {
            Button(
                onClick = {
                    val arr = JSONArray()
                    enabledCodes.sorted().forEach { arr.put(it) }
                    onSaveExtendedSettings(
                        AppSettings(
                            confidenceThreshold = threshold.toDouble(),
                            activeModelVersion = activeModelVersion.trim().ifBlank { "ManaForm Vision AI" },
                            activeModelId = settings?.activeModelId.orEmpty(),
                            enabledLanguagesJson = arr.toString(),
                            defaultLanguage = defaultLanguage,
                            defaultNotificationsEnabled = defaultNotifications,
                            uncertainFallbackMessage = fallbackMessage.trim(),
                        )
                    )
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("admin_save_extended_settings_button")
            ) {
                Icon(Icons.Default.Save, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Save Application Settings")
            }
        }
    }
}
