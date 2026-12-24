package com.example.data

import android.graphics.Bitmap
import android.util.Log
import com.example.model.AppLanguage
import com.example.model.DiseaseScan
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "ManaFormAI"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
    "unavailable", "overloaded", "high demand", "resource exhausted",
    "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded"
)

class AiAssistantRepository {

    private val diseaseSchema = Schema.obj(
        properties = mapOf(
            "isPlantLeaf" to Schema.boolean(description = "True only if the photo clearly shows a plant leaf or crop foliage."),
            "cropName" to Schema.string(description = "Identified crop name, or 'Unknown' if unclear."),
            "diseaseName" to Schema.string(description = "Disease name or 'Healthy Leaf' or 'Uncertain / Retake Photo'."),
            "confidencePercent" to Schema.double(description = "Estimated visual match likelihood 0 to 100. Be honest and lower when unclear."),
            "healthy" to Schema.boolean(description = "True only if leaf appears healthy."),
            "explanation" to Schema.string(description = "Clear farmer-friendly explanation."),
            "symptoms" to Schema.string(description = "Observable symptoms visible on the leaf."),
            "causes" to Schema.string(description = "Common biological or environmental causes."),
            "prevention" to Schema.string(description = "Preventive agronomic practices."),
            "organicRemedies" to Schema.string(description = "Neem-based, biocontrol, sanitation, and cultural options."),
            "chemicalGuidance" to Schema.string(description = "General active-ingredient category guidance with explicit label and local expert warning. Never invent dosages."),
            "recoverySteps" to Schema.string(description = "Practical step-by-step next actions."),
        )
    )

    private fun assistantSystemInstruction(language: AppLanguage): Content = content {
        val langRule = "Respond clearly and warmly in simple ${language.label} (${language.nativeLabel}) suitable for farmers."
        text(
            """
            You are ManaForm's Smart Agriculture Assistant helping farmers with crop cultivation, plant disease prevention, organic remedies, irrigation, fertilizers, weather preparation, harvesting, and farm planning.
            $langRule
            Strict safety rules:
            1. Never fabricate agricultural facts, live market prices, live sensor readings, or claim certainty when information is missing.
            2. Never invent exact pesticide dosages or unsafe chemical tank mixes. For chemical treatments, always mention active-ingredient categories, reading the product label, wearing protective gear, and consulting a local agricultural officer.
            3. Do NOT discuss wildlife, tigers, government schemes, or political news.
            4. Keep responses structured, concise, and easy to read on a phone screen.
            """.trimIndent()
        )
    }

    private fun chatModel(modelName: String, level: ThinkingLevel, language: AppLanguage): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = assistantSystemInstruction(language),
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private fun diseaseModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = content {
                text(
                    """
                    You are a careful agricultural plant-pathology assistant analyzing a crop leaf photo.
                    Strict honesty rules:
                    - If the image is NOT a plant leaf, blurry, too dark, or unsupported, set isPlantLeaf=false, diseaseName="Uncertain - Image Unclear", confidencePercent below 40, and ask the farmer to upload a clear close-up leaf photo in daylight.
                    - Never confuse visual likelihood with disease severity.
                    - Never invent pesticide dosages or unsafe chemical mixes. Always advise checking product labels and local agricultural extension guidance for chemical options.
                    - Use clear, simple wording suitable for farmers.
                    """.trimIndent()
                )
            },
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = diseaseSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryDiseaseModel by lazy { diseaseModel(PRIMARY_MODEL, ThinkingLevel.LOW) }
    private val fallbackDiseaseModel by lazy { diseaseModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL) }

    private fun isTransient(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) || TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T,
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; failing over", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransient(e)) throw e
            Log.w(TAG, "Primary model hit transient error; failing over", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun streamFarmingChat(
        history: List<Pair<String, String>>,
        userMessage: String,
        language: AppLanguage,
        onChunk: (String) -> Unit,
    ): Result<String> = try {
        val chatHistory = history.takeLast(12).map { (sender, text) ->
            content(if (sender == "model") "model" else "user") { text(text) }
        }
        val primary = chatModel(PRIMARY_MODEL, ThinkingLevel.LOW, language)
        val fallback = chatModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, language)
        val reply = runWithFallback(primary, fallback) { model ->
            val chat = model.startChat(history = chatHistory)
            val buffer = StringBuilder()
            chat.sendMessageStream(userMessage).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onChunk(buffer.toString())
                }
            }
            buffer.toString()
        }
        if (reply.isBlank()) {
            Result.failure(Exception("Empty response received. Please try again."))
        } else {
            Result.success(reply)
        }
    } catch (e: TimeoutCancellationException) {
        Log.e(TAG, "Chat timed out", e)
        val strings = AppStrings.forLanguage(language)
        Result.failure(
            Exception(
                if (language == AppLanguage.TE) "సమాధానం రావడానికి సమయం పట్టింది. దయచేసి మళ్లీ ప్రయత్నించండి."
                else strings.genericError
            )
        )
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.e(TAG, "Chat failed", e)
        val strings = AppStrings.forLanguage(language)
        Result.failure(
            Exception(
                if (language == AppLanguage.TE) "సేవ తాత్కాలికంగా అందుబాటులో లేదు. దయచేసి మళ్లీ ప్రయత్నించండి."
                else strings.genericError
            )
        )
    }

    suspend fun analyzeLeafImage(
        bitmap: Bitmap,
        language: AppLanguage,
        confidenceThresholdPercent: Double,
    ): Result<DiseaseScan> = try {
        val scaled = scaleBitmapForInference(bitmap, maxDim = 1024)
        val langLabel = "${language.label} (${language.nativeLabel})"
        val prompt = content {
            image(scaled)
            text(
                "Analyze this crop leaf image. Provide every text field in $langLabel. " +
                    "Be honest about image clarity and confidence. For chemicalGuidance, only mention general active-ingredient categories and advise following the product label and consulting a local agricultural officer."
            )
        }
        val jsonStr = runWithFallback(primaryDiseaseModel, fallbackDiseaseModel) { model ->
            val sb = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                sb.append(chunk.text.orEmpty())
            }
            sb.toString()
        }
        if (jsonStr.isBlank()) {
            return Result.failure(Exception("Could not analyze image. Please try again."))
        }
        val obj = JSONObject(jsonStr)
        val isLeaf = obj.optBoolean("isPlantLeaf", false)
        val rawConfidence = obj.optDouble("confidencePercent", 0.0).coerceIn(0.0, 100.0)
        val uncertain = !isLeaf || rawConfidence < confidenceThresholdPercent
        val healthy = isLeaf && !uncertain && obj.optBoolean("healthy", false)

        val scan = DiseaseScan(
            cropName = obj.optString("cropName", "Unknown").ifBlank { "Unknown" },
            diseaseName = if (!isLeaf) {
                if (language == AppLanguage.TE) "ఆకు స్పష్టంగా లేదు" else "Leaf Not Clearly Detected"
            } else if (uncertain) {
                if (language == AppLanguage.TE) "అనిశ్చిత ఫలితం — స్పష్టమైన ఫోటో తీయండి" else "Uncertain Result — Retake Photo"
            } else {
                obj.optString("diseaseName", "Unknown")
            },
            confidencePercent = rawConfidence,
            healthy = healthy,
            uncertain = uncertain,
            explanation = obj.optString("explanation", ""),
            symptoms = obj.optString("symptoms", ""),
            causes = obj.optString("causes", ""),
            prevention = obj.optString("prevention", ""),
            organicRemedies = obj.optString("organicRemedies", ""),
            chemicalGuidance = obj.optString("chemicalGuidance", ""),
            recoverySteps = obj.optString("recoverySteps", ""),
            language = language.code,
            modelSource = "ManaForm Vision AI",
        )
        Result.success(scan)
    } catch (e: TimeoutCancellationException) {
        Log.e(TAG, "Leaf analysis timed out", e)
        val strings = AppStrings.forLanguage(language)
        Result.failure(
            Exception(
                if (language == AppLanguage.TE) "విశ్లేషణకు సమయం పట్టింది. దయచేసి మళ్లీ ప్రయత్నించండి."
                else strings.genericError
            )
        )
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.e(TAG, "Leaf analysis failed", e)
        val strings = AppStrings.forLanguage(language)
        Result.failure(
            Exception(
                if (language == AppLanguage.TE) "ఆకు విశ్లేషణ తాత్కాలికంగా అందుబాటులో లేదు. మళ్లీ ప్రయత్నించండి."
                else strings.genericError
            )
        )
    }

    private fun scaleBitmapForInference(src: Bitmap, maxDim: Int): Bitmap {
        val w = src.width
        val h = src.height
        if (w <= maxDim && h <= maxDim) return src
        val ratio = maxDim.toFloat() / maxOf(w, h).toFloat()
        return Bitmap.createScaledBitmap(src, (w * ratio).toInt().coerceAtLeast(1), (h * ratio).toInt().coerceAtLeast(1), true)
    }
}
