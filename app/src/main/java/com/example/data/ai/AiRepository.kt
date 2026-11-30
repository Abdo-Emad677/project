package com.example.data.ai

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Log
import com.example.i18n.AppLanguage
import com.example.model.ChatMessage
import com.example.model.ChatRole
import com.example.model.FindingScore
import com.example.model.GroundedGuidelineResult
import com.example.model.GroundingInfo
import com.example.model.GroundingSource
import com.example.model.SavedAnalysis
import com.example.model.SuspiciousRegion
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.GenerateContentResponse
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.Tool
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import kotlin.math.max
import kotlin.math.roundToInt

private const val TAG = "FirebaseAiRepository"
private const val PRIMARY_XRAY_MODEL = "gemini-3.5-flash-lite"
private const val FALLBACK_XRAY_MODEL = "gemini-3.8-flash"
private const val PRIMARY_XRAY_TIMEOUT_MS = 4_000L
private const val FALLBACK_XRAY_TIMEOUT_MS = 2_000L
private const val AI_IMAGE_PREPROCESS_TIMEOUT_MS = 2_000L
private const val AI_CHAT_TIMEOUT_MS = 60_000L
private const val XRAY_MAX_DIMENSION_PX = 768
private const val XRAY_JPEG_QUALITY = 75

sealed interface ChatStreamEvent {
    data class Chunk(val accumulatedText: String, val grounding: GroundingInfo?) : ChatStreamEvent
    data class Completed(val finalText: String, val grounding: GroundingInfo?) : ChatStreamEvent
}

interface AiRepository {
    suspend fun analyzeStudyImage(
        studyId: String,
        imageId: String?,
        imagePath: String,
        patientCode: String,
        language: AppLanguage,
        patientContext: String = ""
    ): Result<SavedAnalysis>

    fun streamChatMessage(
        role: ChatRole,
        history: List<ChatMessage>,
        userPrompt: String,
        studyContext: String?,
        language: AppLanguage
    ): Flow<ChatStreamEvent>

    suspend fun lookupClinicalGuidelines(
        finding: String,
        language: AppLanguage
    ): Result<GroundedGuidelineResult>
}

class FirebaseAiRepository : AiRepository {

    private val xraySchema: Schema by lazy {
        val regionSchema = Schema.obj(
            properties = mapOf(
                "label" to Schema.string(description = "Short abnormality label"),
                "location" to Schema.string(description = "Anatomical lung zone"),
                "x" to Schema.integer(description = "Left 0-1000"),
                "y" to Schema.integer(description = "Top 0-1000"),
                "width" to Schema.integer(description = "Width 1-1000"),
                "height" to Schema.integer(description = "Height 1-1000")
            )
        )
        Schema.obj(
            properties = mapOf(
                "priority" to Schema.enumeration(
                    values = listOf("High", "Medium", "Low"),
                    description = "Triage urgency level"
                ),
                "primary_finding" to Schema.string(
                    description = "Primary finding (e.g. Pneumothorax, Pneumonia, Effusion, Cardiomegaly, Atelectasis, or No obvious acute abnormality)"
                ),
                "confidence" to Schema.integer(description = "Confidence score 0-100"),
                "short_summary" to Schema.string(description = "Concise 1-2 sentence clinical summary"),
                "region" to regionSchema
            ),
            optionalProperties = listOf("region")
        )
    }

    private val primaryLiteGenerationConfig by lazy {
        generationConfig {
            maxOutputTokens = 320
            responseMimeType = "application/json"
            responseSchema = xraySchema
            thinkingConfig = thinkingConfig {
                thinkingLevel = ThinkingLevel.MINIMAL
            }
        }
    }

    private val fallbackFlashGenerationConfig by lazy {
        generationConfig {
            maxOutputTokens = 320
            responseMimeType = "application/json"
            responseSchema = xraySchema
            thinkingConfig = thinkingConfig {
                thinkingLevel = ThinkingLevel.LOW
            }
        }
    }

    private val xraySystemInstruction by lazy {
        content {
            text(
                "Fast chest X-ray triage assistant. Factor clinical history (age, symptoms, smoking, comorbidities, prior TB/surgery) " +
                    "into priority and primary_finding. Return concise JSON matching schema; omit region if normal."
            )
        }
    }

    private val primaryXrayModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_XRAY_MODEL,
            generationConfig = primaryLiteGenerationConfig,
            systemInstruction = xraySystemInstruction
        )
    }

    private val fallbackXrayModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_XRAY_MODEL,
            generationConfig = fallbackFlashGenerationConfig,
            systemInstruction = xraySystemInstruction
        )
    }

    private val guidelineSearchModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            tools = listOf(Tool.googleSearch()),
            systemInstruction = content {
                text(
                    "You are a radiology triage clinical guideline assistant. " +
                        "Use Google Search to retrieve up-to-date peer-reviewed or society clinical guidelines " +
                        "(e.g., RSNA, ACR Appropriateness Criteria, BTS, Fleischner Society, IDSA, WHO) " +
                        "for chest radiograph findings. Summarize concise triage urgency, recommended follow-up imaging, " +
                        "and key red flags. Always remind that final decisions belong to the clinician."
                )
            }
        )
    }

    private val chatModels: Map<Pair<ChatRole, AppLanguage>, GenerativeModel> by lazy {
        buildMap {
            for (role in ChatRole.entries) {
                for (lang in AppLanguage.entries) {
                    put(
                        role to lang,
                        Firebase.ai.generativeModel(
                            modelName = role.modelName,
                            tools = if (role.useSearchGrounding) listOf(Tool.googleSearch()) else null,
                            systemInstruction = content {
                                text(role.systemInstruction(lang))
                            }
                        )
                    )
                }
            }
        }
    }

    override suspend fun analyzeStudyImage(
        studyId: String,
        imageId: String?,
        imagePath: String,
        patientCode: String,
        language: AppLanguage,
        patientContext: String
    ): Result<SavedAnalysis> {
        val startMs = System.currentTimeMillis()
        var currentModel = PRIMARY_XRAY_MODEL
        Log.i(
            TAG,
            "[XRAY_START] studyId=$studyId imageId=${imageId ?: "primary"} patientCode=$patientCode startMs=$startMs hasContext=${patientContext.isNotBlank()}"
        )

        return try {
            verifyFirebaseConfigured()

            val encoded = withTimeout(AI_IMAGE_PREPROCESS_TIMEOUT_MS) {
                withContext(Dispatchers.IO) {
                    encodeResizedJpegBytes(imagePath)
                }
            } ?: return Result.failure(
                IllegalArgumentException("Could not load X-ray image from storage ($imagePath).")
            )

            val prepElapsedMs = System.currentTimeMillis() - startMs
            Log.i(
                TAG,
                "[XRAY_IMAGE_READY] studyId=$studyId originalBytes=${encoded.originalBytes} compressedBytes=${encoded.bytes.size} dimensions=${encoded.width}x${encoded.height} prepElapsedMs=$prepElapsedMs"
            )

            val languageDirective = if (language == AppLanguage.AR) {
                "Arabic text for short_summary, primary_finding, region."
            } else {
                "English text for short_summary, primary_finding, region."
            }

            val clinicalLine = patientContext.trim()
                .takeIf { it.isNotBlank() }
                ?.let { " History: $it." }
                ?: ""

            val prompt = "Triage chest X-ray ($patientCode).$clinicalLine $languageDirective"
            val requestContent = content {
                inlineData(encoded.bytes, "image/jpeg")
                text(prompt)
            }

            val inferenceStartMs = System.currentTimeMillis()
            val (response, usedModel) = executePrimaryWithSingleFastFallback(
                requestContent = requestContent,
                startMs = startMs,
                onModelAttempt = { model -> currentModel = model }
            )
            currentModel = usedModel
            val inferenceDurationMs = System.currentTimeMillis() - inferenceStartMs

            val rawJson = response.text?.trim()
                ?.takeIf { it.isNotBlank() }
                ?: run {
                    Log.e(TAG, "[XRAY_EMPTY_RESPONSE] model=$usedModel inferenceMs=$inferenceDurationMs")
                    return Result.failure(IllegalStateException("Gemini ($usedModel) returned an empty response."))
                }

            Log.i(
                TAG,
                "[XRAY_RESPONSE_OK] model=$usedModel inferenceMs=$inferenceDurationMs responseChars=${rawJson.length}"
            )

            val parsed = parseAnalysisJson(rawJson, usedModel, language)
            val totalMs = System.currentTimeMillis() - startMs
            Log.i(
                TAG,
                "[XRAY_DONE] studyId=$studyId model=$usedModel priority=${parsed.priority} finding=${parsed.finding} score=${parsed.score} totalMs=$totalMs"
            )
            Result.success(parsed)
        } catch (e: TimeoutCancellationException) {
            val elapsedMs = System.currentTimeMillis() - startMs
            val msg = "Request timed out after ${elapsedMs / 1000.0}s ($currentModel). Tap Retry analysis."
            Log.e(TAG, "[XRAY_TIMEOUT] studyId=$studyId model=$currentModel elapsedMs=$elapsedMs", e)
            Result.failure(IllegalStateException(msg, e))
        } catch (e: CancellationException) {
            Log.w(TAG, "[XRAY_CANCELLED] studyId=$studyId elapsedMs=${System.currentTimeMillis() - startMs}")
            throw e
        } catch (e: Throwable) {
            val elapsedMs = System.currentTimeMillis() - startMs
            val friendly = classifyAiError(e, currentModel, elapsedMs)
            Log.e(
                TAG,
                "[XRAY_ERROR] studyId=$studyId model=$currentModel elapsedMs=$elapsedMs type=${e.javaClass.simpleName} raw=${e.message} formatted=$friendly",
                e
            )
            Result.failure(IllegalStateException(friendly, e))
        }
    }

    private fun verifyFirebaseConfigured() {
        val initialized = try {
            FirebaseApp.getInstance()
            true
        } catch (_: Throwable) {
            false
        }
        if (!initialized) {
            Log.e(TAG, "[XRAY_CONFIG_ERROR] FirebaseApp.getInstance() failed; Firebase is not initialized.")
            throw IllegalStateException("Missing Firebase configuration: FirebaseApp is not initialized.")
        }
    }

    private suspend fun executePrimaryWithSingleFastFallback(
        requestContent: Content,
        startMs: Long,
        onModelAttempt: (String) -> Unit
    ): Pair<GenerateContentResponse, String> {
        // Attempt 1: Primary lightweight model with strict 4s timeout
        onModelAttempt(PRIMARY_XRAY_MODEL)
        val primaryStartMs = System.currentTimeMillis()
        Log.i(TAG, "[XRAY_PRIMARY_ATTEMPT] model=$PRIMARY_XRAY_MODEL timeoutMs=$PRIMARY_XRAY_TIMEOUT_MS elapsedSinceStartMs=${primaryStartMs - startMs}")

        val primaryFailure: Throwable = try {
            val response = withTimeout(PRIMARY_XRAY_TIMEOUT_MS) {
                primaryXrayModel.generateContent(requestContent)
            }
            Log.i(TAG, "[XRAY_PRIMARY_OK] model=$PRIMARY_XRAY_MODEL durationMs=${System.currentTimeMillis() - primaryStartMs}")
            return response to PRIMARY_XRAY_MODEL
        } catch (e: TimeoutCancellationException) {
            Log.w(TAG, "[XRAY_PRIMARY_TIMEOUT] model=$PRIMARY_XRAY_MODEL timed out after ${System.currentTimeMillis() - primaryStartMs}ms; falling back to $FALLBACK_XRAY_MODEL")
            e
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            val attemptMs = System.currentTimeMillis() - primaryStartMs
            val shouldFallback = shouldFallbackToSecondary(e)
            Log.w(
                TAG,
                "[XRAY_PRIMARY_FAIL] model=$PRIMARY_XRAY_MODEL durationMs=$attemptMs shouldFallback=$shouldFallback error=${e.javaClass.simpleName}: ${e.message}"
            )
            if (!shouldFallback) throw e
            e
        }

        // Attempt 2: Single fast fallback model with strict 2s timeout (total ceiling <= 6s)
        onModelAttempt(FALLBACK_XRAY_MODEL)
        val fallbackStartMs = System.currentTimeMillis()
        Log.i(TAG, "[XRAY_FALLBACK_ATTEMPT] model=$FALLBACK_XRAY_MODEL timeoutMs=$FALLBACK_XRAY_TIMEOUT_MS elapsedSinceStartMs=${fallbackStartMs - startMs}")
        return try {
            val response = withTimeout(FALLBACK_XRAY_TIMEOUT_MS) {
                fallbackXrayModel.generateContent(requestContent)
            }
            Log.i(TAG, "[XRAY_FALLBACK_OK] model=$FALLBACK_XRAY_MODEL durationMs=${System.currentTimeMillis() - fallbackStartMs}")
            response to FALLBACK_XRAY_MODEL
        } catch (e: TimeoutCancellationException) {
            Log.e(
                TAG,
                "[XRAY_FALLBACK_TIMEOUT] model=$FALLBACK_XRAY_MODEL timed out after ${System.currentTimeMillis() - fallbackStartMs}ms (primary error: ${primaryFailure.message})"
            )
            throw e
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            Log.e(
                TAG,
                "[XRAY_FALLBACK_FAIL] model=$FALLBACK_XRAY_MODEL durationMs=${System.currentTimeMillis() - fallbackStartMs} error=${e.javaClass.simpleName}: ${e.message} (primary error: ${primaryFailure.message})"
            )
            throw e
        }
    }

    private fun shouldFallbackToSecondary(error: Throwable): Boolean {
        val msg = error.message.orEmpty().lowercase()
        // Never mask missing Firebase/AppCheck auth errors by retrying blindly
        val isAuthOrConfigError = msg.contains("firebaseapp") ||
            msg.contains("app check") ||
            msg.contains("appcheck") ||
            msg.contains("api key") ||
            msg.contains("401") ||
            msg.contains("403")
        if (isAuthOrConfigError) return false

        return msg.contains("high demand") ||
            msg.contains("overload") ||
            msg.contains("busy") ||
            msg.contains("resource_exhausted") ||
            msg.contains("quota") ||
            msg.contains("rate") ||
            msg.contains("429") ||
            msg.contains("500") ||
            msg.contains("502") ||
            msg.contains("503") ||
            msg.contains("504") ||
            msg.contains("unavailable") ||
            msg.contains("not found") ||
            msg.contains("unsupported") ||
            msg.contains("404") ||
            msg.contains("400") ||
            error is IOException
    }

    private fun classifyAiError(error: Throwable, modelName: String, elapsedMs: Long): String {
        val raw = error.message?.trim().orEmpty()
        val lower = raw.lowercase()
        return when {
            error is TimeoutCancellationException || lower.contains("timed out") -> {
                "High demand / timeout after ${String.format("%.1f", elapsedMs / 1000.0)}s ($modelName). Please tap Retry analysis."
            }
            lower.contains("firebaseapp") || lower.contains("missing firebase") || lower.contains("google-services") -> {
                "Missing Firebase configuration: $raw"
            }
            lower.contains("app check") || lower.contains("appcheck") || lower.contains("api key") ||
                lower.contains("unauthenticated") || lower.contains("permission") ||
                lower.contains("401") || lower.contains("403") -> {
                "Firebase / API auth error ($modelName): ${raw.ifBlank { error.javaClass.simpleName }}"
            }
            lower.contains("quota") || lower.contains("resource_exhausted") || lower.contains("429") ||
                lower.contains("503") || lower.contains("high demand") || lower.contains("overload") -> {
                "Model experiencing high demand ($modelName): ${raw.ifBlank { "Service busy" }}"
            }
            lower.contains("not found") || lower.contains("404") || lower.contains("unsupported") || lower.contains("400") -> {
                "Model error ($modelName): ${raw.ifBlank { error.javaClass.simpleName }}"
            }
            error is IOException || lower.contains("unable to resolve host") || lower.contains("failed to connect") ||
                lower.contains("network") || lower.contains("socket") || lower.contains("offline") -> {
                "Network error reaching Gemini ($modelName): ${raw.ifBlank { error.javaClass.simpleName }}"
            }
            else -> {
                "AI analysis failed ($modelName): ${raw.ifBlank { error.javaClass.simpleName }}"
            }
        }
    }

    override fun streamChatMessage(
        role: ChatRole,
        history: List<ChatMessage>,
        userPrompt: String,
        studyContext: String?,
        language: AppLanguage
    ): Flow<ChatStreamEvent> = flow {
        val model = chatModels[role to language]
            ?: throw IllegalStateException("Chat model unavailable for ${role.modelName}")

        val sdkHistory: List<Content> = history
            .filter { !it.isStreaming && it.text.isNotBlank() }
            .takeLast(16)
            .map { msg ->
                content(if (msg.isUser) "user" else "model") {
                    text(msg.text)
                }
            }

        val chat = model.startChat(history = sdkHistory)
        val composedPrompt = if (!studyContext.isNullOrBlank()) {
            "[Active Study Context]\n$studyContext\n\n[Clinician Question]\n$userPrompt"
        } else {
            userPrompt
        }

        val accumulated = StringBuilder()
        var latestGrounding: GroundingInfo? = null

        withTimeout(AI_CHAT_TIMEOUT_MS) {
            chat.sendMessageStream(composedPrompt).collect { chunk ->
                chunk.text?.let { accumulated.append(it) }
                extractGroundingInfo(chunk)?.let { info ->
                    latestGrounding = mergeGrounding(latestGrounding, info)
                }
                emit(ChatStreamEvent.Chunk(accumulated.toString(), latestGrounding))
            }
        }

        val finalText = accumulated.toString().trim()
        if (finalText.isBlank()) {
            throw IllegalStateException("Gemini returned an empty response.")
        }
        emit(ChatStreamEvent.Completed(finalText, latestGrounding))
    }

    override suspend fun lookupClinicalGuidelines(
        finding: String,
        language: AppLanguage
    ): Result<GroundedGuidelineResult> {
        return try {
            val prompt = if (language == AppLanguage.AR) {
                "ابحث عن أحدث الإرشادات السريرية ومعايير الفرز ومتابعة التصوير الشعاعي لحالة: $finding في أشعة الصدر. قدّم نقاطًا واضحة وموجزة للأطباء."
            } else {
                "Search for the latest peer-reviewed clinical triage and follow-up imaging guidelines for chest X-ray finding: $finding. Provide concise bullet points for clinicians."
            }

            val response = withTimeout(AI_CHAT_TIMEOUT_MS) {
                guidelineSearchModel.generateContent(prompt)
            }
            val text = response.text?.trim()
                ?: return Result.failure(IllegalStateException("Gemini returned an empty guideline response."))
            val grounding = extractGroundingInfo(response) ?: GroundingInfo()
            Result.success(
                GroundedGuidelineResult(
                    finding = finding,
                    summaryText = text,
                    grounding = grounding
                )
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Clinical guideline search timed out", e)
            Result.failure(IllegalStateException("Google Search guideline lookup timed out after 60 seconds."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Clinical guideline lookup failed", e)
            Result.failure(e)
        }
    }

    private fun parseAnalysisJson(
        rawText: String,
        modelName: String,
        language: AppLanguage
    ): SavedAnalysis {
        val json = try {
            JSONObject(rawText.trim())
        } catch (e: Exception) {
            Log.e(TAG, "[XRAY_JSON_PARSE_ERROR] model=$modelName raw=${rawText.take(300)}", e)
            throw IllegalStateException("Gemini ($modelName) returned invalid JSON: ${e.message}", e)
        }
        val priority = when (json.optString("priority", "Low").lowercase()) {
            "high" -> "High"
            "medium" -> "Medium"
            else -> "Low"
        }
        val finding = json.optString("primary_finding")
            .ifBlank { json.optString("finding", "Observation") }
            .ifBlank { "Observation" }
        val confidence = if (json.has("confidence")) {
            json.optInt("confidence", 50)
        } else {
            json.optInt("score", 50)
        }.coerceIn(0, 100)
        val shortSummary = json.optString("short_summary")
            .ifBlank { json.optString("summary", "") }
            .trim()

        val regionObj = json.optJSONObject("region") ?: json.optJSONObject("suspectedRegion")
        val regions = if (regionObj != null) {
            val w = regionObj.optDouble("width", 0.0).toFloat()
            val h = regionObj.optDouble("height", 0.0).toFloat()
            if (w > 0f && h > 0f) {
                listOf(
                    SuspiciousRegion(
                        label = regionObj.optString("label", finding),
                        location = regionObj.optString("location", "Lung field"),
                        x = regionObj.optDouble("x", 0.0).toFloat(),
                        y = regionObj.optDouble("y", 0.0).toFloat(),
                        width = w,
                        height = h
                    )
                )
            } else emptyList()
        } else {
            emptyList()
        }

        val limitations = if (language == AppLanguage.AR) {
            "فحص أولي سريع بالذكاء الاصطناعي؛ التشخيص النهائي قرار الطبيب المختص."
        } else {
            "Fast AI triage pre-screening only. Final diagnosis requires radiologist review."
        }

        return SavedAnalysis(
            summary = shortSummary,
            report = shortSummary,
            priority = priority,
            finding = finding,
            findings = listOf(FindingScore(finding, confidence)),
            regions = regions,
            limitations = limitations,
            provider = "Gemini · Firebase AI",
            model = modelName,
            score = confidence,
            isSamplePlaceholder = false
        )
    }

    private fun extractGroundingInfo(response: GenerateContentResponse): GroundingInfo? {
        val meta = response.candidates.firstOrNull()?.groundingMetadata ?: return null
        val queries = meta.webSearchQueries
        val sources = meta.groundingChunks.mapNotNull { chunk ->
            chunk.web?.let { web ->
                val uri = web.uri ?: return@let null
                GroundingSource(
                    title = web.title ?: web.domain ?: uri,
                    uri = uri,
                    domain = web.domain ?: ""
                )
            }
        }
        val entryHtml = meta.searchEntryPoint?.renderedContent
        if (queries.isEmpty() && sources.isEmpty() && entryHtml.isNullOrBlank()) return null
        return GroundingInfo(
            webSearchQueries = queries,
            sources = sources,
            searchEntryPointHtml = entryHtml
        )
    }

    private fun mergeGrounding(existing: GroundingInfo?, incoming: GroundingInfo): GroundingInfo {
        if (existing == null) return incoming
        val mergedQueries = (existing.webSearchQueries + incoming.webSearchQueries).distinct()
        val mergedSources = (existing.sources + incoming.sources).distinctBy { it.uri }
        val html = incoming.searchEntryPointHtml ?: existing.searchEntryPointHtml
        return GroundingInfo(
            webSearchQueries = mergedQueries,
            sources = mergedSources,
            searchEntryPointHtml = html
        )
    }

    private data class EncodedJpeg(
        val bytes: ByteArray,
        val originalBytes: Long,
        val width: Int,
        val height: Int
    )

    private fun encodeResizedJpegBytes(path: String): EncodedJpeg? {
        val file = File(path)
        if (!file.exists()) {
            Log.e(TAG, "[XRAY_IMAGE_MISSING] File does not exist: $path")
            return null
        }
        val originalBytes = file.length()

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            Log.e(TAG, "[XRAY_IMAGE_DECODE_FAIL] Invalid bounds for $path")
            return null
        }

        var sampleSize = 1
        while (
            bounds.outWidth / sampleSize > XRAY_MAX_DIMENSION_PX * 2 ||
            bounds.outHeight / sampleSize > XRAY_MAX_DIMENSION_PX * 2
        ) {
            sampleSize *= 2
        }

        val opts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val decoded = BitmapFactory.decodeFile(path, opts) ?: return null
        val largest = max(decoded.width, decoded.height)
        val scaled = if (largest > XRAY_MAX_DIMENSION_PX) {
            val ratio = XRAY_MAX_DIMENSION_PX.toFloat() / largest.toFloat()
            val targetW = (decoded.width * ratio).roundToInt().coerceAtLeast(1)
            val targetH = (decoded.height * ratio).roundToInt().coerceAtLeast(1)
            Bitmap.createScaledBitmap(decoded, targetW, targetH, true).also {
                if (it !== decoded) decoded.recycle()
            }
        } else {
            decoded
        }

        val outW = scaled.width
        val outH = scaled.height
        return try {
            val bytes = ByteArrayOutputStream().use { out ->
                scaled.compress(Bitmap.CompressFormat.JPEG, XRAY_JPEG_QUALITY, out)
                out.toByteArray()
            }
            EncodedJpeg(
                bytes = bytes,
                originalBytes = originalBytes,
                width = outW,
                height = outH
            )
        } finally {
            scaled.recycle()
        }
    }
}
