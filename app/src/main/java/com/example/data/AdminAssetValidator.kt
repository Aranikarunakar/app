package com.example.data

import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import com.example.model.AdminActivityLog
import com.example.model.TrainingJob
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipInputStream

data class DatasetValidationReport(
    val filename: String,
    val fileSizeBytes: Long,
    val totalImages: Long,
    val corruptedCount: Long,
    val duplicateCount: Long,
    val unsupportedCount: Long,
    val classCounts: Map<String, Int>,
) {
    val classCountsJson: String
        get() {
            val obj = JSONObject()
            classCounts.toSortedMap().forEach { (k, v) -> obj.put(k, v) }
            return obj.toString()
        }
}

data class ModelValidationReport(
    val filename: String,
    val fileSizeBytes: Long,
    val hasValidTfl3Magic: Boolean,
    val labels: List<String>,
)

object AdminAssetValidator {

    private const val MAX_ZIP_BYTES = 500L * 1024L * 1024L // 500 MB compressed
    private const val MAX_UNCOMPRESSED_BYTES = 1500L * 1024L * 1024L // 1.5 GB zip-bomb cap
    private const val MAX_ZIP_ENTRIES = 50_000
    private const val MAX_SINGLE_ENTRY_BYTES = 25L * 1024L * 1024L // 25 MB per image
    private const val MAX_MODEL_BYTES = 200L * 1024L * 1024L // 200 MB model cap
    private val IMAGE_EXTENSIONS = setOf("jpg", "jpeg", "png", "webp")
    private val MODEL_EXTENSIONS = setOf("tflite", "litert")

    fun queryFileMeta(context: Context, uri: Uri): Pair<String, Long> {
        var name = "upload_file"
        var size = 0L
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
            if (cursor.moveToFirst()) {
                if (nameIdx >= 0) name = cursor.getString(nameIdx) ?: name
                if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) size = cursor.getLong(sizeIdx)
            }
        }
        return name to size
    }

    /**
     * Real on-device ZIP archive security & image integrity validation.
     * Rejects path traversal, zip bombs, oversized files, and counts real
     * valid/corrupted/duplicate/unsupported entries organized by parent folder.
     */
    fun validateDatasetZip(context: Context, uri: Uri): Result<DatasetValidationReport> {
        val (fileName, reportedSize) = queryFileMeta(context, uri)
        if (!fileName.lowercase(Locale.US).endsWith(".zip")) {
            return Result.failure(IllegalArgumentException("Only .zip dataset archives are supported."))
        }
        if (reportedSize > MAX_ZIP_BYTES) {
            return Result.failure(IllegalArgumentException("ZIP archive exceeds the 500 MB upload limit."))
        }

        return try {
            val stream = context.contentResolver.openInputStream(uri)
                ?: return Result.failure(IllegalStateException("Could not open selected archive."))

            val classCounts = linkedMapOf<String, Int>()
            val seenHashes = hashSetOf<String>()
            var totalImages = 0L
            var corruptedCount = 0L
            var duplicateCount = 0L
            var unsupportedCount = 0L
            var totalUncompressed = 0L
            var entryCount = 0

            ZipInputStream(stream).use { zis ->
                val buffer = ByteArray(8192)
                var entry = zis.nextEntry
                while (entry != null) {
                    entryCount++
                    if (entryCount > MAX_ZIP_ENTRIES) {
                        return Result.failure(
                            IllegalArgumentException("Archive exceeds $MAX_ZIP_ENTRIES entries limit.")
                        )
                    }

                    val normalized = entry.name.replace('\\', '/')
                    if (normalized.startsWith("/") || normalized.contains("../") || normalized == "..") {
                        return Result.failure(
                            IllegalArgumentException("Unsafe archive path rejected: ${entry.name}")
                        )
                    }

                    if (!entry.isDirectory && !normalized.startsWith("__MACOSX/")) {
                        val filePart = normalized.substringAfterLast('/')
                        if (!filePart.startsWith(".") && filePart.isNotBlank()) {
                            val ext = filePart.substringAfterLast('.', "").lowercase(Locale.US)
                            if (ext !in IMAGE_EXTENSIONS) {
                                // Drain safely to track total uncompressed bytes
                                var entryBytes = 0L
                                while (true) {
                                    val r = zis.read(buffer)
                                    if (r <= 0) break
                                    entryBytes += r
                                    totalUncompressed += r
                                    if (totalUncompressed > MAX_UNCOMPRESSED_BYTES) {
                                        return Result.failure(
                                            IllegalArgumentException("Archive uncompressed content exceeds 1.5 GB safety cap.")
                                        )
                                    }
                                }
                                unsupportedCount++
                            } else {
                                val baos = ByteArrayOutputStream()
                                var entryBytes = 0L
                                var oversized = false
                                while (true) {
                                    val r = zis.read(buffer)
                                    if (r <= 0) break
                                    entryBytes += r
                                    totalUncompressed += r
                                    if (totalUncompressed > MAX_UNCOMPRESSED_BYTES) {
                                        return Result.failure(
                                            IllegalArgumentException("Archive uncompressed content exceeds 1.5 GB safety cap.")
                                        )
                                    }
                                    if (entryBytes > MAX_SINGLE_ENTRY_BYTES) {
                                        oversized = true
                                        break
                                    }
                                    baos.write(buffer, 0, r)
                                }

                                if (oversized) {
                                    corruptedCount++
                                } else {
                                    val bytes = baos.toByteArray()
                                    val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
                                    if (opts.outWidth <= 0 || opts.outHeight <= 0) {
                                        corruptedCount++
                                    } else {
                                        val hash = sha256Hex(bytes)
                                        if (!seenHashes.add(hash)) {
                                            duplicateCount++
                                        } else {
                                            val parts = normalized.split('/').filter { it.isNotBlank() }
                                            val label = if (parts.size >= 2) parts[parts.size - 2] else "unclassified"
                                            classCounts[label] = (classCounts[label] ?: 0) + 1
                                            totalImages++
                                        }
                                    }
                                }
                            }
                        }
                    }

                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }

            if (totalImages == 0L) {
                return Result.failure(
                    IllegalArgumentException("No valid images (.jpg, .jpeg, .png, .webp) were found in this archive.")
                )
            }

            Result.success(
                DatasetValidationReport(
                    filename = fileName,
                    fileSizeBytes = reportedSize,
                    totalImages = totalImages,
                    corruptedCount = corruptedCount,
                    duplicateCount = duplicateCount,
                    unsupportedCount = unsupportedCount,
                    classCounts = classCounts,
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Validates a .tflite or .litert artifact header (FlatBuffers "TFL3" magic at bytes 4..8)
     * and optionally parses a companion labels text file.
     */
    fun validateModelFile(
        context: Context,
        modelUri: Uri,
        labelsUri: Uri? = null,
    ): Result<ModelValidationReport> {
        val (fileName, reportedSize) = queryFileMeta(context, modelUri)
        val ext = fileName.substringAfterLast('.', "").lowercase(Locale.US)
        if (ext !in MODEL_EXTENSIONS) {
            return Result.failure(IllegalArgumentException("Select a valid .tflite or .litert model file."))
        }
        if (reportedSize > MAX_MODEL_BYTES) {
            return Result.failure(IllegalArgumentException("Model file exceeds 200 MB limit."))
        }

        return try {
            val header = ByteArray(16)
            val bytesRead = context.contentResolver.openInputStream(modelUri)?.use { it.read(header) } ?: 0
            if (bytesRead < 8) {
                return Result.failure(IllegalArgumentException("Model file is empty or truncated."))
            }
            val magic = String(header, 4, 4, Charsets.US_ASCII)
            if (magic != "TFL3") {
                return Result.failure(
                    IllegalArgumentException("Invalid TFLite/LiteRT signature (expected TFL3 header, found '$magic').")
                )
            }

            val labels = if (labelsUri != null) {
                context.contentResolver.openInputStream(labelsUri)?.bufferedReader()?.useLines { lines ->
                    lines.map { it.trim() }.filter { it.isNotBlank() }.take(500).toList()
                }.orEmpty()
            } else emptyList()

            Result.success(
                ModelValidationReport(
                    filename = fileName,
                    fileSizeBytes = reportedSize,
                    hasValidTfl3Magic = true,
                    labels = labels,
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun formatBytes(bytes: Long): String = when {
        bytes >= 1024L * 1024L -> String.format(Locale.US, "%.2f MB", bytes / (1024.0 * 1024.0))
        bytes >= 1024L -> String.format(Locale.US, "%.1f KB", bytes / 1024.0)
        else -> "$bytes B"
    }

    fun buildTrainingReportCsv(jobs: List<TrainingJob>): String {
        val sb = StringBuilder()
        sb.appendLine("job_id,dataset,architecture,version_tag,status,epochs,batch_size,image_size,learning_rate,val_split,accuracy,precision,recall,f1_score,train_loss,val_loss,notes")
        jobs.forEach { j ->
            sb.appendLine(
                listOf(
                    csvEsc(j.id),
                    csvEsc(j.datasetName),
                    csvEsc(j.architecture),
                    csvEsc(j.modelVersionTag),
                    csvEsc(j.status),
                    j.epochs,
                    j.batchSize,
                    j.imageSize,
                    j.learningRate,
                    j.validationSplit,
                    j.accuracy?.let { String.format(Locale.US, "%.4f", it) }.orEmpty(),
                    j.precision?.let { String.format(Locale.US, "%.4f", it) }.orEmpty(),
                    j.recall?.let { String.format(Locale.US, "%.4f", it) }.orEmpty(),
                    j.f1Score?.let { String.format(Locale.US, "%.4f", it) }.orEmpty(),
                    j.trainLoss?.let { String.format(Locale.US, "%.4f", it) }.orEmpty(),
                    j.valLoss?.let { String.format(Locale.US, "%.4f", it) }.orEmpty(),
                    csvEsc(j.notes),
                ).joinToString(",")
            )
        }
        return sb.toString()
    }

    fun buildTrainingReportJson(job: TrainingJob): String {
        val obj = JSONObject()
        obj.put("jobId", job.id)
        obj.put("datasetName", job.datasetName)
        obj.put("datasetId", job.datasetId)
        obj.put("architecture", job.architecture)
        obj.put("modelVersionTag", job.modelVersionTag)
        obj.put("status", job.status)
        obj.put("epochs", job.epochs)
        obj.put("batchSize", job.batchSize)
        obj.put("imageSize", job.imageSize)
        obj.put("learningRate", job.learningRate)
        obj.put("validationSplit", job.validationSplit)
        job.accuracy?.let { obj.put("accuracy", it) }
        job.precision?.let { obj.put("precision", it) }
        job.recall?.let { obj.put("recall", it) }
        job.f1Score?.let { obj.put("f1Score", it) }
        job.trainLoss?.let { obj.put("trainLoss", it) }
        job.valLoss?.let { obj.put("valLoss", it) }
        if (job.confusionMatrixJson.isNotBlank()) obj.put("confusionMatrixJson", job.confusionMatrixJson)
        obj.put("notes", job.notes)
        return obj.toString(2)
    }

    fun buildActivityLogsCsv(logs: List<AdminActivityLog>): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
        val sb = StringBuilder()
        sb.appendLine("timestamp,action,target_type,target_id,actor_email,summary")
        logs.forEach { log ->
            val ts = log.createdAt?.toDate()?.let { fmt.format(it) } ?: ""
            sb.appendLine(
                listOf(
                    csvEsc(ts),
                    csvEsc(log.action),
                    csvEsc(log.targetType),
                    csvEsc(log.targetId),
                    csvEsc(log.actorEmail),
                    csvEsc(log.summary),
                ).joinToString(",")
            )
        }
        return sb.toString()
    }

    fun shareTextReport(context: Context, title: String, content: String, mimeType: String = "text/plain") {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_TEXT, content)
        }
        context.startActivity(Intent.createChooser(intent, title))
    }

    private fun csvEsc(raw: String): String {
        val clean = raw.replace("\"", "\"\"")
        return "\"$clean\""
    }

    private fun sha256Hex(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        val chars = CharArray(digest.size * 2)
        val hex = "0123456789abcdef"
        for (i in digest.indices) {
            val v = digest[i].toInt() and 0xFF
            chars[i * 2] = hex[v ushr 4]
            chars[i * 2 + 1] = hex[v and 0x0F]
        }
        return String(chars)
    }
}
