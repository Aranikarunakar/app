package com.example.data

import android.content.Context
import com.example.R
import com.example.model.AppLanguage
import com.example.model.AppSettings
import com.example.model.ChatMessage
import com.example.model.CropReminder
import com.example.model.DiseaseAlert
import com.example.model.DiseaseScan
import com.example.model.FarmerProfile
import com.example.model.MarketPrice
import com.example.model.ModelVersion
import com.example.model.ProfitRecord
import com.example.model.TrainingJob
import com.example.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

private const val ADMIN_EMAIL = "aranikarunakar02@gmail.com"

class ManaFormRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun normalizeLang(raw: String): String =
        if (raw in AppLanguage.supportedCodes) raw else AppLanguage.EN.code

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Authentication required to access cloud storage.")

    private fun <T> Flow<T>.logFirestoreErrors(
        operationType: OperationType,
        path: String,
        expectedUid: String,
    ): Flow<T> = catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val ex = firestoreError ?: (error as? Exception)
        if (ex != null && auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(ex, operationType, path)
        }
        throw error
    }

    // --- Admin Verification (Never allows client role self-escalation) ---
    suspend fun checkIsAdmin(uid: String): Boolean {
        if (uid.isBlank()) return false
        val user = auth.currentUser
        if (user?.email.equals(ADMIN_EMAIL, ignoreCase = true) && user?.isEmailVerified == true) {
            return true
        }
        return try {
            val doc = db.collection("admins").document(uid).get().await()
            doc.exists()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
    }

    // --- Registered Farmers Collection (Synced when an authenticated Firebase session is active) ---
    fun observeFarmerProfile(farmerId: String): Flow<FarmerProfile?> = flow {
        if (farmerId.isBlank()) {
            emit(null)
            return@flow
        }
        val path = "farmers/$farmerId"
        emitAll(
            db.collection("farmers").document(farmerId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(FarmerProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .logFirestoreErrors(OperationType.GET, path, farmerId)
        )
    }

    suspend fun saveFarmerProfile(profile: FarmerProfile): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Cloud sync requires an active Firebase Auth session."))
        val path = "farmers/$uid"
        return try {
            val ref = db.collection("farmers").document(uid)
            val existing = ref.get().await()
            val cleanLang = normalizeLang(profile.preferredLanguage)
            val cleanName = profile.farmerName.trim().take(100)
            val cleanPhone = profile.phoneNumber.trim().take(20)
            val cleanCode = profile.countryCode.trim().take(8).ifBlank { "+91" }
            val cleanState = profile.state.trim().take(100)
            val cleanDistrict = profile.district.trim().take(100)

            if (!existing.exists()) {
                val payload = mapOf<String, Any>(
                    "farmerId" to uid,
                    "farmerName" to cleanName,
                    "phoneNumber" to cleanPhone,
                    "countryCode" to cleanCode,
                    "state" to cleanState,
                    "district" to cleanDistrict,
                    "preferredLanguage" to cleanLang,
                    "registrationDate" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                ref.set(payload).await()
            } else {
                val updates = mapOf<String, Any>(
                    "farmerName" to cleanName,
                    "phoneNumber" to cleanPhone,
                    "countryCode" to cleanCode,
                    "state" to cleanState,
                    "district" to cleanDistrict,
                    "preferredLanguage" to cleanLang,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                ref.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- User Profile ---
    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        if (userId.isBlank()) {
            emit(null)
            return@flow
        }
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .logFirestoreErrors(OperationType.GET, path, userId)
        )
    }

    suspend fun ensureUserProfileExists(
        userId: String,
        displayName: String,
        email: String,
        photoUrl: String?,
        phoneNumber: String = "",
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Account mismatch." }
            val ref = db.collection("users").document(uid)
            val existing = ref.get().await()
            val cleanPhone = phoneNumber.trim().take(20)
            val cleanName = displayName.trim().take(100)
            if (!existing.exists()) {
                val safeName = cleanName.ifBlank { "Farmer" }
                val payload = mutableMapOf<String, Any>(
                    "userId" to uid,
                    "fullName" to safeName,
                    "preferredLanguage" to "en",
                    "notifyIrrigation" to true,
                    "notifyFertilizer" to true,
                    "notifyDiseaseAlerts" to true,
                    "notifyWeather" to true,
                    "notifyMarket" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                if (email.isNotBlank()) payload["email"] = email.take(150)
                if (!photoUrl.isNullOrBlank()) payload["photoUrl"] = photoUrl.take(500)
                if (cleanPhone.isNotBlank()) payload["mobile"] = cleanPhone
                ref.set(payload).await()
            } else {
                val updates = mutableMapOf<String, Any>()
                if (cleanPhone.isNotBlank() && existing.getString("mobile").isNullOrBlank()) {
                    updates["mobile"] = cleanPhone
                }
                if (cleanName.isNotBlank() && (existing.getString("fullName").isNullOrBlank() || existing.getString("fullName") == "Farmer")) {
                    updates["fullName"] = cleanName
                }
                if (updates.isNotEmpty()) {
                    updates["updatedAt"] = FieldValue.serverTimestamp()
                    ref.update(updates).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveVerifiedFarmerProfile(
        userId: String,
        fullName: String,
        verifiedPhone: String,
        preferredLanguage: String,
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Account mismatch." }
            val ref = db.collection("users").document(uid)
            val existing = ref.get().await()
            val cleanName = fullName.trim().ifBlank { "Farmer" }.take(100)
            val cleanPhone = verifiedPhone.trim().take(20)
            val lang = normalizeLang(preferredLanguage)
            if (!existing.exists()) {
                val payload = mutableMapOf<String, Any>(
                    "userId" to uid,
                    "fullName" to cleanName,
                    "preferredLanguage" to lang,
                    "notifyIrrigation" to true,
                    "notifyFertilizer" to true,
                    "notifyDiseaseAlerts" to true,
                    "notifyWeather" to true,
                    "notifyMarket" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                if (cleanPhone.isNotBlank()) payload["mobile"] = cleanPhone
                ref.set(payload).await()
            } else {
                val updates = mutableMapOf<String, Any>(
                    "fullName" to cleanName,
                    "preferredLanguage" to lang,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                if (cleanPhone.isNotBlank()) updates["mobile"] = cleanPhone
                ref.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateUserProfile(
        fullName: String,
        mobile: String,
        village: String,
        preferredLanguage: String,
        notifyIrrigation: Boolean,
        notifyFertilizer: Boolean,
        notifyDiseaseAlerts: Boolean,
        notifyWeather: Boolean,
        notifyMarket: Boolean,
        state: String = "",
        district: String = "",
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid"
        return try {
            val cleanName = fullName.trim().ifBlank { "Farmer" }.take(100)
            val lang = normalizeLang(preferredLanguage)
            val updates = mutableMapOf<String, Any>(
                "fullName" to cleanName,
                "mobile" to mobile.trim().take(20),
                "village" to village.trim().take(120),
                "preferredLanguage" to lang,
                "notifyIrrigation" to notifyIrrigation,
                "notifyFertilizer" to notifyFertilizer,
                "notifyDiseaseAlerts" to notifyDiseaseAlerts,
                "notifyWeather" to notifyWeather,
                "notifyMarket" to notifyMarket,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (state.isNotBlank()) updates["state"] = state.trim().take(100)
            if (district.isNotBlank()) updates["district"] = district.trim().take(100)
            db.collection("users").document(uid).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Disease Scans ---
    fun observeDiseaseScans(userId: String): Flow<List<DiseaseScan>> = flow {
        if (userId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "users/$userId/disease_scans"
        emitAll(
            db.collection("users").document(userId).collection("disease_scans")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(DiseaseScan::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logFirestoreErrors(OperationType.LIST, path, userId)
        )
    }

    suspend fun saveDiseaseScan(scan: DiseaseScan): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "none"}/disease_scans"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("disease_scans").document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "cropName" to scan.cropName.ifBlank { "Crop Leaf" }.take(100),
                "diseaseName" to scan.diseaseName.ifBlank { "Uncertain" }.take(160),
                "confidencePercent" to scan.confidencePercent.coerceIn(0.0, 100.0),
                "healthy" to scan.healthy,
                "uncertain" to scan.uncertain,
                "explanation" to scan.explanation.take(3000),
                "symptoms" to scan.symptoms.take(2500),
                "causes" to scan.causes.take(2000),
                "prevention" to scan.prevention.take(2500),
                "organicRemedies" to scan.organicRemedies.take(2500),
                "chemicalGuidance" to scan.chemicalGuidance.take(2500),
                "recoverySteps" to scan.recoverySteps.take(2500),
                "language" to normalizeLang(scan.language),
                "modelSource" to scan.modelSource.ifBlank { "ManaForm Cloud Vision" }.take(100),
                "createdAt" to FieldValue.serverTimestamp(),
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteDiseaseScan(scanId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid/disease_scans/$scanId"
        return try {
            require(scanId.isNotBlank())
            db.collection("users").document(uid).collection("disease_scans").document(scanId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Profit Records ---
    fun observeProfitRecords(userId: String): Flow<List<ProfitRecord>> = flow {
        if (userId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "users/$userId/profit_records"
        emitAll(
            db.collection("users").document(userId).collection("profit_records")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ProfitRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logFirestoreErrors(OperationType.LIST, path, userId)
        )
    }

    suspend fun saveProfitRecord(record: ProfitRecord): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "none"}/profit_records"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("profit_records").document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "cropName" to record.cropName.trim().ifBlank { "Crop" }.take(100),
                "fieldSize" to record.fieldSize.coerceIn(0.01, 100000.0),
                "areaUnit" to if (record.areaUnit in listOf("acres", "hectares", "cents")) record.areaUnit else "acres",
                "seedsCost" to record.seedsCost.coerceAtLeast(0.0),
                "fertilizerCost" to record.fertilizerCost.coerceAtLeast(0.0),
                "pesticideCost" to record.pesticideCost.coerceAtLeast(0.0),
                "labourCost" to record.labourCost.coerceAtLeast(0.0),
                "irrigationCost" to record.irrigationCost.coerceAtLeast(0.0),
                "transportationCost" to record.transportationCost.coerceAtLeast(0.0),
                "otherCost" to record.otherCost.coerceAtLeast(0.0),
                "expectedProduction" to record.expectedProduction.coerceAtLeast(0.0),
                "expectedPrice" to record.expectedPrice.coerceAtLeast(0.0),
                "totalExpenses" to record.totalExpenses.coerceAtLeast(0.0),
                "expectedRevenue" to record.expectedRevenue.coerceAtLeast(0.0),
                "expectedProfit" to record.expectedProfit,
                "createdAt" to FieldValue.serverTimestamp(),
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteProfitRecord(recordId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid/profit_records/$recordId"
        return try {
            db.collection("users").document(uid).collection("profit_records").document(recordId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Crop Reminders ---
    fun observeReminders(userId: String): Flow<List<CropReminder>> = flow {
        if (userId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "users/$userId/reminders"
        emitAll(
            db.collection("users").document(userId).collection("reminders")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(CropReminder::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logFirestoreErrors(OperationType.LIST, path, userId)
        )
    }

    suspend fun addReminder(reminder: CropReminder): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "none"}/reminders"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("reminders").document()
            docPath = docRef.path
            val validCat = if (reminder.category in listOf("irrigation", "fertilizer", "disease", "harvest", "general")) {
                reminder.category
            } else "general"
            val payload = mutableMapOf<String, Any>(
                "userId" to uid,
                "cropName" to reminder.cropName.trim().ifBlank { "Crop" }.take(100),
                "stageTitle" to reminder.stageTitle.trim().ifBlank { "General" }.take(120),
                "activityTitle" to reminder.activityTitle.trim().ifBlank { "Field Activity" }.take(200),
                "dueDateIso" to reminder.dueDateIso.trim().take(30),
                "category" to validCat,
                "completed" to reminder.completed,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (reminder.notes.isNotBlank()) payload["notes"] = reminder.notes.trim().take(600)
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleReminderCompleted(reminderId: String, completed: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid/reminders/$reminderId"
        return try {
            db.collection("users").document(uid).collection("reminders").document(reminderId)
                .update(mapOf("completed" to completed, "updatedAt" to FieldValue.serverTimestamp()))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteReminder(reminderId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid/reminders/$reminderId"
        return try {
            db.collection("users").document(uid).collection("reminders").document(reminderId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- AI Chat Messages ---
    fun observeChatMessages(userId: String): Flow<List<ChatMessage>> = flow {
        if (userId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "users/$userId/chat_messages"
        emitAll(
            db.collection("users").document(userId).collection("chat_messages")
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logFirestoreErrors(OperationType.LIST, path, userId)
        )
    }

    suspend fun addChatMessage(sender: String, content: String, language: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "none"}/chat_messages"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("chat_messages").document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "sender" to if (sender == "model") "model" else "user",
                "content" to content.trim().take(8000),
                "language" to normalizeLang(language),
                "createdAt" to FieldValue.serverTimestamp(),
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun clearChatHistory(): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid/chat_messages"
        return try {
            val snap = db.collection("users").document(uid).collection("chat_messages").get().await()
            val batch = db.batch()
            snap.documents.forEach { batch.delete(it.reference) }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Public Verified Regional Alerts ---
    fun observeVerifiedAlerts(userId: String): Flow<List<DiseaseAlert>> = flow {
        if (userId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "disease_alerts"
        emitAll(
            db.collection("disease_alerts")
                .whereEqualTo("verified", true)
                .snapshots()
                .map { snap ->
                    snap.toObjects(DiseaseAlert::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.alertDateIso }
                }
                .logFirestoreErrors(OperationType.LIST, path, userId)
        )
    }

    suspend fun createDiseaseAlert(alert: DiseaseAlert): Result<Unit> {
        var docPath = "disease_alerts"
        return try {
            requireUserId()
            val ref = db.collection("disease_alerts").document()
            docPath = ref.path
            val payload = mapOf(
                "cropName" to alert.cropName.trim().take(100),
                "diseaseName" to alert.diseaseName.trim().take(160),
                "locationLabel" to alert.locationLabel.trim().take(160),
                "alertDateIso" to alert.alertDateIso.trim().take(30),
                "guidance" to alert.guidance.trim().take(2000),
                "severity" to if (alert.severity in listOf("low", "moderate", "high")) alert.severity else "moderate",
                "verified" to alert.verified,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteDiseaseAlert(alertId: String): Result<Unit> {
        val path = "disease_alerts/$alertId"
        return try {
            requireUserId()
            db.collection("disease_alerts").document(alertId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Verified Market Prices ---
    fun observeMarketPrices(userId: String): Flow<List<MarketPrice>> = flow {
        if (userId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "market_prices"
        emitAll(
            db.collection("market_prices")
                .whereGreaterThan("pricePerUnit", 0.0)
                .snapshots()
                .map { snap ->
                    snap.toObjects(MarketPrice::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.priceDateIso }
                }
                .logFirestoreErrors(OperationType.LIST, path, userId)
        )
    }

    suspend fun createMarketPrice(price: MarketPrice): Result<Unit> {
        var docPath = "market_prices"
        return try {
            requireUserId()
            val ref = db.collection("market_prices").document()
            docPath = ref.path
            val payload = mapOf(
                "cropName" to price.cropName.trim().take(100),
                "marketName" to price.marketName.trim().take(160),
                "marketLocation" to price.marketLocation.trim().take(160),
                "pricePerUnit" to price.pricePerUnit.coerceAtLeast(1.0),
                "unit" to price.unit.trim().ifBlank { "Quintal" }.take(40),
                "sourceName" to price.sourceName.trim().take(160),
                "priceDateIso" to price.priceDateIso.trim().take(30),
                "trend" to if (price.trend in listOf("up", "stable", "down")) price.trend else "stable",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteMarketPrice(priceId: String): Result<Unit> {
        val path = "market_prices/$priceId"
        return try {
            requireUserId()
            db.collection("market_prices").document(priceId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- App Settings (Confidence Threshold & Active Model Info) ---
    fun observeAppSettings(userId: String): Flow<AppSettings?> = flow {
        if (userId.isBlank()) {
            emit(null)
            return@flow
        }
        val path = "app_settings/global"
        emitAll(
            db.collection("app_settings").document("global")
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(AppSettings::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { _ -> emit(null) }
        )
    }

    suspend fun saveAppSettings(threshold: Double, activeModelVersion: String): Result<Unit> {
        val path = "app_settings/global"
        return try {
            requireUserId()
            val payload = mapOf(
                "confidenceThreshold" to threshold.coerceIn(0.1, 0.99),
                "activeModelVersion" to activeModelVersion.trim().ifBlank { "Vision Cloud Active" }.take(100),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            db.collection("app_settings").document("global").set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- Admin-Only Cloud ML Training Jobs ---
    fun observeTrainingJobs(userId: String): Flow<List<TrainingJob>> = flow {
        if (userId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "training_jobs"
        emitAll(
            db.collection("training_jobs")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(TrainingJob::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logFirestoreErrors(OperationType.LIST, path, userId)
        )
    }

    suspend fun queueTrainingJob(job: TrainingJob): Result<Unit> {
        var docPath = "training_jobs"
        return try {
            val uid = requireUserId()
            val ref = db.collection("training_jobs").document()
            docPath = ref.path
            val arch = if (job.architecture in listOf("MobileNetV3Large", "MobileNetV3Small", "EfficientNetB0")) {
                job.architecture
            } else "MobileNetV3Large"
            val payload = mutableMapOf<String, Any>(
                "datasetName" to job.datasetName.trim().take(200),
                "architecture" to arch,
                "epochs" to job.epochs.coerceIn(1L, 200L),
                "batchSize" to job.batchSize.coerceIn(4L, 256L),
                "imageSize" to job.imageSize.coerceIn(96L, 512L),
                "learningRate" to job.learningRate.coerceIn(0.00001, 1.0),
                "validationSplit" to job.validationSplit.coerceIn(0.05, 0.45),
                "status" to "QUEUED",
                "createdBy" to uid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (job.notes.isNotBlank()) payload["notes"] = job.notes.trim().take(1000)
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateTrainingJobStatus(jobId: String, status: String, notes: String): Result<Unit> {
        val path = "training_jobs/$jobId"
        return try {
            requireUserId()
            db.collection("training_jobs").document(jobId)
                .update(
                    mapOf(
                        "status" to status,
                        "notes" to notes.trim().take(1000),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Admin Model Versions Registry ---
    fun observeAllModels(userId: String): Flow<List<ModelVersion>> = flow {
        if (userId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "models"
        emitAll(
            db.collection("models")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ModelVersion::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logFirestoreErrors(OperationType.LIST, path, userId)
        )
    }

    suspend fun updateModelStatus(modelId: String, status: String, notes: String): Result<Unit> {
        val path = "models/$modelId"
        return try {
            requireUserId()
            db.collection("models").document(modelId)
                .update(
                    mapOf(
                        "status" to status,
                        "notes" to notes.trim().take(1000),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }
}
