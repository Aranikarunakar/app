package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.AdminRepository
import com.example.data.AiAssistantRepository
import com.example.data.AppStrings
import com.example.data.FarmerProfileStore
import com.example.data.ManaFormRepository
import com.example.data.UiStrings
import com.example.data.WeatherService
import com.example.data.configureAppCheck
import com.example.data.signOutUser
import com.example.model.AppLanguage
import com.example.model.DataUiState
import com.example.ui.screens.ActivitiesScreen
import com.example.ui.screens.AdminConsoleScreen
import com.example.ui.screens.AssistantScreen
import com.example.ui.screens.CropCalendarScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.DiseaseAlertsScreen
import com.example.ui.screens.ExploreScreen
import com.example.ui.screens.FarmerRegistrationScreen
import com.example.ui.screens.FertilizerScreen
import com.example.ui.screens.IrrigationScreen
import com.example.ui.screens.LeafDiseaseScanScreen
import com.example.ui.screens.MarketPricesScreen
import com.example.ui.screens.NearbyShopsScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.ProfitCalculatorScreen
import com.example.ui.screens.WeatherScreen
import com.example.ui.theme.ManaFormTheme
import com.example.viewmodel.ManaFormViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private enum class MainTab(
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    HOME(Icons.Filled.Home, Icons.Outlined.Home),
    EXPLORE(Icons.Filled.Explore, Icons.Outlined.Explore),
    ASSISTANT(Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome),
    ACTIVITIES(Icons.Filled.History, Icons.Outlined.History),
    PROFILE(Icons.Filled.Person, Icons.Outlined.Person);

    fun label(s: UiStrings): String = when (this) {
        HOME -> s.navHome
        EXPLORE -> s.navExplore
        ASSISTANT -> s.navAssistant
        ACTIVITIES -> s.navActivities
        PROFILE -> s.navProfile
    }
}

private sealed interface SubRoute {
    data object LeafScan : SubRoute
    data object Weather : SubRoute
    data object Irrigation : SubRoute
    data object Fertilizer : SubRoute
    data object Calendar : SubRoute
    data object Profit : SubRoute
    data object Shops : SubRoute
    data object Market : SubRoute
    data object Alerts : SubRoute
    data object Admin : SubRoute
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Step 1: Configure App Check with launch intent before UI, ViewModels, or Firebase calls
        configureAppCheck(this, intent)
        enableEdgeToEdge()

        setContent {
            ManaFormTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    ManaFormRoot()
                }
            }
        }
    }
}

@Composable
private fun ManaFormRoot() {
    val context = LocalContext.current
    val farmerStore = remember { FarmerProfileStore(context.applicationContext) }
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var isAdminSignInChecking by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    val sessionKey = user?.uid ?: "local_farmer"

    key(sessionKey) {
        val vm: ManaFormViewModel = viewModel(
            key = sessionKey,
            factory = viewModelFactory {
                initializer {
                    val app = checkNotNull(this[APPLICATION_KEY])
                    val dbId = app.getString(R.string.firestore_database_id)
                    val db = FirebaseFirestore.getInstance(dbId)
                    ManaFormViewModel(
                        repository = ManaFormRepository(db),
                        adminRepository = AdminRepository(db),
                        farmerStore = farmerStore,
                        aiRepository = AiAssistantRepository(),
                        weatherService = WeatherService(),
                        currentUserId = user?.uid.orEmpty(),
                        initialDisplayName = user?.displayName.orEmpty(),
                        initialEmail = user?.email.orEmpty(),
                        initialPhotoUrl = user?.photoUrl?.toString(),
                        initialPhoneNumber = user?.phoneNumber.orEmpty(),
                    )
                }
            }
        )

        val farmerProfile by vm.farmerProfile.collectAsStateWithLifecycle()
        val language by vm.language.collectAsStateWithLifecycle()

        if ((farmerProfile == null && user == null) || isAdminSignInChecking) {
            FarmerRegistrationScreen(
                initialLanguage = language,
                onRegisterFarmer = { name, code, phone, state, district, lang ->
                    vm.registerOrUpdateFarmer(name, code, phone, state, district, lang)
                },
                onAdminAuthenticated = {
                    isAdminSignInChecking = false
                    currentUser = Firebase.auth.currentUser
                },
                onAdminSignInChecking = { checking ->
                    isAdminSignInChecking = checking
                }
            )
        } else {
            ManaFormAppShell(
                vm = vm,
                isAuthenticated = user != null,
                onAdminAuthenticated = {
                    isAdminSignInChecking = false
                    currentUser = Firebase.auth.currentUser
                },
                onAdminSignInChecking = { checking ->
                    isAdminSignInChecking = checking
                },
                onSignedOut = {
                    isAdminSignInChecking = false
                    currentUser = Firebase.auth.currentUser
                }
            )
        }
    }
}

@Composable
private fun ManaFormAppShell(
    vm: ManaFormViewModel,
    isAuthenticated: Boolean,
    onAdminAuthenticated: () -> Unit,
    onAdminSignInChecking: (Boolean) -> Unit,
    onSignedOut: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    val farmerProfile by vm.farmerProfile.collectAsStateWithLifecycle()
    val profile by vm.userProfile.collectAsStateWithLifecycle()
    val notificationPrefs by vm.notificationPrefs.collectAsStateWithLifecycle()
    val language by vm.language.collectAsStateWithLifecycle()
    val strings = remember(language) { AppStrings.forLanguage(language) }
    val isAdmin by vm.isAdmin.collectAsStateWithLifecycle()
    val appSettings by vm.appSettings.collectAsStateWithLifecycle()
    val scansState by vm.diseaseScans.collectAsStateWithLifecycle()
    val reminders by vm.reminders.collectAsStateWithLifecycle()
    val profitRecords by vm.profitRecords.collectAsStateWithLifecycle()
    val chatMessages by vm.chatMessages.collectAsStateWithLifecycle()
    val alerts by vm.diseaseAlerts.collectAsStateWithLifecycle()
    val marketPrices by vm.marketPrices.collectAsStateWithLifecycle()
    val trainingJobs by vm.trainingJobs.collectAsStateWithLifecycle()
    val selectedJobLogs by vm.selectedJobLogs.collectAsStateWithLifecycle()
    val models by vm.modelVersions.collectAsStateWithLifecycle()
    val datasets by vm.datasets.collectAsStateWithLifecycle()
    val cropCatalog by vm.cropCatalog.collectAsStateWithLifecycle()
    val allFarmers by vm.allFarmers.collectAsStateWithLifecycle()
    val adminActivityLogs by vm.adminActivityLogs.collectAsStateWithLifecycle()
    val backendStatus by vm.backendStatus.collectAsStateWithLifecycle()
    val weatherState by vm.weatherState.collectAsStateWithLifecycle()
    val locationResults by vm.locationResults.collectAsStateWithLifecycle()
    val scanState by vm.scanState.collectAsStateWithLifecycle()
    val isTyping by vm.isAssistantTyping.collectAsStateWithLifecycle()
    val streamingReply by vm.streamingReply.collectAsStateWithLifecycle()
    val assistantError by vm.assistantError.collectAsStateWithLifecycle()
    val snackbarMsg by vm.snackbarMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(snackbarMsg) {
        snackbarMsg?.let {
            snackbarHostState.showSnackbar(it)
            vm.clearSnackbar()
        }
    }

    var activeTab by remember { mutableStateOf(MainTab.HOME) }
    var subRoute by remember { mutableStateOf<SubRoute?>(null) }

    val recentScans = (scansState as? DataUiState.Success)?.data.orEmpty()
    val thresholdPct = (((appSettings?.confidenceThreshold ?: 0.70) * 100.0).toInt()).coerceIn(10, 99)

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = {
                SnackbarHost(snackbarHostState) { data ->
                    androidx.compose.material3.Snackbar(
                        snackbarData = data,
                        containerColor = com.example.ui.theme.SuccessDarkGreen,
                        contentColor = com.example.ui.theme.SuccessOnDark,
                        actionColor = com.example.ui.theme.CreamText
                    )
                }
            },
            bottomBar = {
                if (!useRail && subRoute == null) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.background,
                        tonalElevation = 0.dp
                    ) {
                        MainTab.entries.forEach { tab ->
                            val selected = activeTab == tab
                            val labelText = tab.label(strings)
                            NavigationBarItem(
                                selected = selected,
                                onClick = { activeTab = tab },
                                colors = androidx.compose.material3.NavigationBarItemDefaults.colors(
                                    selectedIconColor = com.example.ui.theme.ForestOnPrimary,
                                    selectedTextColor = com.example.ui.theme.ForestHeading,
                                    indicatorColor = com.example.ui.theme.ForestPrimary,
                                    unselectedIconColor = com.example.ui.theme.SecondaryCharcoal,
                                    unselectedTextColor = com.example.ui.theme.SecondaryCharcoal
                                ),
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = labelText
                                    )
                                },
                                label = { Text(labelText, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail && subRoute == null) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.background,
                        modifier = Modifier.windowInsetsPadding(WindowInsets(0, 0, 0, 0))
                    ) {
                        MainTab.entries.forEach { tab ->
                            val selected = activeTab == tab
                            val labelText = tab.label(strings)
                            NavigationRailItem(
                                selected = selected,
                                onClick = { activeTab = tab },
                                colors = androidx.compose.material3.NavigationRailItemDefaults.colors(
                                    selectedIconColor = com.example.ui.theme.ForestOnPrimary,
                                    selectedTextColor = com.example.ui.theme.ForestHeading,
                                    indicatorColor = com.example.ui.theme.ForestPrimary,
                                    unselectedIconColor = com.example.ui.theme.SecondaryCharcoal,
                                    unselectedTextColor = com.example.ui.theme.SecondaryCharcoal
                                ),
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = labelText
                                    )
                                },
                                label = { Text(labelText, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    when (subRoute) {
                        SubRoute.LeafScan -> LeafDiseaseScanScreen(
                            language = language,
                            scanState = scanState,
                            confidenceThresholdPercent = thresholdPct,
                            onLanguageChange = vm::setLanguage,
                            onAnalyzeBitmap = vm::analyzeLeaf,
                            onReset = vm::resetScan,
                            onBack = { subRoute = null }
                        )
                        SubRoute.Weather -> WeatherScreen(
                            language = language,
                            weatherState = weatherState,
                            searchResults = locationResults,
                            onSearchLocations = vm::searchWeatherLocations,
                            onSelectLocation = vm::refreshWeather,
                            onClearSearch = vm::clearLocationResults,
                            onRefresh = { vm.refreshWeather() },
                            onBack = { subRoute = null }
                        )
                        SubRoute.Irrigation -> IrrigationScreen(
                            language = language,
                            weatherState = weatherState,
                            onBack = { subRoute = null }
                        )
                        SubRoute.Fertilizer -> FertilizerScreen(
                            language = language,
                            onBack = { subRoute = null }
                        )
                        SubRoute.Calendar -> CropCalendarScreen(
                            language = language,
                            onAddReminder = vm::addReminder,
                            onBack = { subRoute = null }
                        )
                        SubRoute.Profit -> ProfitCalculatorScreen(
                            language = language,
                            onSaveRecord = vm::saveProfitRecord,
                            onBack = { subRoute = null }
                        )
                        SubRoute.Shops -> NearbyShopsScreen(
                            language = language,
                            onBack = { subRoute = null }
                        )
                        SubRoute.Market -> MarketPricesScreen(
                            language = language,
                            prices = marketPrices,
                            onBack = { subRoute = null }
                        )
                        SubRoute.Alerts -> DiseaseAlertsScreen(
                            language = language,
                            alerts = alerts,
                            onBack = { subRoute = null }
                        )
                        SubRoute.Admin -> AdminConsoleScreen(
                            isAdmin = isAdmin,
                            appSettings = appSettings,
                            datasets = datasets,
                            trainingJobs = trainingJobs,
                            selectedJobLogs = selectedJobLogs,
                            models = models,
                            cropCatalog = cropCatalog,
                            farmers = allFarmers,
                            activityLogs = adminActivityLogs,
                            alerts = alerts,
                            marketPrices = marketPrices,
                            backendStatus = backendStatus,
                            isBackendConfigured = vm.isBackendConfigured,
                            onStartAdminStreams = vm::ensureAdminStreamsStarted,
                            onRefreshBackendStatus = vm::refreshBackendStatus,
                            onRegisterDataset = { rec, uri -> vm.registerDataset(context, rec, uri) },
                            onUpdateDatasetVersion = vm::updateDatasetVersion,
                            onDeleteDataset = vm::deleteDataset,
                            onObserveJobLogs = vm::observeJobLogs,
                            onQueueTrainingJob = vm::submitTrainingJob,
                            onCancelJob = { id -> vm.updateTrainingJobStatus(id, "CANCELLED", "Cancelled by admin") },
                            onRegisterModel = vm::registerModelVersion,
                            onUpdateModelStatus = vm::updateModelStatus,
                            onPublishModel = vm::publishModelVersion,
                            onSaveCatalogEntry = vm::saveCropCatalogEntry,
                            onToggleCatalogEnabled = vm::toggleCropCatalogEnabled,
                            onDeleteCatalogEntry = vm::deleteCropCatalogEntry,
                            onUpdateFarmerStatus = vm::updateFarmerAccountStatus,
                            onSaveExtendedSettings = vm::saveExtendedSettings,
                            onPublishAlert = vm::publishDiseaseAlert,
                            onDeleteAlert = vm::deleteDiseaseAlert,
                            onPublishMarketPrice = vm::publishMarketPrice,
                            onDeleteMarketPrice = vm::deleteMarketPrice,
                            onBack = { subRoute = null }
                        )
                        null -> when (activeTab) {
                            MainTab.HOME -> DashboardScreen(
                                farmerProfile = farmerProfile,
                                profile = profile,
                                language = language,
                                weatherState = weatherState,
                                recentScans = recentScans,
                                alerts = alerts,
                                reminders = reminders,
                                onOpenLeafScan = { subRoute = SubRoute.LeafScan },
                                onOpenWeather = { subRoute = SubRoute.Weather },
                                onOpenIrrigation = { subRoute = SubRoute.Irrigation },
                                onOpenFertilizer = { subRoute = SubRoute.Fertilizer },
                                onOpenCalendar = { subRoute = SubRoute.Calendar },
                                onOpenProfit = { subRoute = SubRoute.Profit },
                                onOpenShops = { subRoute = SubRoute.Shops },
                                onOpenMarket = { subRoute = SubRoute.Market },
                                onOpenAlerts = { subRoute = SubRoute.Alerts },
                                onOpenAssistant = { activeTab = MainTab.ASSISTANT },
                                onRefreshWeather = { vm.refreshWeather() }
                            )
                            MainTab.EXPLORE -> ExploreScreen(
                                language = language,
                                isAdmin = isAdmin,
                                onOpenLeafScan = { subRoute = SubRoute.LeafScan },
                                onOpenWeather = { subRoute = SubRoute.Weather },
                                onOpenIrrigation = { subRoute = SubRoute.Irrigation },
                                onOpenFertilizer = { subRoute = SubRoute.Fertilizer },
                                onOpenCalendar = { subRoute = SubRoute.Calendar },
                                onOpenProfit = { subRoute = SubRoute.Profit },
                                onOpenShops = { subRoute = SubRoute.Shops },
                                onOpenMarket = { subRoute = SubRoute.Market },
                                onOpenAlerts = { subRoute = SubRoute.Alerts },
                                onOpenAdmin = { subRoute = SubRoute.Admin }
                            )
                            MainTab.ASSISTANT -> AssistantScreen(
                                language = language,
                                messages = chatMessages,
                                streamingReply = streamingReply,
                                isTyping = isTyping,
                                errorMessage = assistantError,
                                onLanguageChange = vm::setLanguage,
                                onSendMessage = vm::sendChatMessage,
                                onClearChat = vm::clearChat
                            )
                            MainTab.ACTIVITIES -> ActivitiesScreen(
                                language = language,
                                scansState = scansState,
                                reminders = reminders,
                                profitRecords = profitRecords,
                                onDeleteScan = vm::deleteScan,
                                onToggleReminder = vm::toggleReminder,
                                onDeleteReminder = vm::deleteReminder,
                                onDeleteProfitRecord = vm::deleteProfitRecord,
                                onOpenLeafScan = { subRoute = SubRoute.LeafScan }
                            )
                            MainTab.PROFILE -> ProfileScreen(
                                farmerProfile = farmerProfile,
                                profile = profile,
                                notificationPrefs = notificationPrefs,
                                language = language,
                                isAdmin = isAdmin,
                                isAuthenticated = isAuthenticated,
                                onLanguageChange = vm::setLanguage,
                                onSaveProfile = vm::saveProfile,
                                onOpenAdmin = { subRoute = SubRoute.Admin },
                                onAdminAuthenticated = onAdminAuthenticated,
                                onAdminSignInChecking = onAdminSignInChecking,
                                onSignOut = {
                                    signOutUser(credentialManager, scope, onComplete = onSignedOut)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
