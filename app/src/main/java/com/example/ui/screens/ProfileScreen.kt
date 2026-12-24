package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LocationCity
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.AppStrings
import com.example.data.IndiaLocations
import com.example.data.NotificationPrefs
import com.example.model.AppLanguage
import com.example.model.FarmerProfile
import com.example.model.UserProfile
import com.example.ui.components.AdminLoginDialog
import com.example.ui.components.CountryCodePickerDialog
import com.example.ui.components.LanguagePickerDialog
import com.example.ui.components.ManaCard
import com.example.ui.components.SearchablePickerDialog
import com.example.ui.components.SectionTitle
import com.example.ui.components.StatusBadge

@Composable
fun ProfileScreen(
    farmerProfile: FarmerProfile?,
    profile: UserProfile?,
    notificationPrefs: NotificationPrefs,
    language: AppLanguage,
    isAdmin: Boolean,
    isAuthenticated: Boolean,
    onLanguageChange: (AppLanguage) -> Unit,
    onSaveProfile: (
        fullName: String,
        countryCode: String,
        phoneDigits: String,
        state: String,
        district: String,
        language: AppLanguage,
        notifyIrrigation: Boolean,
        notifyFertilizer: Boolean,
        notifyDiseaseAlerts: Boolean,
        notifyWeather: Boolean,
        notifyMarket: Boolean,
    ) -> Unit,
    onOpenAdmin: () -> Unit,
    onAdminAuthenticated: () -> Unit,
    onAdminSignInChecking: (Boolean) -> Unit,
    onSignOut: () -> Unit,
) {
    val strings = remember(language) { AppStrings.forLanguage(language) }

    val initialName = farmerProfile?.farmerName?.ifBlank { null } ?: profile?.fullName.orEmpty()
    val initialCode = farmerProfile?.countryCode?.ifBlank { null } ?: "+91"
    val initialRawPhone = farmerProfile?.phoneNumber?.removePrefix(initialCode)?.filter { it.isDigit() }
        ?: profile?.mobile?.filter { it.isDigit() }.orEmpty()
    val initialState = farmerProfile?.state?.ifBlank { null } ?: profile?.state.orEmpty()
    val initialDistrict = farmerProfile?.district?.ifBlank { null } ?: profile?.district.orEmpty()

    var fullName by remember(initialName) { mutableStateOf(initialName) }
    var countryCode by remember(initialCode) { mutableStateOf(initialCode) }
    var phoneDigits by remember(initialRawPhone) { mutableStateOf(initialRawPhone) }
    var selectedState by remember(initialState) { mutableStateOf(initialState) }
    var selectedDistrict by remember(initialDistrict) { mutableStateOf(initialDistrict) }
    var selectedLang by remember(language) { mutableStateOf(language) }
    var validationError by remember { mutableStateOf<String?>(null) }

    var nIrr by remember(notificationPrefs.notifyIrrigation) { mutableStateOf(notificationPrefs.notifyIrrigation) }
    var nFert by remember(notificationPrefs.notifyFertilizer) { mutableStateOf(notificationPrefs.notifyFertilizer) }
    var nAlert by remember(notificationPrefs.notifyDiseaseAlerts) { mutableStateOf(notificationPrefs.notifyDiseaseAlerts) }
    var nWeather by remember(notificationPrefs.notifyWeather) { mutableStateOf(notificationPrefs.notifyWeather) }
    var nMarket by remember(notificationPrefs.notifyMarket) { mutableStateOf(notificationPrefs.notifyMarket) }

    var showCountryDialog by remember { mutableStateOf(false) }
    var showStateDialog by remember { mutableStateOf(false) }
    var showDistrictDialog by remember { mutableStateOf(false) }
    var showLanguageDialog by remember { mutableStateOf(false) }
    var showAdminDialog by remember { mutableStateOf(false) }

    val availableDistricts = remember(selectedState) {
        IndiaLocations.districtsForState(selectedState)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            ManaCard {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(64.dp)
                    ) {
                        if (!profile?.photoUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = profile?.photoUrl,
                                contentDescription = "Profile photo",
                                modifier = Modifier.fillMaxSize().clip(CircleShape),
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.Person, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(32.dp))
                            }
                        }
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = initialName.ifBlank { "Farmer" },
                            style = MaterialTheme.typography.titleLarge
                        )
                        val displayLocation = listOf(initialDistrict, initialState).filter { it.isNotBlank() }.joinToString(", ")
                        if (displayLocation.isNotBlank()) {
                            Text(
                                text = displayLocation,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (initialRawPhone.isNotBlank()) {
                            Text(
                                text = "$initialCode $initialRawPhone",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            StatusBadge(
                                label = if (isAdmin) "Administrator" else strings.profileBadgeFarmer,
                                containerColor = if (isAdmin) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primaryContainer,
                                contentColor = if (isAdmin) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            if (farmerProfile?.syncedToCloud == true) {
                                Icon(
                                    Icons.Default.CloudDone,
                                    contentDescription = "Synced to cloud",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        if (isAdmin) {
            item {
                Button(
                    onClick = onOpenAdmin,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().height(52.dp).testTag("profile_admin_button")
                ) {
                    Icon(Icons.Default.AdminPanelSettings, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Open Admin Console")
                }
            }
        }

        item {
            SectionTitle(title = strings.profileTitle)
            Spacer(Modifier.height(8.dp))
            ManaCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = fullName,
                        onValueChange = { fullName = it; validationError = null },
                        label = { Text(strings.labelFullName) },
                        placeholder = { Text(strings.placeholderFullName) },
                        leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().testTag("profile_name_input")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            onClick = { showCountryDialog = true },
                            shape = RoundedCornerShape(14.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.heightIn(min = 56.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(countryCode, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold))
                                Icon(Icons.Default.ArrowDropDown, contentDescription = "Country code")
                            }
                        }
                        OutlinedTextField(
                            value = phoneDigits,
                            onValueChange = { phoneDigits = it.filter { ch -> ch.isDigit() }.take(15); validationError = null },
                            label = { Text(strings.labelPhone) },
                            leadingIcon = { Icon(Icons.Default.Phone, contentDescription = null) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f).testTag("profile_phone_input")
                        )
                    }
                    Text(
                        text = strings.hintPhoneUnverified,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    PickerField(
                        label = strings.labelState,
                        value = selectedState,
                        placeholder = strings.placeholderState,
                        leadingIcon = Icons.Default.Map,
                        enabled = true,
                        onClick = { showStateDialog = true },
                        modifier = Modifier.testTag("profile_state_picker")
                    )

                    PickerField(
                        label = strings.labelDistrict,
                        value = selectedDistrict,
                        placeholder = if (selectedState.isBlank()) strings.hintSelectStateFirst else strings.placeholderDistrict,
                        leadingIcon = Icons.Default.LocationCity,
                        enabled = selectedState.isNotBlank(),
                        onClick = { if (selectedState.isNotBlank()) showDistrictDialog = true },
                        modifier = Modifier.testTag("profile_district_picker")
                    )

                    PickerField(
                        label = strings.labelLanguage,
                        value = "${selectedLang.nativeLabel} (${selectedLang.label})",
                        placeholder = strings.labelLanguage,
                        leadingIcon = Icons.Default.Language,
                        enabled = true,
                        onClick = { showLanguageDialog = true },
                        modifier = Modifier.testTag("profile_language_picker")
                    )

                    if (validationError != null) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = validationError.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }
            }
        }

        item {
            SectionTitle(title = strings.notificationsTitle)
            Spacer(Modifier.height(8.dp))
            ManaCard {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                    PrefToggle(strings.notifyIrrigation, nIrr) { nIrr = it }
                    PrefToggle(strings.notifyFertilizer, nFert) { nFert = it }
                    PrefToggle(strings.notifyDiseaseAlerts, nAlert) { nAlert = it }
                    PrefToggle(strings.notifyWeather, nWeather) { nWeather = it }
                    PrefToggle(strings.notifyMarket, nMarket) { nMarket = it }
                }
            }
        }

        item {
            Button(
                onClick = {
                    val cleanName = fullName.trim()
                    val cleanPhone = phoneDigits.filter { it.isDigit() }
                    val err = when {
                        cleanName.length < 2 -> strings.errNameRequired
                        !IndiaLocations.validatePhoneNumber(countryCode, cleanPhone) -> strings.errPhoneInvalid
                        selectedState.isBlank() -> strings.errStateRequired
                        selectedDistrict.isBlank() -> strings.errDistrictRequired
                        !IndiaLocations.isDistrictValidForState(selectedState, selectedDistrict) -> strings.errDistrictMismatch
                        else -> null
                    }
                    if (err != null) {
                        validationError = err
                    } else {
                        validationError = null
                        onSaveProfile(
                            cleanName, countryCode, cleanPhone, selectedState, selectedDistrict,
                            selectedLang, nIrr, nFert, nAlert, nWeather, nMarket
                        )
                    }
                },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("save_profile_button")
            ) {
                Icon(Icons.Default.Save, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(strings.btnSaveProfile)
            }
        }

        item {
            ManaCard(containerColor = MaterialTheme.colorScheme.surfaceVariant) {
                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.Top) {
                    Icon(Icons.Default.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = strings.recoveryNotice,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item {
            if (isAuthenticated) {
                OutlinedButton(
                    onClick = onSignOut,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("sign_out_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Sign Out Admin Session")
                }
            } else {
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    TextButton(
                        onClick = { showAdminDialog = true },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("profile_admin_login_link")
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
                }
            }
            Spacer(Modifier.height(20.dp))
        }
    }

    if (showCountryDialog) {
        CountryCodePickerDialog(
            selectedCode = countryCode,
            onSelect = { countryCode = it.code; validationError = null },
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
            onSelect = { selectedDistrict = it; validationError = null },
            onDismiss = { showDistrictDialog = false }
        )
    }

    if (showLanguageDialog) {
        LanguagePickerDialog(
            title = strings.labelLanguage,
            selectedLanguage = selectedLang,
            onSelect = { lang ->
                selectedLang = lang
                onLanguageChange(lang)
            },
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
private fun PrefToggle(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
