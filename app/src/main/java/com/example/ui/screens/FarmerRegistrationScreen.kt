package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LocationCity
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AppStrings
import com.example.data.IndiaLocations
import com.example.model.AppLanguage
import com.example.ui.components.AdminLoginDialog
import com.example.ui.components.CountryCodePickerDialog
import com.example.ui.components.LanguageDropdownChip
import com.example.ui.components.LanguagePickerDialog
import com.example.ui.components.SearchablePickerDialog
import com.example.ui.theme.ForestPrimary
import kotlinx.coroutines.launch

@Composable
fun FarmerRegistrationScreen(
    initialLanguage: AppLanguage = AppLanguage.EN,
    onRegisterFarmer: suspend (
        name: String,
        countryCode: String,
        phone: String,
        state: String,
        district: String,
        language: AppLanguage,
    ) -> Result<String>,
    onAdminAuthenticated: () -> Unit,
    onAdminSignInChecking: (Boolean) -> Unit,
) {
    val scope = rememberCoroutineScope()
    var language by remember { mutableStateOf(initialLanguage) }
    val strings = remember(language) { AppStrings.forLanguage(language) }

    var farmerName by remember { mutableStateOf("") }
    var countryCode by remember { mutableStateOf("+91") }
    var phoneDigits by remember { mutableStateOf("") }
    var selectedState by remember { mutableStateOf("") }
    var selectedDistrict by remember { mutableStateOf("") }

    var validationError by remember { mutableStateOf<String?>(null) }
    var isSaving by remember { mutableStateOf(false) }

    var showCountryDialog by remember { mutableStateOf(false) }
    var showStateDialog by remember { mutableStateOf(false) }
    var showDistrictDialog by remember { mutableStateOf(false) }
    var showLanguageDialog by remember { mutableStateOf(false) }
    var showAdminDialog by remember { mutableStateOf(false) }

    val availableDistricts = remember(selectedState) {
        IndiaLocations.districtsForState(selectedState)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Subtle natural farmland backdrop with soft light scrim
        Image(
            painter = painterResource(id = R.drawable.img_auth_farm),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to Color(0xF5FFFFFF),
                            0.35f to Color(0xF2FFFFFF),
                            0.72f to Color(0xFAFFFFFF),
                            1.0f to Color(0xFFFFFFFF),
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .widthIn(max = 520.dp)
                .align(Alignment.TopCenter),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top bar with instant 12-language switcher
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                LanguageDropdownChip(
                    selectedLanguage = language,
                    onLanguageChange = { language = it },
                    modifier = Modifier.testTag("reg_top_language_chip")
                )
            }

            Spacer(Modifier.height(6.dp))

            // Brand header
            Surface(
                shape = CircleShape,
                color = ForestPrimary,
                shadowElevation = 4.dp,
                modifier = Modifier.size(68.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_manaform_logo_fg),
                    contentDescription = "ManaForm logo",
                    modifier = Modifier.fillMaxSize().clip(CircleShape),
                    contentScale = ContentScale.Crop
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = "ManaForm",
                style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold),
                color = ForestPrimary
            )
            Text(
                text = strings.regTitle,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = strings.regSubtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(18.dp))

            // Registration Form Card
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 3.dp,
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // A. Farmer Name
                    OutlinedTextField(
                        value = farmerName,
                        onValueChange = {
                            farmerName = it
                            validationError = null
                        },
                        label = { Text(strings.labelFullName) },
                        placeholder = { Text(strings.placeholderFullName) },
                        leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().testTag("reg_name_input")
                    )

                    // B. Phone Number (Country Code + Unverified Contact Number, NO OTP)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                onClick = { showCountryDialog = true },
                                shape = RoundedCornerShape(14.dp),
                                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                color = MaterialTheme.colorScheme.surface,
                                modifier = Modifier.heightIn(min = 56.dp).testTag("reg_country_code_picker")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = countryCode,
                                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold)
                                    )
                                    Icon(Icons.Default.ArrowDropDown, contentDescription = "Select country code")
                                }
                            }
                            OutlinedTextField(
                                value = phoneDigits,
                                onValueChange = { raw ->
                                    phoneDigits = raw.filter { it.isDigit() }.take(15)
                                    validationError = null
                                },
                                label = { Text(strings.labelPhone) },
                                placeholder = { Text("9876543210") },
                                leadingIcon = { Icon(Icons.Default.Phone, contentDescription = null) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f).testTag("reg_phone_input")
                            )
                        }
                        Text(
                            text = strings.hintPhoneUnverified,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 4.dp)
                        )
                    }

                    // C. State (Searchable Dropdown — All 28 States + 8 UTs)
                    PickerField(
                        label = strings.labelState,
                        value = selectedState,
                        placeholder = strings.placeholderState,
                        leadingIcon = Icons.Default.Map,
                        enabled = true,
                        onClick = { showStateDialog = true },
                        modifier = Modifier.testTag("reg_state_picker")
                    )

                    // D. District (Searchable Dependent Dropdown — Disabled until State selected)
                    PickerField(
                        label = strings.labelDistrict,
                        value = selectedDistrict,
                        placeholder = if (selectedState.isBlank()) strings.hintSelectStateFirst else strings.placeholderDistrict,
                        leadingIcon = Icons.Default.LocationCity,
                        enabled = selectedState.isNotBlank(),
                        onClick = { if (selectedState.isNotBlank()) showDistrictDialog = true },
                        modifier = Modifier.testTag("reg_district_picker")
                    )

                    // E. Preferred Language (All 12 Languages)
                    PickerField(
                        label = strings.labelLanguage,
                        value = "${language.nativeLabel} (${language.label})",
                        placeholder = strings.labelLanguage,
                        leadingIcon = Icons.Default.Language,
                        enabled = true,
                        onClick = { showLanguageDialog = true },
                        modifier = Modifier.testTag("reg_language_picker")
                    )

                    // Validation Error Banner
                    if (validationError != null) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = validationError.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(2.dp))

                    // Continue to ManaForm button
                    Button(
                        onClick = {
                            val cleanName = farmerName.trim()
                            val cleanPhone = phoneDigits.filter { it.isDigit() }
                            val error = when {
                                cleanName.length < 2 -> strings.errNameRequired
                                !IndiaLocations.validatePhoneNumber(countryCode, cleanPhone) -> strings.errPhoneInvalid
                                selectedState.isBlank() -> strings.errStateRequired
                                selectedDistrict.isBlank() -> strings.errDistrictRequired
                                !IndiaLocations.isDistrictValidForState(selectedState, selectedDistrict) -> strings.errDistrictMismatch
                                else -> null
                            }
                            if (error != null) {
                                validationError = error
                                return@Button
                            }
                            isSaving = true
                            validationError = null
                            scope.launch {
                                onRegisterFarmer(cleanName, countryCode, cleanPhone, selectedState, selectedDistrict, language)
                                    .onFailure { err ->
                                        validationError = err.message ?: strings.genericError
                                    }
                                isSaving = false
                            }
                        },
                        enabled = !isSaving,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("continue_to_manaform_button")
                    ) {
                        if (isSaving) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(strings.msgSaving)
                        } else {
                            Text(
                                text = strings.btnContinue,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                            )
                            Spacer(Modifier.width(8.dp))
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            // Honest local storage & recovery note
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.Top
            ) {
                Icon(
                    Icons.Default.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp).padding(top = 2.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = strings.recoveryNotice,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(Modifier.height(6.dp))

            // Discrete verified administrator login link (keeps farmer flow completely free of Google Sign-In)
            TextButton(
                onClick = { showAdminDialog = true },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("admin_portal_link")
            ) {
                Icon(
                    Icons.Default.AdminPanelSettings,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = strings.adminPortalLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(16.dp))
        }
    }

    if (showCountryDialog) {
        CountryCodePickerDialog(
            selectedCode = countryCode,
            onSelect = {
                countryCode = it.code
                validationError = null
            },
            onDismiss = { showCountryDialog = false }
        )
    }

    if (showStateDialog) {
        SearchablePickerDialog(
            title = strings.labelState,
            items = IndiaLocations.allStates,
            selectedItem = selectedState,
            searchPlaceholder = strings.searchPlaceholder,
            noMatchesText = strings.noMatchesFound,
            onSelect = { newState ->
                if (newState != selectedState) {
                    selectedState = newState
                    // Automatically clear district whenever state changes
                    selectedDistrict = ""
                }
                validationError = null
            },
            onDismiss = { showStateDialog = false }
        )
    }

    if (showDistrictDialog) {
        SearchablePickerDialog(
            title = strings.labelDistrict,
            items = availableDistricts,
            selectedItem = selectedDistrict,
            searchPlaceholder = strings.searchPlaceholder,
            noMatchesText = strings.noMatchesFound,
            onSelect = { newDistrict ->
                selectedDistrict = newDistrict
                validationError = null
            },
            onDismiss = { showDistrictDialog = false }
        )
    }

    if (showLanguageDialog) {
        LanguagePickerDialog(
            title = strings.labelLanguage,
            selectedLanguage = language,
            onSelect = { language = it },
            onDismiss = { showLanguageDialog = false }
        )
    }

    if (showAdminDialog) {
        AdminLoginDialog(
            onAdminAuthenticated = {
                showAdminDialog = false
                onAdminAuthenticated()
            },
            onAdminSignInChecking = onAdminSignInChecking,
            onDismiss = { showAdminDialog = false }
        )
    }
}

@Composable
fun PickerField(
    label: String,
    value: String,
    placeholder: String,
    leadingIcon: androidx.compose.ui.graphics.vector.ImageVector,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (enabled) com.example.ui.theme.ForestHeading
            else com.example.ui.theme.SecondaryCharcoal,
            modifier = Modifier.padding(start = 4.dp, bottom = 4.dp)
        )
        Surface(
            shape = RoundedCornerShape(14.dp),
            border = androidx.compose.foundation.BorderStroke(
                1.dp,
                com.example.ui.theme.InputBorder
            ),
            color = if (enabled) com.example.ui.theme.InputBackground
            else com.example.ui.theme.InputBackground,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 54.dp)
                .clip(RoundedCornerShape(14.dp))
                .clickable(enabled = enabled, onClick = onClick)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = if (enabled) com.example.ui.theme.ForestHeading
                    else com.example.ui.theme.SecondaryCharcoal,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(12.dp))
                Text(
                    text = value.ifBlank { placeholder },
                    style = MaterialTheme.typography.bodyLarge,
                    color = when {
                        value.isNotBlank() -> com.example.ui.theme.BodyCharcoal
                        enabled -> com.example.ui.theme.SecondaryCharcoal
                        else -> com.example.ui.theme.SecondaryCharcoal
                    },
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = Icons.Default.ArrowDropDown,
                    contentDescription = null,
                    tint = if (enabled) com.example.ui.theme.ForestHeading
                    else com.example.ui.theme.SecondaryCharcoal
                )
            }
        }
    }
}
