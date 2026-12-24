package com.example.ui.screens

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AppStrings
import com.example.model.AppLanguage
import com.example.ui.components.ManaCard
import com.example.ui.components.SectionTitle
import com.example.ui.theme.LeafSecondaryContainer
import com.example.ui.theme.SunAmber
import com.example.ui.theme.WaterBlue
import com.example.ui.theme.WaterContainer

@Composable
fun ExploreScreen(
    language: AppLanguage,
    isAdmin: Boolean,
    onOpenLeafScan: () -> Unit,
    onOpenWeather: () -> Unit,
    onOpenIrrigation: () -> Unit,
    onOpenFertilizer: () -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenProfit: () -> Unit,
    onOpenShops: () -> Unit,
    onOpenMarket: () -> Unit,
    onOpenAlerts: () -> Unit,
    onOpenAdmin: () -> Unit,
) {
    val isTe = language == AppLanguage.TE
    val strings = AppStrings.forLanguage(language)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = strings.exploreTitle,
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = strings.exploreSubtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(6.dp))
        }

        item {
            SectionTitle(title = if (isTe) "పంట ఆరోగ్యం & వాతావరణం" else "Crop Health & Weather")
        }
        item {
            ExploreRow(
                icon = Icons.Default.CameraAlt,
                title = if (isTe) "AI ఆకు వ్యాధి గుర్తింపు" else "AI Leaf Disease Scanner",
                subtitle = if (isTe) "లక్షణాలు, సేంద్రియ మరియు రసాయన సలహాలు" else "Upload leaf photo for diagnosis & remedies",
                iconTint = MaterialTheme.colorScheme.primary,
                iconBg = MaterialTheme.colorScheme.primaryContainer,
                onClick = onOpenLeafScan,
                tag = "explore_leaf_scan"
            )
        }
        item {
            ExploreRow(
                icon = Icons.Default.Cloud,
                title = if (isTe) "వాతావరణ నివేదిక" else "Live Weather Forecast",
                subtitle = if (isTe) "గంటలవారీ మరియు 7-రోజుల అంచనా" else "Hourly, 7-day forecast & farm advisories",
                iconTint = WaterBlue,
                iconBg = WaterContainer,
                onClick = onOpenWeather,
                tag = "explore_weather"
            )
        }
        item {
            ExploreRow(
                icon = Icons.Default.Warning,
                title = if (isTe) "సమీప వ్యాధి హెచ్చరికలు" else "Nearby Disease Alerts",
                subtitle = if (isTe) "ధృవీకరించబడిన ప్రాంతీయ హెచ్చరికలు" else "Verified regional crop health advisories",
                iconTint = SunAmber,
                iconBg = MaterialTheme.colorScheme.tertiaryContainer,
                onClick = onOpenAlerts,
                tag = "explore_alerts"
            )
        }

        item {
            Spacer(Modifier.height(4.dp))
            SectionTitle(title = if (isTe) "కాలిక్యులేటర్లు & ప్రణాళిక" else "Calculators & Planning")
        }
        item {
            ExploreRow(
                icon = Icons.Default.WaterDrop,
                title = if (isTe) "నీటిపారుదల సలహా" else "Smart Irrigation Planner",
                subtitle = if (isTe) "అంచనా వేసిన తేమ & నీటి పరిమాణం" else "Water estimate & forecast-aware schedule",
                iconTint = WaterBlue,
                iconBg = WaterContainer,
                onClick = onOpenIrrigation,
                tag = "explore_irrigation"
            )
        }
        item {
            ExploreRow(
                icon = Icons.Default.Science,
                title = if (isTe) "ఎరువుల కాలిక్యులేటర్" else "Fertilizer Calculator",
                subtitle = if (isTe) "ఎకరాలు, హెక్టార్లు, సెంట్లు" else "Nutrient reference in acres, hectares, or cents",
                iconTint = MaterialTheme.colorScheme.primary,
                iconBg = LeafSecondaryContainer,
                onClick = onOpenFertilizer,
                tag = "explore_fertilizer"
            )
        }
        item {
            ExploreRow(
                icon = Icons.Default.CalendarMonth,
                title = if (isTe) "పంట క్యాలెండర్" else "Crop Lifecycle Calendar",
                subtitle = if (isTe) "విత్తనం నుండి కోత వరకు మార్గదర్శి" else "Stage-by-stage crop guide & reminders",
                iconTint = SunAmber,
                iconBg = MaterialTheme.colorScheme.tertiaryContainer,
                onClick = onOpenCalendar,
                tag = "explore_calendar"
            )
        }
        item {
            ExploreRow(
                icon = Icons.Default.Calculate,
                title = if (isTe) "లాభం & ఖర్చుల లెక్కింపు" else "Profit & Expense Calculator",
                subtitle = if (isTe) "ఖర్చుల విభజన & లాభం చార్ట్" else "Track input costs, revenue & net profit",
                iconTint = MaterialTheme.colorScheme.primary,
                iconBg = LeafSecondaryContainer,
                onClick = onOpenProfit,
                tag = "explore_profit"
            )
        }

        item {
            Spacer(Modifier.height(4.dp))
            SectionTitle(title = if (isTe) "మార్కెట్ & షాపులు" else "Market & Local Access")
        }
        item {
            ExploreRow(
                icon = Icons.Default.TrendingUp,
                title = if (isTe) "వ్యవసాయ మార్కెట్ ధరలు" else "Market Information",
                subtitle = if (isTe) "ధృవీకరించబడిన మూలం మరియు తేదీతో ధరలు" else "Reported mandi prices with source & date",
                iconTint = SunAmber,
                iconBg = MaterialTheme.colorScheme.tertiaryContainer,
                onClick = onOpenMarket,
                tag = "explore_market"
            )
        }
        item {
            ExploreRow(
                icon = Icons.Default.Storefront,
                title = if (isTe) "సమీప వ్యవసాయ షాపులు" else "Nearby Agri Shops",
                subtitle = if (isTe) "Google Maps ద్వారా విత్తనాలు, ఎరువుల షాపులు" else "Find fertilizer, seed & tool shops on Maps",
                iconTint = WaterBlue,
                iconBg = WaterContainer,
                onClick = onOpenShops,
                tag = "explore_shops"
            )
        }

        if (isAdmin) {
            item {
                Spacer(Modifier.height(6.dp))
                SectionTitle(title = "Administration")
            }
            item {
                ExploreRow(
                    icon = Icons.Default.AdminPanelSettings,
                    title = "Admin Console",
                    subtitle = "Cloud training jobs, model versions, alerts & prices",
                    iconTint = MaterialTheme.colorScheme.onPrimary,
                    iconBg = MaterialTheme.colorScheme.primary,
                    onClick = onOpenAdmin,
                    tag = "explore_admin_console"
                )
            }
        }

        item { Spacer(Modifier.height(14.dp)) }
    }
}

@Composable
private fun ExploreRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    iconTint: Color,
    iconBg: Color,
    onClick: () -> Unit,
    tag: String,
) {
    ManaCard(
        onClick = onClick,
        modifier = Modifier.testTag(tag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(24.dp))
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
