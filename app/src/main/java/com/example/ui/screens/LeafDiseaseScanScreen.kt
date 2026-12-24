package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.filled.Biotech
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.example.R
import com.example.data.AppStrings
import com.example.model.AppLanguage
import com.example.model.DiseaseScan
import com.example.ui.components.LanguageDropdownChip
import com.example.ui.components.ManaCard
import com.example.ui.components.NoticeBanner
import com.example.ui.components.StatusBadge
import com.example.ui.components.SubScreenHeader
import com.example.viewmodel.ScanUiState
import java.io.File

@Composable
fun LeafDiseaseScanScreen(
    language: AppLanguage,
    scanState: ScanUiState,
    confidenceThresholdPercent: Int,
    onLanguageChange: (AppLanguage) -> Unit,
    onAnalyzeBitmap: (Bitmap) -> Unit,
    onReset: () -> Unit,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val isTe = language == AppLanguage.TE
    val strings = remember(language) { AppStrings.forLanguage(language) }

    var selectedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var tempCameraUri by remember { mutableStateOf<Uri?>(null) }
    var mediaError by remember { mutableStateOf<String?>(null) }

    fun loadBitmap(uri: Uri): Bitmap? = try {
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream)
        }
    } catch (_: Exception) { null }

    fun createCameraUri(): Uri {
        val dir = File(context.cacheDir, "camera_captures").apply { mkdirs() }
        val file = File(dir, "leaf_${System.currentTimeMillis()}.jpg")
        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }

    val photoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val bmp = loadBitmap(uri)
            if (bmp != null) {
                selectedBitmap = bmp
                mediaError = null
                onReset()
            } else {
                mediaError = if (isTe) "చిత్రాన్ని చదవడం సాధ్యం కాలేదు." else "Could not open the selected image."
            }
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = tempCameraUri
        if (success && uri != null) {
            val bmp = loadBitmap(uri)
            if (bmp != null) {
                selectedBitmap = bmp
                mediaError = null
                onReset()
            }
        }
    }

    val cameraPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val uri = createCameraUri()
            tempCameraUri = uri
            cameraLauncher.launch(uri)
        } else {
            mediaError = if (isTe)
                "ఫోటో తీయడానికి కెమెరా అనుమతి అవసరం. గ్యాలరీ నుండి కూడా ఎంచుకోవచ్చు."
            else
                "Camera permission is needed to capture a leaf photo. You can also choose from gallery."
        }
    }

    fun launchCamera() {
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED
        if (granted) {
            val uri = createCameraUri()
            tempCameraUri = uri
            cameraLauncher.launch(uri)
        } else {
            cameraPermLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        SubScreenHeader(
            title = strings.scanTitle,
            subtitle = strings.scanSubtitle,
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Language selector for result explanations (all 12 languages)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = strings.resultLanguageLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    LanguageDropdownChip(
                        selectedLanguage = language,
                        onLanguageChange = onLanguageChange,
                        modifier = Modifier.testTag("scan_language_chip")
                    )
                }
            }

            // Image Preview / Picker Card
            item {
                ManaCard {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(220.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant),
                            contentAlignment = Alignment.Center
                        ) {
                            val bmp = selectedBitmap
                            if (bmp != null) {
                                Image(
                                    bitmap = bmp.asImageBitmap(),
                                    contentDescription = "Selected crop leaf preview",
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop
                                )
                                IconButton(
                                    onClick = {
                                        selectedBitmap = null
                                        onReset()
                                    },
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(6.dp)
                                        .background(Color(0x99000000), RoundedCornerShape(50))
                                        .testTag("remove_leaf_image_button")
                                ) {
                                    Icon(Icons.Default.Close, contentDescription = "Remove image", tint = Color.White)
                                }
                            } else {
                                Image(
                                    painter = painterResource(id = R.drawable.img_leaf_scan_card),
                                    contentDescription = null,
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop,
                                    alpha = 0.4f
                                )
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(
                                        Icons.Default.CameraAlt,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(44.dp)
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        text = if (isTe) "ఆకు ఫోటోను ఎంచుకోండి" else "Capture or pick a crop leaf photo",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = { launchCamera() },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f).height(48.dp).testTag("scan_camera_button")
                            ) {
                                Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(strings.btnCamera)
                            }
                            OutlinedButton(
                                onClick = {
                                    photoPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f).height(48.dp).testTag("scan_gallery_button")
                            ) {
                                Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(strings.btnGallery)
                            }
                        }

                        if (selectedBitmap != null) {
                            Spacer(Modifier.height(10.dp))
                            Button(
                                onClick = { selectedBitmap?.let(onAnalyzeBitmap) },
                                enabled = scanState !is ScanUiState.Analyzing,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("analyze_leaf_button")
                            ) {
                                if (scanState is ScanUiState.Analyzing) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        strokeWidth = 2.dp
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Text(strings.analyzingText)
                                } else {
                                    Icon(Icons.Default.Biotech, contentDescription = null)
                                    Spacer(Modifier.width(8.dp))
                                    Text(strings.btnAnalyze)
                                }
                            }
                        }
                    }
                }
            }

            if (mediaError != null) {
                item {
                    NoticeBanner(
                        icon = Icons.Default.Warning,
                        text = mediaError.orEmpty(),
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer
                    )
                }
            }

            when (scanState) {
                is ScanUiState.Error -> {
                    item {
                        ManaCard(containerColor = MaterialTheme.colorScheme.errorContainer) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(
                                    text = if (isTe) "విశ్లేషణ సాధ్యం కాలేదు" else "Unable to Complete Analysis",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    scanState.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                                Spacer(Modifier.height(10.dp))
                                OutlinedButton(
                                    onClick = { selectedBitmap?.let(onAnalyzeBitmap) },
                                    border = androidx.compose.foundation.BorderStroke(1.dp, Color.White),
                                    colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
                                ) {
                                    Icon(Icons.Default.Refresh, contentDescription = null)
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (isTe) "మళ్లీ ప్రయత్నించండి" else "Retry")
                                }
                            }
                        }
                    }
                }
                is ScanUiState.Success -> {
                    item {
                        DiseaseResultDetailCard(
                            scan = scanState.result,
                            language = language,
                            thresholdPercent = confidenceThresholdPercent
                        )
                    }
                }
                else -> {
                    item {
                        NoticeBanner(
                            icon = Icons.Default.Info,
                            text = if (isTe)
                                "చిట్కా: ఒకే ఆకును స్పష్టంగా కనిపించేలా పగటి వెలుతురులో ఫోటో తీయండి. కనీస నమ్మక పరిమితి: $confidenceThresholdPercent%."
                            else
                                "Tip: Photograph one affected leaf clearly in natural daylight. Confidence threshold: $confidenceThresholdPercent%. Match confidence is not disease severity."
                        )
                    }
                }
            }

            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}

@Composable
fun DiseaseResultDetailCard(
    scan: DiseaseScan,
    language: AppLanguage = AppLanguage.EN,
    isTe: Boolean = language == AppLanguage.TE,
    thresholdPercent: Int = 70,
) {
    val strings = remember(language, isTe) {
        AppStrings.forLanguage(if (language == AppLanguage.EN && isTe) AppLanguage.TE else language)
    }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ManaCard(
            containerColor = when {
                scan.healthy -> MaterialTheme.colorScheme.primaryContainer
                scan.uncertain -> MaterialTheme.colorScheme.surfaceVariant
                else -> MaterialTheme.colorScheme.tertiaryContainer
            }
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusBadge(
                        label = when {
                            scan.healthy -> strings.statusHealthy
                            scan.uncertain -> strings.statusUncertain
                            else -> strings.statusDetected
                        },
                        containerColor = when {
                            scan.healthy -> MaterialTheme.colorScheme.primary
                            scan.uncertain -> MaterialTheme.colorScheme.outline
                            else -> MaterialTheme.colorScheme.tertiary
                        },
                        contentColor = Color.White
                    )
                    Icon(
                        imageVector = if (scan.healthy) Icons.Default.CheckCircle else Icons.Default.Warning,
                        contentDescription = null,
                        tint = if (scan.healthy) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text(scan.cropName, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(scan.diseaseName, style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold))
                Spacer(Modifier.height(10.dp))
                Text(
                    text = if (isTe) "అంచనా సరిపోలిక: ${scan.confidencePercent.toInt()}% (ఇది వ్యాధి తీవ్రత కాదు)"
                    else "Visual match confidence: ${scan.confidencePercent.toInt()}% (threshold: $thresholdPercent% · not severity)",
                    style = MaterialTheme.typography.labelSmall
                )
                Spacer(Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { (scan.confidencePercent / 100.0).toFloat().coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp))
                )
                if (scan.explanation.isNotBlank()) {
                    Spacer(Modifier.height(10.dp))
                    Text(scan.explanation, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }

        if (scan.symptoms.isNotBlank()) InfoSectionCard(Icons.Default.Info, strings.symptomsTitle, scan.symptoms)
        if (scan.causes.isNotBlank()) InfoSectionCard(Icons.Default.Biotech, strings.causesTitle, scan.causes)
        if (scan.prevention.isNotBlank()) InfoSectionCard(Icons.Default.Shield, strings.preventionTitle, scan.prevention)
        if (scan.organicRemedies.isNotBlank()) InfoSectionCard(Icons.Default.Eco, strings.organicRemediesTitle, scan.organicRemedies)
        if (scan.chemicalGuidance.isNotBlank()) {
            InfoSectionCard(Icons.Default.Science, strings.chemicalGuidanceTitle, scan.chemicalGuidance)
        }
        if (scan.recoverySteps.isNotBlank()) InfoSectionCard(Icons.Default.CheckCircle, strings.recoveryStepsTitle, scan.recoverySteps)
    }
}

@Composable
private fun InfoSectionCard(icon: ImageVector, title: String, body: String) {
    ManaCard {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(title, style = MaterialTheme.typography.titleSmall)
            }
            Spacer(Modifier.height(6.dp))
            Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
