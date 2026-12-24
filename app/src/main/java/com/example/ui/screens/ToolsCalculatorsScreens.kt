package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.AgronomyCalculators
import com.example.model.AppLanguage
import com.example.model.AreaUnit
import com.example.model.ProfitRecord
import com.example.ui.components.ManaCard
import com.example.ui.components.NoticeBanner
import com.example.ui.components.SectionTitle
import com.example.ui.components.SubScreenHeader
import com.example.ui.theme.ForestPrimary
import com.example.ui.theme.LeafAccentBright
import com.example.ui.theme.SoilBrown
import com.example.ui.theme.SunAmber
import com.example.ui.theme.WaterBlue
import com.example.viewmodel.WeatherUiState
import java.util.Locale

@Composable
fun IrrigationScreen(
    language: AppLanguage,
    weatherState: WeatherUiState,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)
    val isTe = language == AppLanguage.TE

    var selectedCrop by remember { mutableStateOf(AgronomyCalculators.supportedCrops.first()) }
    var selectedSoil by remember { mutableStateOf(AgronomyCalculators.soilTypes.first()) }
    var selectedStage by remember { mutableStateOf(AgronomyCalculators.growthStages[1]) }
    var unit by remember { mutableStateOf(AreaUnit.ACRES) }
    var sizeText by remember { mutableStateOf("2") }
    var daysSinceText by remember { mutableStateOf("4") }

    val rainProb = (weatherState as? WeatherUiState.Success)?.report?.rainProbability ?: 15
    val tempC = (weatherState as? WeatherUiState.Success)?.report?.currentTempC ?: 30.0
    val hasLiveWeather = weatherState is WeatherUiState.Success

    val result = remember(selectedCrop, selectedSoil, selectedStage, sizeText, unit, daysSinceText, rainProb, tempC) {
        AgronomyCalculators.estimateIrrigation(
            crop = selectedCrop,
            soilType = selectedSoil,
            growthStage = selectedStage,
            fieldSize = sizeText.toDoubleOrNull()?.coerceAtLeast(0.05) ?: 1.0,
            unit = unit,
            daysSinceLastIrrigation = daysSinceText.toIntOrNull()?.coerceIn(0, 30) ?: 4,
            rainProbability = rainProb,
            tempC = tempC,
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        SubScreenHeader(
            title = if (isTe) "నీటిపారుదల సలహా" else "Irrigation Planner",
            subtitle = if (isTe) "అంచనా ఆధారిత నీటి ప్రణాళిక" else "Estimate-based watering schedule",
            onBack = onBack
        )
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                NoticeBanner(
                    icon = Icons.Default.Info,
                    text = if (isTe)
                        "గమనిక: నేల తేమ శాతం భౌతిక సెన్సార్ రీడింగ్ కాదు — మీ నేల రకం, పంట దశ, చివరి నీటిపారుదల ఆధారంగా చేసిన అంచనా/సిమ్యులేషన్ మాత్రమే."
                    else
                        "Note: Soil moisture % shown below is an estimate/simulation calculated from soil type, growth stage, and weather forecast — not a physical sensor reading."
                )
            }
            item {
                ChipSelectorRow(if (isTe) "పంట" else "Crop", AgronomyCalculators.supportedCrops, selectedCrop) { selectedCrop = it }
            }
            item {
                ChipSelectorRow(if (isTe) "నేల రకం" else "Soil Type", AgronomyCalculators.soilTypes, selectedSoil) { selectedSoil = it }
            }
            item {
                ChipSelectorRow(if (isTe) "పెరుగుదల దశ" else "Growth Stage", AgronomyCalculators.growthStages, selectedStage) { selectedStage = it }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = sizeText,
                        onValueChange = { sizeText = it },
                        label = { Text(if (isTe) "విస్తీర్ణం" else "Field Size") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = daysSinceText,
                        onValueChange = { daysSinceText = it },
                        label = { Text(if (isTe) "గత తడి (రోజులు)" else "Days Since Water") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(8.dp))
                UnitSelectorRow(unit, isTe) { unit = it }
            }
            item {
                ManaCard(containerColor = MaterialTheme.colorScheme.primaryContainer) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.WaterDrop, contentDescription = null, tint = WaterBlue)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                if (isTe) "అంచనా తేమ (సిమ్యులేషన్): ${result.estimatedMoisturePercent}%"
                                else "Estimated Moisture (Simulated): ${result.estimatedMoisturePercent}%",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                        Text(
                            text = if (hasLiveWeather) "Using live forecast: ${tempC.toInt()}°C, $rainProb% rain chance."
                            else "Using default temperature/rain assumptions (refresh Weather for live forecast).",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${if (isTe) "సరైన సమయం" else "Suggested timing"}: ${result.suggestedTiming}",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                        )
                        Text(
                            text = "${if (isTe) "అంచనా నీటి అవసరం" else "Estimated volume"}: %,d L total (~every ${result.frequencyDays} days)"
                                .format(Locale.US, result.totalWaterLiters),
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(text = result.rainNote, style = MaterialTheme.typography.bodySmall)
                        Spacer(Modifier.height(4.dp))
                        SectionTitle(title = if (isTe) "నీటి పొదుపు సూచనలు" else "Water-Saving Tips")
                        result.savingTips.forEach { tip ->
                            Text("• $tip", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(20.dp)) }
        }
    }
}

@Composable
fun FertilizerScreen(
    language: AppLanguage,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)
    val isTe = language == AppLanguage.TE

    var selectedCrop by remember { mutableStateOf(AgronomyCalculators.supportedCrops.first()) }
    var selectedSoil by remember { mutableStateOf(AgronomyCalculators.soilTypes.first()) }
    var selectedStage by remember { mutableStateOf(AgronomyCalculators.growthStages[1]) }
    var unit by remember { mutableStateOf(AreaUnit.ACRES) }
    var sizeText by remember { mutableStateOf("1") }
    var hasSoilTest by remember { mutableStateOf(false) }

    val result = remember(selectedCrop, selectedSoil, selectedStage, unit, sizeText, hasSoilTest) {
        AgronomyCalculators.estimateFertilizer(
            crop = selectedCrop,
            fieldSize = sizeText.toDoubleOrNull()?.coerceAtLeast(0.05) ?: 1.0,
            unit = unit,
            soilType = selectedSoil,
            growthStage = selectedStage,
            hasSoilTest = hasSoilTest
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        SubScreenHeader(
            title = if (isTe) "ఎరువుల కాలిక్యులేటర్" else "Fertilizer Calculator",
            subtitle = if (isTe) "సూచనాత్మక పోషకాల అంచనా" else "Reference nutrient planning",
            onBack = onBack
        )
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                NoticeBanner(
                    icon = Icons.Default.Info,
                    text = result.advisoryNote
                )
            }
            item { ChipSelectorRow(if (isTe) "పంట" else "Crop", AgronomyCalculators.supportedCrops, selectedCrop) { selectedCrop = it } }
            item { ChipSelectorRow(if (isTe) "నేల రకం" else "Soil Type", AgronomyCalculators.soilTypes, selectedSoil) { selectedSoil = it } }
            item { ChipSelectorRow(if (isTe) "దశ" else "Growth Stage", AgronomyCalculators.growthStages, selectedStage) { selectedStage = it } }
            item {
                OutlinedTextField(
                    value = sizeText,
                    onValueChange = { sizeText = it },
                    label = { Text(if (isTe) "పొలం విస్తీర్ణం" else "Field Size") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                UnitSelectorRow(unit, isTe) { unit = it }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = hasSoilTest, onCheckedChange = { hasSoilTest = it })
                    Text(
                        if (isTe) "నా వద్ద భూసార పరీక్ష (Soil Test) నివేదిక ఉంది"
                        else "I have a soil test report available",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
            item {
                ManaCard {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            if (isTe) "అంచనా కాలానుగుణ పోషకాలు (kg)" else "Estimated Seasonal Nutrients (kg)",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                            NutrientPill("N", "${result.nitrogenKg} kg", ForestPrimary)
                            NutrientPill("P", "${result.phosphorusKg} kg", SunAmber)
                            NutrientPill("K", "${result.potassiumKg} kg", WaterBlue)
                        }
                        SectionTitle(title = if (isTe) "ఎరువుల వర్గాలు" else "Suitable Fertilizer Categories")
                        result.categories.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
                        SectionTitle(title = if (isTe) "వేయవలసిన విధానం" else "Application Schedule")
                        result.schedule.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
                        SectionTitle(title = if (isTe) "సేంద్రియ ప్రత్యామ్నాయాలు" else "Organic Alternatives")
                        result.organicAlternatives.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
                    }
                }
            }
            item { Spacer(Modifier.height(20.dp)) }
        }
    }
}

@Composable
private fun NutrientPill(symbol: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(symbol, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = color)
        Text(value, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
fun ProfitCalculatorScreen(
    language: AppLanguage,
    onSaveRecord: (ProfitRecord) -> Unit,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)
    val isTe = language == AppLanguage.TE

    var cropName by remember { mutableStateOf("Paddy (Rice)") }
    var fieldSize by remember { mutableStateOf("2") }
    var unit by remember { mutableStateOf(AreaUnit.ACRES) }
    var seeds by remember { mutableStateOf("3500") }
    var fertilizer by remember { mutableStateOf("6500") }
    var pesticide by remember { mutableStateOf("3000") }
    var labour by remember { mutableStateOf("12000") }
    var irrigation by remember { mutableStateOf("2500") }
    var transport by remember { mutableStateOf("2000") }
    var other by remember { mutableStateOf("1000") }
    var production by remember { mutableStateOf("40") }
    var sellingPrice by remember { mutableStateOf("2100") }

    val sCost = seeds.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val fCost = fertilizer.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val pCost = pesticide.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val lCost = labour.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val iCost = irrigation.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val tCost = transport.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val oCost = other.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val prod = production.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val price = sellingPrice.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0

    val totalExpenses = sCost + fCost + pCost + lCost + iCost + tCost + oCost
    val expectedRevenue = prod * price
    val expectedProfit = expectedRevenue - totalExpenses

    val chartSegments = listOf(
        "Seeds" to (sCost to ForestPrimary),
        "Fertilizer" to (fCost to LeafAccentBright),
        "Protection" to (pCost to SunAmber),
        "Labour" to (lCost to SoilBrown),
        "Water" to (iCost to WaterBlue),
        "Other" to ((tCost + oCost) to Color(0xFF7A8C7D)),
    )

    Column(modifier = Modifier.fillMaxSize()) {
        SubScreenHeader(
            title = if (isTe) "లాభం & ఖర్చుల లెక్కింపు" else "Profit Calculator",
            subtitle = if (isTe) "మీరు నమోదు చేసిన అంచనా విలువలు" else "User-entered estimate breakdown",
            onBack = onBack
        )
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                val isLoss = expectedProfit < 0
                val summaryTextColor = if (isLoss) Color.White else MaterialTheme.colorScheme.onPrimaryContainer
                ManaCard(
                    containerColor = if (isLoss) MaterialTheme.colorScheme.errorContainer
                    else MaterialTheme.colorScheme.primaryContainer
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text(
                            if (!isLoss) (if (isTe) "అంచనా లాభం" else "Expected Net Profit")
                            else (if (isTe) "అంచనా నష్టం" else "Expected Net Loss"),
                            style = MaterialTheme.typography.labelMedium,
                            color = summaryTextColor
                        )
                        Text(
                            text = "₹%,.0f".format(Locale.US, expectedProfit),
                            style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.Bold),
                            color = summaryTextColor
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column {
                                Text(if (isTe) "మొత్తం ఖర్చులు" else "Total Expenses", style = MaterialTheme.typography.labelSmall, color = summaryTextColor)
                                Text("₹%,.0f".format(Locale.US, totalExpenses), style = MaterialTheme.typography.titleSmall, color = summaryTextColor)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(if (isTe) "అంచనా ఆదాయం" else "Expected Revenue", style = MaterialTheme.typography.labelSmall, color = summaryTextColor)
                                Text("₹%,.0f".format(Locale.US, expectedRevenue), style = MaterialTheme.typography.titleSmall, color = summaryTextColor)
                            }
                        }
                        if (totalExpenses > 0) {
                            Spacer(Modifier.height(14.dp))
                            Canvas(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(18.dp)
                            ) {
                                var xOffset = 0f
                                chartSegments.forEach { (_, pair) ->
                                    val frac = (pair.first / totalExpenses).toFloat()
                                    val w = size.width * frac
                                    if (w > 1f) {
                                        drawRoundRect(
                                            color = pair.second,
                                            topLeft = Offset(xOffset, 0f),
                                            size = Size(w, size.height),
                                            cornerRadius = CornerRadius(4f, 4f)
                                        )
                                        xOffset += w
                                    }
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                chartSegments.filter { it.second.first > 0 }.forEach { (label, pair) ->
                                    val pct = ((pair.first / totalExpenses) * 100).toInt()
                                    Text("$label $pct%", style = MaterialTheme.typography.labelSmall, color = pair.second)
                                }
                            }
                        }
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = cropName,
                    onValueChange = { cropName = it },
                    label = { Text(if (isTe) "పంట పేరు" else "Crop Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = fieldSize,
                    onValueChange = { fieldSize = it },
                    label = { Text(if (isTe) "విస్తీర్ణం" else "Field Size") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(6.dp))
                UnitSelectorRow(unit, isTe) { unit = it }
            }

            item {
                SectionTitle(title = if (isTe) "ఖర్చులు (₹)" else "Expenses (₹)")
                Spacer(Modifier.height(8.dp))
                TwoColFields(if (isTe) "విత్తనాలు" else "Seeds", seeds, { seeds = it }, if (isTe) "ఎరువులు" else "Fertilizer", fertilizer, { fertilizer = it })
                Spacer(Modifier.height(8.dp))
                TwoColFields(if (isTe) "పురుగుమందులు" else "Pesticides", pesticide, { pesticide = it }, if (isTe) "కూలీ" else "Labour", labour, { labour = it })
                Spacer(Modifier.height(8.dp))
                TwoColFields(if (isTe) "నీటిపారుదల" else "Irrigation", irrigation, { irrigation = it }, if (isTe) "రవాణా" else "Transport", transport, { transport = it })
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = other,
                    onValueChange = { other = it },
                    label = { Text(if (isTe) "ఇతర ఖర్చులు (₹)" else "Other Expenses (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            item {
                SectionTitle(title = if (isTe) "దిగుబడి & ధర" else "Yield & Expected Price")
                Spacer(Modifier.height(8.dp))
                TwoColFields(if (isTe) "దిగుబడి (యూనిట్లు)" else "Expected Yield", production, { production = it }, if (isTe) "ధర / యూనిట్ (₹)" else "Price / Unit (₹)", sellingPrice, { sellingPrice = it })
            }

            item {
                Button(
                    onClick = {
                        onSaveRecord(
                            ProfitRecord(
                                cropName = cropName.ifBlank { "Crop" },
                                fieldSize = fieldSize.toDoubleOrNull()?.coerceAtLeast(0.05) ?: 1.0,
                                areaUnit = unit.key,
                                seedsCost = sCost,
                                fertilizerCost = fCost,
                                pesticideCost = pCost,
                                labourCost = lCost,
                                irrigationCost = iCost,
                                transportationCost = tCost,
                                otherCost = oCost,
                                expectedProduction = prod,
                                expectedPrice = price,
                                totalExpenses = totalExpenses,
                                expectedRevenue = expectedRevenue,
                                expectedProfit = expectedProfit,
                            )
                        )
                    },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().height(52.dp).testTag("save_profit_button")
                ) {
                    Icon(Icons.Default.Save, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(if (isTe) "లెక్కింపును సేవ్ చేయండి" else "Save Calculation")
                }
            }
            item { Spacer(Modifier.height(20.dp)) }
        }
    }
}

@Composable
private fun TwoColFields(
    labelA: String, valA: String, onA: (String) -> Unit,
    labelB: String, valB: String, onB: (String) -> Unit,
) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
            value = valA,
            onValueChange = onA,
            label = { Text(labelA) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.weight(1f)
        )
        OutlinedTextField(
            value = valB,
            onValueChange = onB,
            label = { Text(labelB) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
fun ChipSelectorRow(label: String, options: List<String>, selected: String, onSelect: (String) -> Unit) {
    Column {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            options.forEach { option ->
                FilterChip(
                    selected = option == selected,
                    onClick = { onSelect(option) },
                    label = { Text(option) }
                )
            }
        }
    }
}

@Composable
fun UnitSelectorRow(selected: AreaUnit, isTe: Boolean, onSelect: (AreaUnit) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        AreaUnit.entries.forEach { u ->
            FilterChip(
                selected = u == selected,
                onClick = { onSelect(u) },
                label = { Text(if (isTe) u.labelTe else u.labelEn) }
            )
        }
    }
}
