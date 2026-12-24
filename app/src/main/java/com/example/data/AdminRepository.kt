package com.example.data

import android.content.Context
import android.net.Uri
import com.example.BuildConfig
import com.example.model.AdminActivityLog
import com.example.model.AppSettings
import com.example.model.CropCatalogEntry
import com.example.model.DatasetRecord
import com.example.model.FarmerProfile
import com.example.model.ModelVersion
import com.example.model.TrainingJob
import com.example.model.TrainingLogEntry
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class BackendCloudStatus(
    val configured: Boolean,
    val reachable: Boolean,
    val gcsConfigured: Boolean = false,
    val cloudRunConfigured: Boolean = false,
    val message: String,
)

class AdminRepository(private val db: FirebaseFirestore) {

    private val auth = Firebase.auth
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(120, TimeUnit.SECONDS)
        .build()

    val apiBaseUrl: String
        get() = BuildConfig.MANAFORM_API_BASE_URL.trim().trimEnd('/')

    val isBackendConfigured: Boolean
        get() = apiBaseUrl.startsWith("https://") || apiBaseUrl.startsWith("http://10.0.2.2")

    private fun requireAdminActor(): Pair<String, String> {
        val user = auth.currentUser
            ?: throw IllegalStateException("Administrator authentication required.")
        return user.uid to (user.email ?: "admin")
    }

    suspend fun logActivity(
        action: String,
        targetType: String,
        targetId: String,
        summary: String,
    ) {
        val (uid, email) = auth.currentUser?.let { it.uid to (it.email ?: "admin") } ?: return
        try {
            db.collection("admin_activity_logs").document().set(
                mapOf(
                    "action" to action.trim().take(80),
                    "targetType" to targetType.trim().take(60),
                    "targetId" to targetId.trim().take(120),
                    "summary" to summary.trim().take(500),
                    "actorUid" to uid,
                    "actorEmail" to email.take(150),
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Audit failure should not crash UI flow
        }
    }

    // --- Real-Time Admin Observers ---
    fun observeDatasets(): Flow<List<DatasetRecord>> = flow {
        emitAll(
            db.collection("datasets")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(DatasetRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { emit(emptyList()) }
        )
    }

    fun observeCropCatalog(): Flow<List<CropCatalogEntry>> = flow {
        emitAll(
            db.collection("crop_catalog")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(CropCatalogEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { emit(emptyList()) }
        )
    }

    fun observeAllFarmers(): Flow<List<FarmerProfile>> = flow {
        emitAll(
            db.collection("farmers")
                .orderBy("registrationDate", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(FarmerProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { emit(emptyList()) }
        )
    }

    fun observeActivityLogs(): Flow<List<AdminActivityLog>> = flow {
        emitAll(
            db.collection("admin_activity_logs")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(150)
                .snapshots()
                .map { snap ->
                    snap.toObjects(AdminActivityLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { emit(emptyList()) }
        )
    }

    fun observeJobLogs(jobId: String): Flow<List<TrainingLogEntry>> = flow {
        if (jobId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            db.collection("training_jobs").document(jobId).collection("logs")
                .orderBy("timestamp", Query.Direction.ASCENDING)
                .limit(200)
                .snapshots()
                .map { snap ->
                    snap.toObjects(TrainingLogEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { emit(emptyList()) }
        )
    }

    // --- Backend Status Check (Honest, no simulation) ---
    suspend fun checkBackendStatus(): BackendCloudStatus = withContext(Dispatchers.IO) {
        if (!isBackendConfigured) {
            return@withContext BackendCloudStatus(
                configured = false,
                reachable = false,
                message = "FastAPI backend URL is not configured (MANAFORM_API_BASE_URL is empty). Firestore live management and on-device ZIP/TFLite validation are active."
            )
        }
        val token = try {
            auth.currentUser?.getIdToken(false)?.await()?.token
        } catch (_: Exception) {
            null
        } ?: return@withContext BackendCloudStatus(
            configured = true,
            reachable = false,
            message = "Unable to obtain verified administrator session token."
        )

        return@withContext try {
            val req = Request.Builder()
                .url("$apiBaseUrl/admin/status")
                .header("Authorization", "Bearer $token")
                .get()
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    BackendCloudStatus(
                        configured = true,
                        reachable = false,
                        message = "Backend responded HTTP ${resp.code}. Verify admin allowlist and deployment."
                    )
                } else {
                    val json = JSONObject(resp.body?.string().orEmpty())
                    val gcs = json.optBoolean("gcsConfigured", false)
                    val run = json.optBoolean("cloudRunConfigured", false)
                    BackendCloudStatus(
                        configured = true,
                        reachable = true,
                        gcsConfigured = gcs,
                        cloudRunConfigured = run,
                        message = "FastAPI backend connected · GCS: ${if (gcs) "Ready" else "Unset"} · Cloud Run Worker: ${if (run) "Ready" else "Unset"}"
                    )
                }
            }
        } catch (e: Exception) {
            BackendCloudStatus(
                configured = true,
                reachable = false,
                message = "Backend unreachable: ${e.message ?: "network error"}"
            )
        }
    }

    // --- Dataset Management ---
    suspend fun saveDatasetRecord(record: DatasetRecord): Result<String> {
        val path = "datasets"
        return try {
            val (uid, _) = requireAdminActor()
            val ref = db.collection("datasets").document()
            val payload = mapOf(
                "datasetId" to ref.id,
                "filename" to record.filename.trim().take(200),
                "versionTag" to record.versionTag.trim().ifBlank { "v1.0" }.take(40),
                "gcsPath" to record.gcsPath.trim().take(400),
                "status" to record.status.trim().ifBlank { "VALIDATED_LOCAL" }.take(40),
                "totalImages" to record.totalImages.coerceAtLeast(0L),
                "corruptedCount" to record.corruptedCount.coerceAtLeast(0L),
                "duplicateCount" to record.duplicateCount.coerceAtLeast(0L),
                "unsupportedCount" to record.unsupportedCount.coerceAtLeast(0L),
                "classCount" to record.classCount.coerceAtLeast(0L),
                "classCountsJson" to record.classCountsJson.ifBlank { "{}" }.take(8000),
                "fileSizeBytes" to record.fileSizeBytes.coerceAtLeast(0L),
                "uploadedBy" to uid,
                "notes" to record.notes.trim().take(1000),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            ref.set(payload).await()
            logActivity(
                action = "DATASET_REGISTERED",
                targetType = "dataset",
                targetId = ref.id,
                summary = "Registered ${record.filename} (${record.versionTag}) with ${record.totalImages} valid images across ${record.classCount} classes."
            )
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun uploadDatasetToBackend(
        context: Context,
        uri: Uri,
        filename: String,
        versionTag: String,
        notes: String,
    ): Result<String> = withContext(Dispatchers.IO) {
        if (!isBackendConfigured) {
            return@withContext Result.failure(
                IllegalStateException("Backend API URL (MANAFORM_API_BASE_URL) is not configured. Cloud Storage upload skipped.")
            )
        }
        val token = auth.currentUser?.getIdToken(false)?.await()?.token
            ?: return@withContext Result.failure(IllegalStateException("Admin session token missing."))

        return@withContext try {
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                ?: return@withContext Result.failure(IllegalStateException("Cannot read ZIP archive."))
            val body = MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart("version_tag", versionTag)
                .addFormDataPart("notes", notes)
                .addFormDataPart(
                    "file",
                    filename,
                    bytes.toRequestBody("application/zip".toMediaType())
                )
                .build()
            val req = Request.Builder()
                .url("$apiBaseUrl/admin/datasets")
                .header("Authorization", "Bearer $token")
                .post(body)
                .build()
            httpClient.newCall(req).execute().use { resp ->
                val text = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    Result.failure(IllegalStateException("Upload failed (HTTP ${resp.code}): $text"))
                } else {
                    val id = runCatching { JSONObject(text).optString("datasetId") }.getOrDefault("")
                    Result.success(id.ifBlank { "uploaded" })
                }
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateDatasetVersion(
        datasetId: String,
        versionTag: String,
        notes: String,
    ): Result<Unit> {
        val path = "datasets/$datasetId"
        return try {
            requireAdminActor()
            db.collection("datasets").document(datasetId).update(
                mapOf(
                    "versionTag" to versionTag.trim().ifBlank { "v1.0" }.take(40),
                    "notes" to notes.trim().take(1000),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            logActivity(
                action = "DATASET_UPDATED",
                targetType = "dataset",
                targetId = datasetId,
                summary = "Updated dataset version to $versionTag."
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteDataset(datasetId: String, filename: String): Result<Unit> {
        val path = "datasets/$datasetId"
        return try {
            requireAdminActor()
            db.collection("datasets").document(datasetId).delete().await()
            logActivity(
                action = "DATASET_DELETED",
                targetType = "dataset",
                targetId = datasetId,
                summary = "Deleted dataset record: $filename."
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Training Jobs (Extended with datasetId & modelVersionTag) ---
    suspend fun queueTrainingJobExtended(job: TrainingJob): Result<String> {
        val path = "training_jobs"
        return try {
            val (uid, _) = requireAdminActor()
            val ref = db.collection("training_jobs").document()
            val allowedArch = setOf("MobileNetV3Large", "MobileNetV3Small", "EfficientNetB0", "ResNet50V2", "Custom")
            val arch = if (job.architecture in allowedArch) job.architecture else "MobileNetV3Large"
            val payload = mutableMapOf<String, Any>(
                "datasetName" to job.datasetName.trim().take(200),
                "datasetId" to job.datasetId.trim().take(120),
                "architecture" to arch,
                "epochs" to job.epochs.coerceIn(1L, 200L),
                "batchSize" to job.batchSize.coerceIn(4L, 256L),
                "imageSize" to job.imageSize.coerceIn(96L, 512L),
                "learningRate" to job.learningRate.coerceIn(0.00001, 1.0),
                "validationSplit" to job.validationSplit.coerceIn(0.05, 0.45),
                "modelVersionTag" to job.modelVersionTag.trim().take(60),
                "status" to "QUEUED",
                "createdBy" to uid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (job.notes.isNotBlank()) payload["notes"] = job.notes.trim().take(1000)
            ref.set(payload).await()
            ref.collection("logs").document().set(
                mapOf(
                    "message" to "Training job queued by admin (${arch}, ${job.epochs} epochs, dataset: ${job.datasetName}). Awaiting Cloud Run worker.",
                    "timestamp" to FieldValue.serverTimestamp(),
                )
            ).await()
            logActivity(
                action = "TRAINING_QUEUED",
                targetType = "training_job",
                targetId = ref.id,
                summary = "Queued $arch training on ${job.datasetName} (${job.epochs} epochs)."
            )
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- Model Management (Register, Approve, Publish, Rollback) ---
    suspend fun registerModelVersion(model: ModelVersion): Result<String> {
        val path = "models"
        return try {
            requireAdminActor()
            val ref = db.collection("models").document()
            val payload = mapOf(
                "versionTag" to model.versionTag.trim().take(80),
                "architecture" to model.architecture.trim().take(60),
                "datasetVersion" to model.datasetVersion.trim().take(120),
                "status" to "PENDING_REVIEW",
                "confidenceThreshold" to model.confidenceThreshold.coerceIn(0.1, 0.99),
                "gcsPath" to model.gcsPath.trim().take(400),
                "labelsJson" to model.labelsJson.ifBlank { "[]" }.take(8000),
                "inputShape" to model.inputShape.ifBlank { "224x224x3" }.take(60),
                "outputClasses" to model.outputClasses.coerceAtLeast(0L),
                "modelSizeBytes" to model.modelSizeBytes.coerceAtLeast(0L),
                "notes" to model.notes.trim().take(1000),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            ref.set(payload).await()
            logActivity(
                action = "MODEL_REGISTERED",
                targetType = "model",
                targetId = ref.id,
                summary = "Registered model ${model.versionTag} (${model.architecture}, ${model.outputClasses} labels)."
            )
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun publishModel(
        modelId: String,
        versionTag: String,
        currentActiveModelId: String,
        currentThreshold: Double,
        isRollback: Boolean,
    ): Result<Unit> {
        val path = "models/$modelId"
        return try {
            requireAdminActor()
            val batch = db.batch()
            if (currentActiveModelId.isNotBlank() && currentActiveModelId != modelId) {
                val prevRef = db.collection("models").document(currentActiveModelId)
                batch.update(
                    prevRef,
                    mapOf(
                        "status" to "ARCHIVED",
                        "notes" to if (isRollback) "Replaced by rollback to $versionTag" else "Archived on publish of $versionTag",
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            }
            val targetRef = db.collection("models").document(modelId)
            batch.update(
                targetRef,
                mapOf(
                    "status" to "PUBLISHED",
                    "previousPublishedId" to currentActiveModelId,
                    "notes" to if (isRollback) "Rolled back to active production" else "Published to farmers",
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            val settingsRef = db.collection("app_settings").document("global")
            batch.set(
                settingsRef,
                mapOf(
                    "confidenceThreshold" to currentThreshold.coerceIn(0.1, 0.99),
                    "activeModelVersion" to versionTag.take(100),
                    "activeModelId" to modelId,
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
                com.google.firebase.firestore.SetOptions.merge()
            )
            batch.commit().await()
            logActivity(
                action = if (isRollback) "MODEL_ROLLBACK" else "MODEL_PUBLISHED",
                targetType = "model",
                targetId = modelId,
                summary = if (isRollback) "Rolled back active model to $versionTag." else "Published model $versionTag as active."
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Crop & Disease Catalog CRUD ---
    suspend fun saveCropCatalogEntry(entry: CropCatalogEntry): Result<Unit> {
        val path = "crop_catalog"
        return try {
            val (uid, _) = requireAdminActor()
            val ref = if (entry.id.isNotBlank()) {
                db.collection("crop_catalog").document(entry.id)
            } else {
                db.collection("crop_catalog").document()
            }
            val payload = mutableMapOf<String, Any>(
                "cropName" to entry.cropName.trim().take(100),
                "diseaseName" to entry.diseaseName.trim().take(160),
                "explanationEn" to entry.explanationEn.trim().take(2500),
                "explanationTe" to entry.explanationTe.trim().take(2500),
                "organicRemedies" to entry.organicRemedies.trim().take(2000),
                "chemicalGuidance" to entry.chemicalGuidance.trim().take(2000),
                "recommendations" to entry.recommendations.trim().take(2000),
                "enabled" to entry.enabled,
                "updatedBy" to uid,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (entry.id.isBlank()) {
                payload["createdAt"] = FieldValue.serverTimestamp()
            }
            ref.set(payload, com.google.firebase.firestore.SetOptions.merge()).await()
            logActivity(
                action = if (entry.id.isBlank()) "CATALOG_CREATED" else "CATALOG_UPDATED",
                targetType = "crop_catalog",
                targetId = ref.id,
                summary = "${if (entry.id.isBlank()) "Added" else "Updated"} ${entry.cropName} — ${entry.diseaseName}."
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleCropCatalogEnabled(entryId: String, label: String, enabled: Boolean): Result<Unit> {
        val path = "crop_catalog/$entryId"
        return try {
            val (uid, _) = requireAdminActor()
            db.collection("crop_catalog").document(entryId).update(
                mapOf(
                    "enabled" to enabled,
                    "updatedBy" to uid,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            logActivity(
                action = if (enabled) "CATALOG_ENABLED" else "CATALOG_DISABLED",
                targetType = "crop_catalog",
                targetId = entryId,
                summary = "${if (enabled) "Enabled" else "Disabled"} catalog entry: $label."
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCropCatalogEntry(entryId: String, label: String): Result<Unit> {
        val path = "crop_catalog/$entryId"
        return try {
            requireAdminActor()
            db.collection("crop_catalog").document(entryId).delete().await()
            logActivity(
                action = "CATALOG_DELETED",
                targetType = "crop_catalog",
                targetId = entryId,
                summary = "Deleted catalog entry: $label."
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Farmer Management ---
    suspend fun updateFarmerAccountStatus(farmerId: String, farmerName: String, newStatus: String): Result<Unit> {
        val path = "farmers/$farmerId"
        val cleanStatus = if (newStatus == "suspended") "suspended" else "active"
        return try {
            requireAdminActor()
            db.collection("farmers").document(farmerId).update(
                mapOf(
                    "accountStatus" to cleanStatus,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            logActivity(
                action = if (cleanStatus == "suspended") "FARMER_SUSPENDED" else "FARMER_REACTIVATED",
                targetType = "farmer",
                targetId = farmerId,
                summary = "Set farmer account status to $cleanStatus for $farmerName."
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Extended Application Settings ---
    suspend fun saveExtendedAppSettings(settings: AppSettings): Result<Unit> {
        val path = "app_settings/global"
        return try {
            requireAdminActor()
            val payload = mapOf(
                "confidenceThreshold" to settings.confidenceThreshold.coerceIn(0.1, 0.99),
                "activeModelVersion" to settings.activeModelVersion.trim().ifBlank { "ManaForm Vision AI" }.take(100),
                "activeModelId" to settings.activeModelId.trim().take(120),
                "enabledLanguagesJson" to settings.enabledLanguagesJson.trim().take(1000),
                "defaultLanguage" to settings.defaultLanguage.trim().ifBlank { "en" }.take(10),
                "defaultNotificationsEnabled" to settings.defaultNotificationsEnabled,
                "uncertainFallbackMessage" to settings.uncertainFallbackMessage.trim().take(500),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            db.collection("app_settings").document("global").set(
                payload,
                com.google.firebase.firestore.SetOptions.merge()
            ).await()
            logActivity(
                action = "SETTINGS_UPDATED",
                targetType = "settings",
                targetId = "global",
                summary = "Updated global settings (threshold ${(settings.confidenceThreshold * 100).toInt()}%, default lang: ${settings.defaultLanguage})."
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }
}
