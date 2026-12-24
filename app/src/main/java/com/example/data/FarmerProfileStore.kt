package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.ChatMessage
import com.example.model.CropReminder
import com.example.model.DiseaseScan
import com.example.model.FarmerProfile
import com.example.model.ProfitRecord
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

private val Context.farmerDataStore by preferencesDataStore(name = "manaform_farmer_store")

data class NotificationPrefs(
    val notifyIrrigation: Boolean = true,
    val notifyFertilizer: Boolean = true,
    val notifyDiseaseAlerts: Boolean = true,
    val notifyWeather: Boolean = true,
    val notifyMarket: Boolean = false,
)

/**
 * Durable device-local storage for the farmer registration profile, language preference,
 * notification preferences, and local farm records using Jetpack DataStore.
 * Never simulates Firebase cloud success; explicitly tracks `syncedToCloud`.
 */
class FarmerProfileStore(private val context: Context) {

    private object Keys {
        val FARMER_ID = stringPreferencesKey("farmer_id")
        val FARMER_NAME = stringPreferencesKey("farmer_name")
        val PHONE_NUMBER = stringPreferencesKey("phone_number")
        val COUNTRY_CODE = stringPreferencesKey("country_code")
        val STATE = stringPreferencesKey("state")
        val DISTRICT = stringPreferencesKey("district")
        val PREFERRED_LANGUAGE = stringPreferencesKey("preferred_language")
        val REG_DATE = longPreferencesKey("registration_date_ms")
        val UPDATED_AT = longPreferencesKey("updated_at_ms")
        val SYNCED_CLOUD = booleanPreferencesKey("synced_to_cloud")

        val NOTIFY_IRRIGATION = booleanPreferencesKey("notify_irrigation")
        val NOTIFY_FERTILIZER = booleanPreferencesKey("notify_fertilizer")
        val NOTIFY_DISEASE = booleanPreferencesKey("notify_disease")
        val NOTIFY_WEATHER = booleanPreferencesKey("notify_weather")
        val NOTIFY_MARKET = booleanPreferencesKey("notify_market")

        val SCANS_JSON = stringPreferencesKey("local_scans_json")
        val REMINDERS_JSON = stringPreferencesKey("local_reminders_json")
        val PROFITS_JSON = stringPreferencesKey("local_profits_json")
        val CHATS_JSON = stringPreferencesKey("local_chats_json")
    }

    val farmerProfileFlow: Flow<FarmerProfile?> = context.farmerDataStore.data.map { prefs ->
        val id = prefs[Keys.FARMER_ID].orEmpty()
        val name = prefs[Keys.FARMER_NAME].orEmpty()
        if (id.isBlank() || name.isBlank()) {
            null
        } else {
            FarmerProfile(
                id = id,
                farmerId = id,
                farmerName = name,
                phoneNumber = prefs[Keys.PHONE_NUMBER].orEmpty(),
                countryCode = prefs[Keys.COUNTRY_CODE] ?: "+91",
                state = prefs[Keys.STATE].orEmpty(),
                district = prefs[Keys.DISTRICT].orEmpty(),
                preferredLanguage = prefs[Keys.PREFERRED_LANGUAGE] ?: "en",
                registrationDateEpochMs = prefs[Keys.REG_DATE] ?: 0L,
                updatedAtEpochMs = prefs[Keys.UPDATED_AT] ?: 0L,
                syncedToCloud = prefs[Keys.SYNCED_CLOUD] ?: false,
            )
        }
    }

    val notificationPrefsFlow: Flow<NotificationPrefs> = context.farmerDataStore.data.map { prefs ->
        NotificationPrefs(
            notifyIrrigation = prefs[Keys.NOTIFY_IRRIGATION] ?: true,
            notifyFertilizer = prefs[Keys.NOTIFY_FERTILIZER] ?: true,
            notifyDiseaseAlerts = prefs[Keys.NOTIFY_DISEASE] ?: true,
            notifyWeather = prefs[Keys.NOTIFY_WEATHER] ?: true,
            notifyMarket = prefs[Keys.NOTIFY_MARKET] ?: false,
        )
    }

    val scansFlow: Flow<List<DiseaseScan>> = context.farmerDataStore.data.map { prefs ->
        decodeScans(prefs[Keys.SCANS_JSON])
    }

    val remindersFlow: Flow<List<CropReminder>> = context.farmerDataStore.data.map { prefs ->
        decodeReminders(prefs[Keys.REMINDERS_JSON])
    }

    val profitsFlow: Flow<List<ProfitRecord>> = context.farmerDataStore.data.map { prefs ->
        decodeProfits(prefs[Keys.PROFITS_JSON])
    }

    val chatsFlow: Flow<List<ChatMessage>> = context.farmerDataStore.data.map { prefs ->
        decodeChats(prefs[Keys.CHATS_JSON])
    }

    suspend fun saveProfile(
        farmerName: String,
        countryCode: String,
        phoneNumber: String,
        state: String,
        district: String,
        preferredLanguage: String,
        syncedToCloud: Boolean = false,
    ): FarmerProfile {
        val now = System.currentTimeMillis()
        var saved = FarmerProfile()
        context.farmerDataStore.edit { prefs ->
            val existingId = prefs[Keys.FARMER_ID]?.takeIf { it.isNotBlank() } ?: UUID.randomUUID().toString()
            val regDate = prefs[Keys.REG_DATE]?.takeIf { it > 0L } ?: now
            val cleanPhone = phoneNumber.filter { it.isDigit() }
            val fullPhone = "$countryCode$cleanPhone"
            prefs[Keys.FARMER_ID] = existingId
            prefs[Keys.FARMER_NAME] = farmerName.trim().take(100)
            prefs[Keys.COUNTRY_CODE] = countryCode
            prefs[Keys.PHONE_NUMBER] = fullPhone
            prefs[Keys.STATE] = state.trim()
            prefs[Keys.DISTRICT] = district.trim()
            prefs[Keys.PREFERRED_LANGUAGE] = preferredLanguage
            prefs[Keys.REG_DATE] = regDate
            prefs[Keys.UPDATED_AT] = now
            prefs[Keys.SYNCED_CLOUD] = syncedToCloud
            saved = FarmerProfile(
                id = existingId,
                farmerId = existingId,
                farmerName = farmerName.trim().take(100),
                phoneNumber = fullPhone,
                countryCode = countryCode,
                state = state.trim(),
                district = district.trim(),
                preferredLanguage = preferredLanguage,
                registrationDateEpochMs = regDate,
                updatedAtEpochMs = now,
                syncedToCloud = syncedToCloud,
            )
        }
        return saved
    }

    suspend fun updateLanguage(languageCode: String) {
        context.farmerDataStore.edit { prefs ->
            prefs[Keys.PREFERRED_LANGUAGE] = languageCode
            prefs[Keys.UPDATED_AT] = System.currentTimeMillis()
        }
    }

    suspend fun saveNotificationPrefs(np: NotificationPrefs) {
        context.farmerDataStore.edit { prefs ->
            prefs[Keys.NOTIFY_IRRIGATION] = np.notifyIrrigation
            prefs[Keys.NOTIFY_FERTILIZER] = np.notifyFertilizer
            prefs[Keys.NOTIFY_DISEASE] = np.notifyDiseaseAlerts
            prefs[Keys.NOTIFY_WEATHER] = np.notifyWeather
            prefs[Keys.NOTIFY_MARKET] = np.notifyMarket
        }
    }

    suspend fun addScan(scan: DiseaseScan): String {
        val id = scan.id.ifBlank { UUID.randomUUID().toString() }
        val entry = scan.copy(id = id)
        context.farmerDataStore.edit { prefs ->
            val current = decodeScans(prefs[Keys.SCANS_JSON]).toMutableList()
            current.add(0, entry)
            prefs[Keys.SCANS_JSON] = encodeScans(current.take(50))
        }
        return id
    }

    suspend fun deleteScan(scanId: String) {
        context.farmerDataStore.edit { prefs ->
            val updated = decodeScans(prefs[Keys.SCANS_JSON]).filterNot { it.id == scanId }
            prefs[Keys.SCANS_JSON] = encodeScans(updated)
        }
    }

    suspend fun addReminder(reminder: CropReminder) {
        val entry = reminder.copy(id = reminder.id.ifBlank { UUID.randomUUID().toString() })
        context.farmerDataStore.edit { prefs ->
            val current = decodeReminders(prefs[Keys.REMINDERS_JSON]).toMutableList()
            current.add(0, entry)
            prefs[Keys.REMINDERS_JSON] = encodeReminders(current.take(100))
        }
    }

    suspend fun toggleReminder(reminderId: String, completed: Boolean) {
        context.farmerDataStore.edit { prefs ->
            val updated = decodeReminders(prefs[Keys.REMINDERS_JSON]).map {
                if (it.id == reminderId) it.copy(completed = completed) else it
            }
            prefs[Keys.REMINDERS_JSON] = encodeReminders(updated)
        }
    }

    suspend fun deleteReminder(reminderId: String) {
        context.farmerDataStore.edit { prefs ->
            val updated = decodeReminders(prefs[Keys.REMINDERS_JSON]).filterNot { it.id == reminderId }
            prefs[Keys.REMINDERS_JSON] = encodeReminders(updated)
        }
    }

    suspend fun addProfitRecord(record: ProfitRecord) {
        val entry = record.copy(id = record.id.ifBlank { UUID.randomUUID().toString() })
        context.farmerDataStore.edit { prefs ->
            val current = decodeProfits(prefs[Keys.PROFITS_JSON]).toMutableList()
            current.add(0, entry)
            prefs[Keys.PROFITS_JSON] = encodeProfits(current.take(100))
        }
    }

    suspend fun deleteProfitRecord(recordId: String) {
        context.farmerDataStore.edit { prefs ->
            val updated = decodeProfits(prefs[Keys.PROFITS_JSON]).filterNot { it.id == recordId }
            prefs[Keys.PROFITS_JSON] = encodeProfits(updated)
        }
    }

    suspend fun addChatMessage(sender: String, content: String, language: String) {
        val msg = ChatMessage(
            id = UUID.randomUUID().toString(),
            sender = if (sender == "model") "model" else "user",
            content = content,
            language = language,
        )
        context.farmerDataStore.edit { prefs ->
            val current = decodeChats(prefs[Keys.CHATS_JSON]).toMutableList()
            current.add(msg)
            prefs[Keys.CHATS_JSON] = encodeChats(current.takeLast(80))
        }
    }

    suspend fun clearChats() {
        context.farmerDataStore.edit { prefs ->
            prefs[Keys.CHATS_JSON] = "[]"
        }
    }

    private fun encodeScans(list: List<DiseaseScan>): String = JSONArray().apply {
        list.forEach { s ->
            put(JSONObject().apply {
                put("id", s.id)
                put("cropName", s.cropName)
                put("diseaseName", s.diseaseName)
                put("confidencePercent", s.confidencePercent)
                put("healthy", s.healthy)
                put("uncertain", s.uncertain)
                put("explanation", s.explanation)
                put("symptoms", s.symptoms)
                put("causes", s.causes)
                put("prevention", s.prevention)
                put("organicRemedies", s.organicRemedies)
                put("chemicalGuidance", s.chemicalGuidance)
                put("recoverySteps", s.recoverySteps)
                put("language", s.language)
                put("modelSource", s.modelSource)
            })
        }
    }.toString()

    private fun decodeScans(raw: String?): List<DiseaseScan> = try {
        val arr = JSONArray(raw.orEmpty().ifBlank { "[]" })
        List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            DiseaseScan(
                id = o.optString("id"),
                cropName = o.optString("cropName"),
                diseaseName = o.optString("diseaseName"),
                confidencePercent = o.optDouble("confidencePercent", 0.0),
                healthy = o.optBoolean("healthy"),
                uncertain = o.optBoolean("uncertain"),
                explanation = o.optString("explanation"),
                symptoms = o.optString("symptoms"),
                causes = o.optString("causes"),
                prevention = o.optString("prevention"),
                organicRemedies = o.optString("organicRemedies"),
                chemicalGuidance = o.optString("chemicalGuidance"),
                recoverySteps = o.optString("recoverySteps"),
                language = o.optString("language", "en"),
                modelSource = o.optString("modelSource", "ManaForm Vision AI"),
            )
        }
    } catch (_: Exception) { emptyList() }

    private fun encodeReminders(list: List<CropReminder>): String = JSONArray().apply {
        list.forEach { r ->
            put(JSONObject().apply {
                put("id", r.id)
                put("cropName", r.cropName)
                put("stageTitle", r.stageTitle)
                put("activityTitle", r.activityTitle)
                put("dueDateIso", r.dueDateIso)
                put("category", r.category)
                put("completed", r.completed)
                put("notes", r.notes)
            })
        }
    }.toString()

    private fun decodeReminders(raw: String?): List<CropReminder> = try {
        val arr = JSONArray(raw.orEmpty().ifBlank { "[]" })
        List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            CropReminder(
                id = o.optString("id"),
                cropName = o.optString("cropName"),
                stageTitle = o.optString("stageTitle"),
                activityTitle = o.optString("activityTitle"),
                dueDateIso = o.optString("dueDateIso"),
                category = o.optString("category", "general"),
                completed = o.optBoolean("completed"),
                notes = o.optString("notes"),
            )
        }
    } catch (_: Exception) { emptyList() }

    private fun encodeProfits(list: List<ProfitRecord>): String = JSONArray().apply {
        list.forEach { p ->
            put(JSONObject().apply {
                put("id", p.id)
                put("cropName", p.cropName)
                put("fieldSize", p.fieldSize)
                put("areaUnit", p.areaUnit)
                put("seedsCost", p.seedsCost)
                put("fertilizerCost", p.fertilizerCost)
                put("pesticideCost", p.pesticideCost)
                put("labourCost", p.labourCost)
                put("irrigationCost", p.irrigationCost)
                put("transportationCost", p.transportationCost)
                put("otherCost", p.otherCost)
                put("expectedProduction", p.expectedProduction)
                put("expectedPrice", p.expectedPrice)
                put("totalExpenses", p.totalExpenses)
                put("expectedRevenue", p.expectedRevenue)
                put("expectedProfit", p.expectedProfit)
            })
        }
    }.toString()

    private fun decodeProfits(raw: String?): List<ProfitRecord> = try {
        val arr = JSONArray(raw.orEmpty().ifBlank { "[]" })
        List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            ProfitRecord(
                id = o.optString("id"),
                cropName = o.optString("cropName"),
                fieldSize = o.optDouble("fieldSize", 1.0),
                areaUnit = o.optString("areaUnit", "acres"),
                seedsCost = o.optDouble("seedsCost"),
                fertilizerCost = o.optDouble("fertilizerCost"),
                pesticideCost = o.optDouble("pesticideCost"),
                labourCost = o.optDouble("labourCost"),
                irrigationCost = o.optDouble("irrigationCost"),
                transportationCost = o.optDouble("transportationCost"),
                otherCost = o.optDouble("otherCost"),
                expectedProduction = o.optDouble("expectedProduction"),
                expectedPrice = o.optDouble("expectedPrice"),
                totalExpenses = o.optDouble("totalExpenses"),
                expectedRevenue = o.optDouble("expectedRevenue"),
                expectedProfit = o.optDouble("expectedProfit"),
            )
        }
    } catch (_: Exception) { emptyList() }

    private fun encodeChats(list: List<ChatMessage>): String = JSONArray().apply {
        list.forEach { m ->
            put(JSONObject().apply {
                put("id", m.id)
                put("sender", m.sender)
                put("content", m.content)
                put("language", m.language)
            })
        }
    }.toString()

    private fun decodeChats(raw: String?): List<ChatMessage> = try {
        val arr = JSONArray(raw.orEmpty().ifBlank { "[]" })
        List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            ChatMessage(
                id = o.optString("id"),
                sender = o.optString("sender", "user"),
                content = o.optString("content"),
                language = o.optString("language", "en"),
            )
        }
    } catch (_: Exception) { emptyList() }
}
