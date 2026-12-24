package com.example.viewmodel

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AdminRepository
import com.example.data.AiAssistantRepository
import com.example.data.AppStrings
import com.example.data.BackendCloudStatus
import com.example.data.FarmerProfileStore
import com.example.data.IndiaLocations
import com.example.data.ManaFormRepository
import com.example.data.NotificationPrefs
import com.example.data.WeatherService
import com.example.data.friendlyFirestoreMessage
import com.example.model.AdminActivityLog
import com.example.model.AppLanguage
import com.example.model.AppSettings
import com.example.model.ChatMessage
import com.example.model.CropCatalogEntry
import com.example.model.CropReminder
import com.example.model.DataUiState
import com.example.model.DatasetRecord
import com.example.model.DiseaseAlert
import com.example.model.DiseaseScan
import com.example.model.FarmerProfile
import com.example.model.MarketPrice
import com.example.model.ModelVersion
import com.example.model.ProfitRecord
import com.example.model.TrainingJob
import com.example.model.TrainingLogEntry
import com.example.model.UserProfile
import com.example.model.WeatherLocation
import com.example.model.WeatherReport
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "ManaFormVM"
private const val STOP_TIMEOUT_MS = 5000L

sealed interface ScanUiState {
    data object Idle : ScanUiState
    data object Analyzing : ScanUiState
    data class Success(val result: DiseaseScan, val saved: Boolean = false) : ScanUiState
    data class Error(val message: String) : ScanUiState
}

sealed interface WeatherUiState {
    data object Loading : WeatherUiState
    data class Success(val report: WeatherReport) : WeatherUiState
    data class Error(val message: String) : WeatherUiState
}

class ManaFormViewModel(
    private val repository: ManaFormRepository,
    private val adminRepository: AdminRepository,
    private val farmerStore: FarmerProfileStore,
    private val aiRepository: AiAssistantRepository,
    private val weatherService: WeatherService,
    private val currentUserId: String,
    initialDisplayName: String = "",
    initialEmail: String = "",
    initialPhotoUrl: String? = null,
    initialPhoneNumber: String = "",
) : ViewModel() {

    private val isCloudAuthenticated: Boolean get() = currentUserId.isNotBlank()

    private fun <T> Flow<T>.toSafeStateFlow(initial: T, label: String): StateFlow<T> =
        this.catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            Log.w(TAG, "Error observing $label", fsError ?: error)
            emit(initial)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), initial)

    val farmerProfile: StateFlow<FarmerProfile?> =
        farmerStore.farmerProfileFlow.toSafeStateFlow(null, "farmerProfile")

    val notificationPrefs: StateFlow<NotificationPrefs> =
        farmerStore.notificationPrefsFlow.toSafeStateFlow(NotificationPrefs(), "notificationPrefs")

    val userProfile: StateFlow<UserProfile?> =
        if (isCloudAuthenticated) repository.observeUserProfile(currentUserId).toSafeStateFlow(null, "profile")
        else flowOf(null).stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    private val _localLanguage = MutableStateFlow(AppLanguage.EN)
    val language: StateFlow<AppLanguage> = _localLanguage.asStateFlow()

    private val _isAdmin = MutableStateFlow(false)
    val isAdmin: StateFlow<Boolean> = _isAdmin.asStateFlow()

    val appSettings: StateFlow<AppSettings?> =
        if (isCloudAuthenticated) repository.observeAppSettings(currentUserId).toSafeStateFlow(null, "settings")
        else flowOf(null).stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    val diseaseScans: StateFlow<DataUiState<List<DiseaseScan>>> =
        (if (isCloudAuthenticated) repository.observeDiseaseScans(currentUserId) else farmerStore.scansFlow)
            .map<List<DiseaseScan>, DataUiState<List<DiseaseScan>>> { DataUiState.Success(it) }
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                emit(DataUiState.Error(friendlyFirestoreMessage(fsErr ?: error, _localLanguage.value == AppLanguage.TE)))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), DataUiState.Loading)

    val profitRecords: StateFlow<List<ProfitRecord>> =
        (if (isCloudAuthenticated) repository.observeProfitRecords(currentUserId) else farmerStore.profitsFlow)
            .toSafeStateFlow(emptyList(), "profitRecords")

    val reminders: StateFlow<List<CropReminder>> =
        (if (isCloudAuthenticated) repository.observeReminders(currentUserId) else farmerStore.remindersFlow)
            .toSafeStateFlow(emptyList(), "reminders")

    val chatMessages: StateFlow<List<ChatMessage>> =
        (if (isCloudAuthenticated) repository.observeChatMessages(currentUserId) else farmerStore.chatsFlow)
            .toSafeStateFlow(emptyList(), "chatMessages")

    val diseaseAlerts: StateFlow<List<DiseaseAlert>> =
        if (isCloudAuthenticated) repository.observeVerifiedAlerts(currentUserId).toSafeStateFlow(emptyList(), "alerts")
        else flowOf(emptyList<DiseaseAlert>()).stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val marketPrices: StateFlow<List<MarketPrice>> =
        if (isCloudAuthenticated) repository.observeMarketPrices(currentUserId).toSafeStateFlow(emptyList(), "marketPrices")
        else flowOf(emptyList<MarketPrice>()).stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    // Admin-only flows
    private val _trainingJobs = MutableStateFlow<List<TrainingJob>>(emptyList())
    val trainingJobs: StateFlow<List<TrainingJob>> = _trainingJobs.asStateFlow()

    private val _modelVersions = MutableStateFlow<List<ModelVersion>>(emptyList())
    val modelVersions: StateFlow<List<ModelVersion>> = _modelVersions.asStateFlow()

    private val _datasets = MutableStateFlow<List<DatasetRecord>>(emptyList())
    val datasets: StateFlow<List<DatasetRecord>> = _datasets.asStateFlow()

    private val _cropCatalog = MutableStateFlow<List<CropCatalogEntry>>(emptyList())
    val cropCatalog: StateFlow<List<CropCatalogEntry>> = _cropCatalog.asStateFlow()

    private val _allFarmers = MutableStateFlow<List<FarmerProfile>>(emptyList())
    val allFarmers: StateFlow<List<FarmerProfile>> = _allFarmers.asStateFlow()

    private val _adminActivityLogs = MutableStateFlow<List<AdminActivityLog>>(emptyList())
    val adminActivityLogs: StateFlow<List<AdminActivityLog>> = _adminActivityLogs.asStateFlow()

    private val _selectedJobLogs = MutableStateFlow<List<TrainingLogEntry>>(emptyList())
    val selectedJobLogs: StateFlow<List<TrainingLogEntry>> = _selectedJobLogs.asStateFlow()

    private val _backendStatus = MutableStateFlow<BackendCloudStatus?>(null)
    val backendStatus: StateFlow<BackendCloudStatus?> = _backendStatus.asStateFlow()

    val isBackendConfigured: Boolean get() = adminRepository.isBackendConfigured

    private var jobLogsObserver: Job? = null

    // Weather state
    private val _weatherState = MutableStateFlow<WeatherUiState>(WeatherUiState.Loading)
    val weatherState: StateFlow<WeatherUiState> = _weatherState.asStateFlow()

    private val _selectedLocation = MutableStateFlow(
        WeatherLocation("Hyderabad", "Telangana, India", 17.3850, 78.4867)
    )
    val selectedLocation: StateFlow<WeatherLocation> = _selectedLocation.asStateFlow()

    private val _locationResults = MutableStateFlow<List<WeatherLocation>>(emptyList())
    val locationResults: StateFlow<List<WeatherLocation>> = _locationResults.asStateFlow()

    // Leaf Disease Scanner state
    private val _scanState = MutableStateFlow<ScanUiState>(ScanUiState.Idle)
    val scanState: StateFlow<ScanUiState> = _scanState.asStateFlow()

    // AI Assistant streaming state
    private val _isAssistantTyping = MutableStateFlow(false)
    val isAssistantTyping: StateFlow<Boolean> = _isAssistantTyping.asStateFlow()

    private val _streamingReply = MutableStateFlow("")
    val streamingReply: StateFlow<String> = _streamingReply.asStateFlow()

    private val _assistantError = MutableStateFlow<String?>(null)
    val assistantError: StateFlow<String?> = _assistantError.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private var adminListenersStarted = false

    init {
        viewModelScope.launch {
            if (isCloudAuthenticated) {
                repository.ensureUserProfileExists(
                    userId = currentUserId,
                    displayName = initialDisplayName,
                    email = initialEmail,
                    photoUrl = initialPhotoUrl,
                    phoneNumber = initialPhoneNumber,
                )
                _isAdmin.value = repository.checkIsAdmin(currentUserId)
            }
            refreshWeather()
        }
        viewModelScope.launch {
            farmerProfile.collect { fp ->
                if (fp != null) {
                    _localLanguage.value = AppLanguage.fromCode(fp.preferredLanguage)
                }
            }
        }
        if (isCloudAuthenticated) {
            viewModelScope.launch {
                userProfile.collect { profile ->
                    if (profile != null) {
                        _localLanguage.value = AppLanguage.fromCode(profile.preferredLanguage)
                    }
                }
            }
        }
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    fun showMessage(msg: String) {
        _snackbarMessage.value = msg
    }

    fun setLanguage(newLang: AppLanguage) {
        _localLanguage.value = newLang
        viewModelScope.launch {
            farmerStore.updateLanguage(newLang.code)
            if (isCloudAuthenticated) {
                val p = userProfile.value
                if (p != null) {
                    repository.updateUserProfile(
                        fullName = p.fullName,
                        mobile = p.mobile,
                        village = p.village,
                        preferredLanguage = newLang.code,
                        notifyIrrigation = p.notifyIrrigation,
                        notifyFertilizer = p.notifyFertilizer,
                        notifyDiseaseAlerts = p.notifyDiseaseAlerts,
                        notifyWeather = p.notifyWeather,
                        notifyMarket = p.notifyMarket,
                        state = p.state,
                        district = p.district,
                    )
                }
                val fp = farmerProfile.value
                if (fp != null) {
                    repository.saveFarmerProfile(fp.copy(preferredLanguage = newLang.code))
                }
            }
        }
    }

    // --- Farmer Registration & Editing (No OTP, No Google Sign-In required) ---
    suspend fun registerOrUpdateFarmer(
        name: String,
        countryCode: String,
        phone: String,
        state: String,
        district: String,
        language: AppLanguage,
    ): Result<String> {
        val strings = AppStrings.forLanguage(language)
        val cleanName = name.trim()
        val cleanPhone = phone.filter { it.isDigit() }
        if (cleanName.length < 2) return Result.failure(IllegalArgumentException(strings.errNameRequired))
        if (!IndiaLocations.validatePhoneNumber(countryCode, cleanPhone)) {
            return Result.failure(IllegalArgumentException(strings.errPhoneInvalid))
        }
        if (state.isBlank()) return Result.failure(IllegalArgumentException(strings.errStateRequired))
        if (district.isBlank()) return Result.failure(IllegalArgumentException(strings.errDistrictRequired))
        if (!IndiaLocations.isDistrictValidForState(state, district)) {
            return Result.failure(IllegalArgumentException(strings.errDistrictMismatch))
        }

        _localLanguage.value = language
        val localSaved = farmerStore.saveProfile(
            farmerName = cleanName,
            countryCode = countryCode,
            phoneNumber = cleanPhone,
            state = state,
            district = district,
            preferredLanguage = language.code,
            syncedToCloud = false,
        )

        var cloudSynced = false
        if (isCloudAuthenticated) {
            val cloudRes = repository.saveFarmerProfile(localSaved)
            if (cloudRes.isSuccess) {
                cloudSynced = true
                farmerStore.saveProfile(
                    farmerName = cleanName,
                    countryCode = countryCode,
                    phoneNumber = cleanPhone,
                    state = state,
                    district = district,
                    preferredLanguage = language.code,
                    syncedToCloud = true,
                )
            }
        }

        val message = if (cloudSynced) strings.msgProfileSavedCloud else strings.msgProfileSavedDevice
        _snackbarMessage.value = message
        return Result.success(message)
    }

    // --- Weather ---
    fun refreshWeather(location: WeatherLocation = _selectedLocation.value) {
        _selectedLocation.value = location
        _weatherState.value = WeatherUiState.Loading
        viewModelScope.launch {
            val label = listOf(location.name, location.region.substringBefore(","))
                .filter { it.isNotBlank() }
                .joinToString(", ")
            weatherService.fetchWeather(location.latitude, location.longitude, label)
                .onSuccess { _weatherState.value = WeatherUiState.Success(it) }
                .onFailure {
                    _weatherState.value = WeatherUiState.Error(
                        if (_localLanguage.value == AppLanguage.TE)
                            "వాతావరణ సమాచారం ప్రస్తుతం అందుబాటులో లేదు. దయచేసి మళ్లీ ప్రయత్నించండి."
                        else
                            "Live weather is currently unavailable. Please check your connection and retry."
                    )
                }
        }
    }

    fun searchWeatherLocations(query: String) {
        if (query.trim().length < 2) {
            _locationResults.value = emptyList()
            return
        }
        viewModelScope.launch {
            weatherService.searchLocation(query)
                .onSuccess { _locationResults.value = it }
                .onFailure { _locationResults.value = emptyList() }
        }
    }

    fun clearLocationResults() {
        _locationResults.value = emptyList()
    }

    // --- AI Leaf Disease Detection (Works live via App Check without login) ---
    fun analyzeLeaf(bitmap: Bitmap) {
        _scanState.value = ScanUiState.Analyzing
        val thresholdPct = ((appSettings.value?.confidenceThreshold ?: 0.70) * 100.0).coerceIn(10.0, 99.0)
        viewModelScope.launch {
            aiRepository.analyzeLeafImage(bitmap, _localLanguage.value, thresholdPct)
                .onSuccess { rawResult ->
                    val customFallback = appSettings.value?.uncertainFallbackMessage?.trim().orEmpty()
                    val result = if (rawResult.uncertain && customFallback.isNotBlank()) {
                        rawResult.copy(explanation = customFallback)
                    } else rawResult
                    val savedId = if (isCloudAuthenticated) {
                        val savedRes = repository.saveDiseaseScan(result)
                        savedRes.getOrNull().orEmpty().ifBlank { farmerStore.addScan(result) }
                    } else {
                        farmerStore.addScan(result)
                    }
                    _scanState.value = ScanUiState.Success(
                        result = result.copy(id = savedId),
                        saved = true,
                    )
                    _snackbarMessage.value = if (_localLanguage.value == AppLanguage.TE)
                        "ఫలితం చరిత్రలో సేవ్ చేయబడింది" else "Analysis saved to your history"
                }
                .onFailure { err ->
                    _scanState.value = ScanUiState.Error(
                        err.message ?: AppStrings.forLanguage(_localLanguage.value).genericError
                    )
                }
        }
    }

    fun resetScan() {
        _scanState.value = ScanUiState.Idle
    }

    fun deleteScan(scanId: String) {
        if (scanId.isBlank()) return
        viewModelScope.launch {
            if (isCloudAuthenticated) {
                repository.deleteDiseaseScan(scanId)
                    .onSuccess { _snackbarMessage.value = if (_localLanguage.value == AppLanguage.TE) "రికార్డు తొలగించబడింది" else "Scan deleted" }
                    .onFailure { e -> _snackbarMessage.value = friendlyFirestoreMessage(e, _localLanguage.value == AppLanguage.TE) }
            } else {
                farmerStore.deleteScan(scanId)
                _snackbarMessage.value = if (_localLanguage.value == AppLanguage.TE) "రికార్డు తొలగించబడింది" else "Scan deleted"
            }
        }
    }

    // --- AI Farming Assistant (Works live via App Check without login) ---
    fun sendChatMessage(text: String) {
        val clean = text.trim()
        if (clean.isBlank() || _isAssistantTyping.value) return
        _assistantError.value = null
        _isAssistantTyping.value = true
        _streamingReply.value = ""

        val currentLang = _localLanguage.value
        val history = chatMessages.value.map { it.sender to it.content }

        viewModelScope.launch {
            if (isCloudAuthenticated) repository.addChatMessage("user", clean, currentLang.code)
            else farmerStore.addChatMessage("user", clean, currentLang.code)

            val result = aiRepository.streamFarmingChat(
                history = history,
                userMessage = clean,
                language = currentLang,
                onChunk = { accumulated -> _streamingReply.value = accumulated }
            )
            result
                .onSuccess { reply ->
                    if (isCloudAuthenticated) repository.addChatMessage("model", reply, currentLang.code)
                    else farmerStore.addChatMessage("model", reply, currentLang.code)
                    _streamingReply.value = ""
                }
                .onFailure { err ->
                    _streamingReply.value = ""
                    _assistantError.value = err.message ?: AppStrings.forLanguage(currentLang).genericError
                }
            _isAssistantTyping.value = false
        }
    }

    fun clearChat() {
        viewModelScope.launch {
            if (isCloudAuthenticated) {
                repository.clearChatHistory()
                    .onSuccess { _snackbarMessage.value = if (_localLanguage.value == AppLanguage.TE) "సంభాషణ క్లియర్ చేయబడింది" else "Conversation cleared" }
                    .onFailure { e -> _snackbarMessage.value = friendlyFirestoreMessage(e, _localLanguage.value == AppLanguage.TE) }
            } else {
                farmerStore.clearChats()
                _snackbarMessage.value = if (_localLanguage.value == AppLanguage.TE) "సంభాషణ క్లియర్ చేయబడింది" else "Conversation cleared"
            }
        }
    }

    // --- Profit Calculator ---
    fun saveProfitRecord(record: ProfitRecord) {
        viewModelScope.launch {
            if (isCloudAuthenticated) {
                repository.saveProfitRecord(record)
                    .onSuccess { _snackbarMessage.value = if (_localLanguage.value == AppLanguage.TE) "లాభం లెక్కింపు సేవ్ చేయబడింది" else "Profit calculation saved" }
                    .onFailure { e -> _snackbarMessage.value = friendlyFirestoreMessage(e, _localLanguage.value == AppLanguage.TE) }
            } else {
                farmerStore.addProfitRecord(record)
                _snackbarMessage.value = if (_localLanguage.value == AppLanguage.TE) "లాభం లెక్కింపు సేవ్ చేయబడింది" else "Profit calculation saved"
            }
        }
    }

    fun deleteProfitRecord(recordId: String) {
        viewModelScope.launch {
            if (isCloudAuthenticated) repository.deleteProfitRecord(recordId)
            else farmerStore.deleteProfitRecord(recordId)
        }
    }

    // --- Crop Reminders ---
    fun addReminder(reminder: CropReminder) {
        viewModelScope.launch {
            if (isCloudAuthenticated) {
                repository.addReminder(reminder)
                    .onSuccess { _snackbarMessage.value = if (_localLanguage.value == AppLanguage.TE) "రిమైండర్ జోడించబడింది" else "Reminder added" }
                    .onFailure { e -> _snackbarMessage.value = friendlyFirestoreMessage(e, _localLanguage.value == AppLanguage.TE) }
            } else {
                farmerStore.addReminder(reminder)
                _snackbarMessage.value = if (_localLanguage.value == AppLanguage.TE) "రిమైండర్ జోడించబడింది" else "Reminder added"
            }
        }
    }

    fun toggleReminder(reminder: CropReminder) {
        viewModelScope.launch {
            if (isCloudAuthenticated) repository.toggleReminderCompleted(reminder.id, !reminder.completed)
            else farmerStore.toggleReminder(reminder.id, !reminder.completed)
        }
    }

    fun deleteReminder(reminderId: String) {
        viewModelScope.launch {
            if (isCloudAuthenticated) repository.deleteReminder(reminderId)
            else farmerStore.deleteReminder(reminderId)
        }
    }

    // --- Full Profile Save (Local DataStore + Cloud sync when authenticated) ---
    fun saveProfile(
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
    ) {
        viewModelScope.launch {
            farmerStore.saveNotificationPrefs(
                NotificationPrefs(
                    notifyIrrigation = notifyIrrigation,
                    notifyFertilizer = notifyFertilizer,
                    notifyDiseaseAlerts = notifyDiseaseAlerts,
                    notifyWeather = notifyWeather,
                    notifyMarket = notifyMarket,
                )
            )
            registerOrUpdateFarmer(
                name = fullName,
                countryCode = countryCode,
                phone = phoneDigits,
                state = state,
                district = district,
                language = language,
            ).onFailure { err ->
                _snackbarMessage.value = err.message ?: AppStrings.forLanguage(language).genericError
            }
            if (isCloudAuthenticated) {
                repository.updateUserProfile(
                    fullName = fullName,
                    mobile = "$countryCode${phoneDigits.filter { it.isDigit() }}",
                    village = "$district, $state",
                    preferredLanguage = language.code,
                    notifyIrrigation = notifyIrrigation,
                    notifyFertilizer = notifyFertilizer,
                    notifyDiseaseAlerts = notifyDiseaseAlerts,
                    notifyWeather = notifyWeather,
                    notifyMarket = notifyMarket,
                    state = state,
                    district = district,
                )
            }
        }
    }

    // --- Admin Actions (Strictly gated by Firestore rules & verified admin state) ---
    fun ensureAdminStreamsStarted() {
        if (!_isAdmin.value || adminListenersStarted || !isCloudAuthenticated) return
        adminListenersStarted = true
        viewModelScope.launch {
            repository.observeTrainingJobs(currentUserId)
                .catch { e -> Log.w(TAG, "Admin jobs listener failed", e) }
                .collect { _trainingJobs.value = it }
        }
        viewModelScope.launch {
            repository.observeAllModels(currentUserId)
                .catch { e -> Log.w(TAG, "Admin models listener failed", e) }
                .collect { _modelVersions.value = it }
        }
        viewModelScope.launch {
            adminRepository.observeDatasets().collect { _datasets.value = it }
        }
        viewModelScope.launch {
            adminRepository.observeCropCatalog().collect { _cropCatalog.value = it }
        }
        viewModelScope.launch {
            adminRepository.observeAllFarmers().collect { _allFarmers.value = it }
        }
        viewModelScope.launch {
            adminRepository.observeActivityLogs().collect { _adminActivityLogs.value = it }
        }
        refreshBackendStatus()
    }

    fun refreshBackendStatus() {
        if (!_isAdmin.value) return
        viewModelScope.launch {
            _backendStatus.value = adminRepository.checkBackendStatus()
        }
    }

    fun observeJobLogs(jobId: String) {
        if (!_isAdmin.value) return
        jobLogsObserver?.cancel()
        if (jobId.isBlank()) {
            _selectedJobLogs.value = emptyList()
            return
        }
        jobLogsObserver = viewModelScope.launch {
            adminRepository.observeJobLogs(jobId).collect { _selectedJobLogs.value = it }
        }
    }

    fun registerDataset(context: Context, record: DatasetRecord, uri: Uri?) {
        if (!_isAdmin.value) return
        viewModelScope.launch {
            if (adminRepository.isBackendConfigured && uri != null) {
                adminRepository.uploadDatasetToBackend(
                    context = context,
                    uri = uri,
                    filename = record.filename,
                    versionTag = record.versionTag,
                    notes = record.notes,
                ).onSuccess {
                    _snackbarMessage.value = "Dataset validated and uploaded to Cloud Storage"
                }.onFailure { err ->
                    _snackbarMessage.value = err.message ?: "Backend upload failed"
                }
            } else {
                adminRepository.saveDatasetRecord(record.copy(status = "VALIDATED_LOCAL"))
                    .onSuccess { _snackbarMessage.value = "Dataset validated on-device and saved to Firestore" }
                    .onFailure { e -> _snackbarMessage.value = friendlyFirestoreMessage(e, false) }
            }
        }
    }

    fun updateDatasetVersion(datasetId: String, versionTag: String, notes: String) {
        if (!_isAdmin.value) return
        viewModelScope.launch {
            adminRepository.updateDatasetVersion(datasetId, versionTag, notes)
                .onSuccess { _snackbarMessage.value = "Dataset version updated to $versionTag" }
                .onFailure { e -> _snackbarMessage.value = friendlyFirestoreMessage(e, false) }
        }
    }

    fun deleteDataset(datasetId: String, filename: String) {
        if (!_isAdmin.value) return
        viewModelScope.launch {
            adminRepository.deleteDataset(datasetId, filename)
                .onSuccess { _snackbarMessage.value = "Dataset record deleted" }
                .onFailure { e -> _snackbarMessage.value = friendlyFirestoreMessage(e, false) }
        }
    }

    fun submitTrainingJob(job: TrainingJob) {
        if (!_isAdmin.value) return
        viewModelScope.launch {
            adminRepository.queueTrainingJobExtended(job)
                .onSuccess { _snackbarMessage.value = "Training job queued for Cloud Run worker" }
                .onFailure { e -> _snackbarMessage.value = friendlyFirestoreMessage(e, false) }
        }
    }

    fun updateTrainingJobStatus(jobId: String, status: String, notes: String) {
        if (!_isAdmin.value) return
        viewModelScope.launch {
            repository.updateTrainingJobStatus(jobId, status, notes)
                .onSuccess {
                    adminRepository.logActivity("TRAINING_$status", "training_job", jobId, "Job status set to $status.")
                }
                .onFailure { e -> _snackbarMessage.value = friendlyFirestoreMessage(e, false) }
        }
    }

    fun registerModelVersion(model: ModelVersion) {
        if (!_isAdmin.value) return
        viewModelScope.launch {
            adminRepository.registerModelVersion(model)
                .onSuccess { _snackbarMessage.value = "Model ${model.versionTag} registered for review" }
                .onFailure { e -> _snackbarMessage.value = friendlyFirestoreMessage(e, false) }
        }
    }

    fun updateModelStatus(modelId: String, status: String, notes: String) {
        if (!_isAdmin.value) return
        viewModelScope.launch {
            repository.updateModelStatus(modelId, status, notes)
                .onSuccess {
                    adminRepository.logActivity("MODEL_$status", "model", modelId, notes.ifBlank { "Status set to $status." })
                    _snackbarMessage.value = "Model status updated to $status"
                }
                .onFailure { e -> _snackbarMessage.value = friendlyFirestoreMessage(e, false) }
        }
    }

    fun publishModelVersion(modelId: String, versionTag: String, isRollback: Boolean) {
        if (!_isAdmin.value) return
        val currentActiveId = appSettings.value?.activeModelId.orEmpty()
            .ifBlank { _modelVersions.value.firstOrNull { it.status == "PUBLISHED" }?.id.orEmpty() }
        val currentThreshold = appSettings.value?.confidenceThreshold ?: 0.70
        viewModelScope.launch {
            adminRepository.publishModel(modelId, versionTag, currentActiveId, currentThreshold, isRollback)
                .onSuccess {
                    _snackbarMessage.value = if (isRollback) "Rolled back to $versionTag" else "Published $versionTag as active model"
                }
                .onFailure { e -> _snackbarMessage.value = friendlyFirestoreMessage(e, false) }
        }
    }

    fun saveCropCatalogEntry(entry: CropCatalogEntry) {
        if (!_isAdmin.value) return
        viewModelScope.launch {
            adminRepository.saveCropCatalogEntry(entry)
                .onSuccess { _snackbarMessage.value = "Catalog entry saved" }
                .onFailure { e -> _snackbarMessage.value = friendlyFirestoreMessage(e, false) }
        }
    }

    fun toggleCropCatalogEnabled(entryId: String, label: String, enabled: Boolean) {
        if (!_isAdmin.value) return
        viewModelScope.launch {
            adminRepository.toggleCropCatalogEnabled(entryId, label, enabled)
                .onFailure { e -> _snackbarMessage.value = friendlyFirestoreMessage(e, false) }
        }
    }

    fun deleteCropCatalogEntry(entryId: String, label: String) {
        if (!_isAdmin.value) return
        viewModelScope.launch {
            adminRepository.deleteCropCatalogEntry(entryId, label)
                .onSuccess { _snackbarMessage.value = "Catalog entry deleted" }
                .onFailure { e -> _snackbarMessage.value = friendlyFirestoreMessage(e, false) }
        }
    }

    fun updateFarmerAccountStatus(farmerId: String, farmerName: String, newStatus: String) {
        if (!_isAdmin.value) return
        viewModelScope.launch {
            adminRepository.updateFarmerAccountStatus(farmerId, farmerName, newStatus)
                .onSuccess { _snackbarMessage.value = "Farmer status updated to $newStatus" }
                .onFailure { e -> _snackbarMessage.value = friendlyFirestoreMessage(e, false) }
        }
    }

    fun saveExtendedSettings(settings: AppSettings) {
        if (!_isAdmin.value) return
        viewModelScope.launch {
            adminRepository.saveExtendedAppSettings(settings)
                .onSuccess { _snackbarMessage.value = "Application settings saved" }
                .onFailure { e -> _snackbarMessage.value = friendlyFirestoreMessage(e, false) }
        }
    }

    fun publishDiseaseAlert(alert: DiseaseAlert) {
        if (!_isAdmin.value) return
        viewModelScope.launch {
            repository.createDiseaseAlert(alert)
                .onSuccess {
                    adminRepository.logActivity("ALERT_PUBLISHED", "settings", "disease_alerts", "Published alert: ${alert.cropName} — ${alert.diseaseName}")
                    _snackbarMessage.value = "Regional disease alert published"
                }
                .onFailure { e -> _snackbarMessage.value = friendlyFirestoreMessage(e, false) }
        }
    }

    fun deleteDiseaseAlert(alertId: String) {
        if (!_isAdmin.value) return
        viewModelScope.launch {
            repository.deleteDiseaseAlert(alertId)
                .onSuccess { adminRepository.logActivity("ALERT_DELETED", "settings", alertId, "Deleted regional alert.") }
        }
    }

    fun publishMarketPrice(price: MarketPrice) {
        if (!_isAdmin.value) return
        viewModelScope.launch {
            repository.createMarketPrice(price)
                .onSuccess {
                    adminRepository.logActivity("MARKET_SAVED", "settings", "market_prices", "Saved market price: ${price.cropName} @ ${price.marketName}")
                    _snackbarMessage.value = "Verified market price saved"
                }
                .onFailure { e -> _snackbarMessage.value = friendlyFirestoreMessage(e, false) }
        }
    }

    fun deleteMarketPrice(priceId: String) {
        if (!_isAdmin.value) return
        viewModelScope.launch {
            repository.deleteMarketPrice(priceId)
                .onSuccess { adminRepository.logActivity("MARKET_DELETED", "settings", priceId, "Deleted market price entry.") }
        }
    }
}
