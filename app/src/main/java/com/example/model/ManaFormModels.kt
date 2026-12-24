package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class AppLanguage(
    val code: String,
    val label: String,
    val nativeLabel: String,
    val localeTag: String,
) {
    EN("en", "English", "English", "en-IN"),
    TE("te", "Telugu", "తెలుగు", "te-IN"),
    HI("hi", "Hindi", "हिन्दी", "hi-IN"),
    TA("ta", "Tamil", "தமிழ்", "ta-IN"),
    KN("kn", "Kannada", "ಕನ್ನಡ", "kn-IN"),
    ML("ml", "Malayalam", "മലയാളം", "ml-IN"),
    MR("mr", "Marathi", "मराठी", "mr-IN"),
    BN("bn", "Bengali", "বাংলা", "bn-IN"),
    GU("gu", "Gujarati", "ગુજરાતી", "gu-IN"),
    PA("pa", "Punjabi", "ਪੰਜਾਬੀ", "pa-IN"),
    OR("or", "Odia", "ଓଡ଼ିଆ", "or-IN"),
    UR("ur", "Urdu", "اردو", "ur-IN");

    companion object {
        fun fromCode(raw: String?): AppLanguage =
            entries.firstOrNull { it.code.equals(raw, ignoreCase = true) } ?: EN

        val supportedCodes: List<String> get() = entries.map { it.code }
    }
}

enum class AreaUnit(val key: String, val labelEn: String, val labelTe: String, val toAcres: Double) {
    ACRES("acres", "Acres", "ఎకరాలు", 1.0),
    HECTARES("hectares", "Hectares", "హెక్టార్లు", 2.47105),
    CENTS("cents", "Cents", "సెంట్లు", 0.01);

    companion object {
        fun fromKey(raw: String?): AreaUnit =
            entries.firstOrNull { it.key.equals(raw, ignoreCase = true) } ?: ACRES
    }
}

sealed interface DataUiState<out T> {
    data object Loading : DataUiState<Nothing>
    data class Success<T>(val data: T) : DataUiState<T>
    data class Error(val message: String) : DataUiState<Nothing>
}

@Keep
@IgnoreExtraProperties
data class FarmerProfile(
    @DocumentId val id: String = "",
    val farmerId: String = "",
    val farmerName: String = "",
    val phoneNumber: String = "",
    val countryCode: String = "+91",
    val state: String = "",
    val district: String = "",
    val preferredLanguage: String = "en",
    val registrationDateEpochMs: Long = 0L,
    val updatedAtEpochMs: Long = 0L,
    val syncedToCloud: Boolean = false,
    val accountStatus: String = "active",
    @ServerTimestamp val registrationDate: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fullName: String = "",
    val mobile: String = "",
    val email: String = "",
    val village: String = "",
    val state: String = "",
    val district: String = "",
    val preferredLanguage: String = "en",
    val photoUrl: String = "",
    val notifyIrrigation: Boolean = true,
    val notifyFertilizer: Boolean = true,
    val notifyDiseaseAlerts: Boolean = true,
    val notifyWeather: Boolean = true,
    val notifyMarket: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class DiseaseScan(
    @DocumentId val id: String = "",
    val userId: String = "",
    val cropName: String = "",
    val diseaseName: String = "",
    val confidencePercent: Double = 0.0,
    val healthy: Boolean = false,
    val uncertain: Boolean = false,
    val explanation: String = "",
    val symptoms: String = "",
    val causes: String = "",
    val prevention: String = "",
    val organicRemedies: String = "",
    val chemicalGuidance: String = "",
    val recoverySteps: String = "",
    val language: String = "en",
    val modelSource: String = "ManaForm Cloud Vision",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ProfitRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val cropName: String = "",
    val fieldSize: Double = 1.0,
    val areaUnit: String = "acres",
    val seedsCost: Double = 0.0,
    val fertilizerCost: Double = 0.0,
    val pesticideCost: Double = 0.0,
    val labourCost: Double = 0.0,
    val irrigationCost: Double = 0.0,
    val transportationCost: Double = 0.0,
    val otherCost: Double = 0.0,
    val expectedProduction: Double = 0.0,
    val expectedPrice: Double = 0.0,
    val totalExpenses: Double = 0.0,
    val expectedRevenue: Double = 0.0,
    val expectedProfit: Double = 0.0,
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class CropReminder(
    @DocumentId val id: String = "",
    val userId: String = "",
    val cropName: String = "",
    val stageTitle: String = "",
    val activityTitle: String = "",
    val dueDateIso: String = "",
    val category: String = "general",
    val completed: Boolean = false,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val sender: String = "user",
    val content: String = "",
    val language: String = "en",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class DiseaseAlert(
    @DocumentId val id: String = "",
    val cropName: String = "",
    val diseaseName: String = "",
    val locationLabel: String = "",
    val alertDateIso: String = "",
    val guidance: String = "",
    val severity: String = "moderate",
    val verified: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class MarketPrice(
    @DocumentId val id: String = "",
    val cropName: String = "",
    val marketName: String = "",
    val marketLocation: String = "",
    val pricePerUnit: Double = 0.0,
    val unit: String = "Quintal",
    val sourceName: String = "",
    val priceDateIso: String = "",
    val trend: String = "stable",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class TrainingJob(
    @DocumentId val id: String = "",
    val datasetName: String = "",
    val datasetId: String = "",
    val architecture: String = "MobileNetV3Large",
    val epochs: Long = 20L,
    val batchSize: Long = 32L,
    val imageSize: Long = 224L,
    val learningRate: Double = 0.001,
    val validationSplit: Double = 0.2,
    val status: String = "QUEUED",
    val notes: String = "",
    val accuracy: Double? = null,
    val precision: Double? = null,
    val recall: Double? = null,
    val f1Score: Double? = null,
    val trainLoss: Double? = null,
    val valLoss: Double? = null,
    val confusionMatrixJson: String = "",
    val modelVersionTag: String = "",
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class TrainingLogEntry(
    @DocumentId val id: String = "",
    val message: String = "",
    @ServerTimestamp val timestamp: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class DatasetRecord(
    @DocumentId val id: String = "",
    val datasetId: String = "",
    val filename: String = "",
    val versionTag: String = "v1.0",
    val gcsPath: String = "",
    val status: String = "VALIDATED_LOCAL",
    val totalImages: Long = 0L,
    val corruptedCount: Long = 0L,
    val duplicateCount: Long = 0L,
    val unsupportedCount: Long = 0L,
    val classCount: Long = 0L,
    val classCountsJson: String = "{}",
    val fileSizeBytes: Long = 0L,
    val uploadedBy: String = "",
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class CropCatalogEntry(
    @DocumentId val id: String = "",
    val cropName: String = "",
    val diseaseName: String = "",
    val explanationEn: String = "",
    val explanationTe: String = "",
    val organicRemedies: String = "",
    val chemicalGuidance: String = "",
    val recommendations: String = "",
    val enabled: Boolean = true,
    val updatedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class AdminActivityLog(
    @DocumentId val id: String = "",
    val action: String = "",
    val targetType: String = "",
    val targetId: String = "",
    val summary: String = "",
    val actorUid: String = "",
    val actorEmail: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ModelVersion(
    @DocumentId val id: String = "",
    val versionTag: String = "",
    val architecture: String = "MobileNetV3Large",
    val datasetVersion: String = "",
    val status: String = "PENDING_REVIEW",
    val confidenceThreshold: Double = 0.70,
    val gcsPath: String = "",
    val labelsJson: String = "[]",
    val inputShape: String = "224x224x3",
    val outputClasses: Long = 0L,
    val accuracy: Double? = null,
    val precision: Double? = null,
    val recall: Double? = null,
    val f1Score: Double? = null,
    val modelSizeBytes: Long = 0L,
    val previousPublishedId: String = "",
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class AppSettings(
    @DocumentId val id: String = "",
    val confidenceThreshold: Double = 0.70,
    val activeModelVersion: String = "ManaForm Vision AI",
    val activeModelId: String = "",
    val enabledLanguagesJson: String = "",
    val defaultLanguage: String = "en",
    val defaultNotificationsEnabled: Boolean = true,
    val uncertainFallbackMessage: String = "Result confidence is below the approved threshold. Please retake a clear close-up leaf photo in daylight.",
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

// Weather Models (populated live from Open-Meteo API)
data class WeatherLocation(
    val name: String,
    val region: String,
    val latitude: Double,
    val longitude: Double,
)

data class HourlyForecast(
    val timeLabel: String,
    val temperatureC: Double,
    val rainProbability: Int,
    val weatherCode: Int,
)

data class DailyForecast(
    val dayLabel: String,
    val dateIso: String,
    val minTempC: Double,
    val maxTempC: Double,
    val rainProbability: Int,
    val weatherCode: Int,
    val sunrise: String,
    val sunset: String,
)

data class WeatherReport(
    val locationLabel: String,
    val currentTempC: Double,
    val feelsLikeC: Double,
    val humidityPercent: Int,
    val windSpeedKmh: Double,
    val rainProbability: Int,
    val weatherCode: Int,
    val conditionText: String,
    val sunrise: String,
    val sunset: String,
    val updatedAtLabel: String,
    val sourceName: String,
    val hourly: List<HourlyForecast>,
    val daily: List<DailyForecast>,
)
