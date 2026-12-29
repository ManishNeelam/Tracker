package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.util.UUID

private const val TAG = "GeminiTimetable"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val MAX_INLINE_BYTES = 18 * 1024 * 1024 // < 20 MB limit

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

data class ExtractionOutput(
    val drafts: List<ExtractedPeriodDraft>,
    val summaryNote: String,
    val modelUsed: String,
)

class GeminiTimetableExtractor {

    private val periodItemSchema = Schema.obj(
        properties = mapOf(
            "dayOfWeek" to Schema.integer(
                description = "Weekday number: 1=Monday, 2=Tuesday, 3=Wednesday, 4=Thursday, 5=Friday, 6=Saturday"
            ),
            "startTime" to Schema.string(description = "Start time in 24-hour HH:mm format, e.g. 09:00 or 14:00"),
            "endTime" to Schema.string(description = "End time in 24-hour HH:mm format, e.g. 09:55 or 16:30"),
            "subjectCode" to Schema.string(description = "Short subject code, e.g. CS301 or EC451L. Infer cleanly if missing."),
            "subjectName" to Schema.string(description = "Full readable subject or lab name"),
            "facultyName" to Schema.string(description = "Instructor or faculty name if visible, else empty string"),
            "room" to Schema.string(description = "Classroom or lab room label if visible, else empty string"),
            "periodType" to Schema.enumeration(
                values = listOf("Lecture", "Lab", "Tutorial", "Seminar"),
                description = "Type of class session"
            ),
            "isMergedLab" to Schema.boolean(
                description = "True if this represents a merged 2-3 hour continuous lab/practical block"
            ),
        ),
        optionalProperties = listOf("facultyName", "room", "isMergedLab"),
    )

    private val timetableSchema = Schema.obj(
        properties = mapOf(
            "summaryNote" to Schema.string(
                description = "One-sentence summary noting total periods, days covered, and merged labs detected"
            ),
            "periods" to Schema.array(
                items = periodItemSchema,
                description = "All extracted class periods ordered Monday through Saturday"
            ),
        ),
    )

    private fun buildConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = timetableSchema
        maxOutputTokens = 8192
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = buildConfig(ThinkingLevel.LOW),
        )
    }

    private val fallbackModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = buildConfig(ThinkingLevel.MINIMAL),
        )
    }

    private val extractionPrompt = """
        Analyze this college timetable image or PDF carefully and extract EVERY class period for Monday through Saturday.
        Rules:
        - Map Monday=1, Tuesday=2, Wednesday=3, Thursday=4, Friday=5, Saturday=6. Ignore breaks/lunch.
        - Convert all times to 24-hour HH:mm format (e.g., 2:00 PM -> 14:00).
        - CRITICAL: Detect merged cells spanning 2 or 3 consecutive hours (especially Lab/Practical sessions) as ONE single entry with the full startTime to endTime span and set isMergedLab = true and periodType = "Lab".
        - Extract subjectCode, subjectName, facultyName, room, and periodType accurately. Use empty string if faculty or room is not shown.
        - Keep subject codes concise and consistent across repeated occurrences of the same course.
    """.trimIndent()

    suspend fun extractTimetable(
        context: Context,
        file: UploadedTimetableFile,
    ): ExtractionOutput = withContext(Dispatchers.IO) {
        if (com.google.firebase.FirebaseApp.getApps(context).isEmpty()) {
            runCatching { com.google.firebase.FirebaseApp.initializeApp(context) }
        }
        if (com.google.firebase.FirebaseApp.getApps(context).isEmpty()) {
            error(
                "Firebase AI isn't initialized in this APK (app/google-services.json missing in build). " +
                    "Use AI Upload inside the AI Studio preview, or add GOOGLE_SERVICES_JSON in GitHub Secrets and rebuild."
            )
        }
        val uri = Uri.parse(file.uriString)
        val inputContent = if (file.isPdf) {
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                ?: error("Could not open the selected PDF file.")
            if (bytes.isEmpty()) error("The selected PDF appears to be empty.")
            if (bytes.size > MAX_INLINE_BYTES) {
                error("PDF exceeds 18 MB limit. Please upload a smaller file or screenshot.")
            }
            content {
                inlineData(bytes, "application/pdf")
                text(extractionPrompt)
            }
        } else {
            val bitmap = decodeScaledBitmap(context, uri)
                ?: error("Could not decode the selected image. Try PNG or JPG.")
            content {
                image(bitmap)
                text(extractionPrompt)
            }
        }

        val (jsonString, modelName) = runWithFallback { model, name ->
            val buffer = StringBuilder()
            model.generateContentStream(inputContent).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString() to name
        }

        if (jsonString.isBlank()) {
            error("Gemini returned an empty response. Try a clearer image or edit manually.")
        }

        parseExtractionJson(jsonString, modelName)
    }

    private suspend fun <T> runWithFallback(
        block: suspend (GenerativeModel, String) -> T,
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) {
                block(primaryModel, "gemini-4-hydrogen")
            }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model transient error; falling back to gemini-3.5-flash-lite", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) {
            block(fallbackModel, "gemini-3.5-flash-lite")
        }
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private fun parseExtractionJson(rawJson: String, modelUsed: String): ExtractionOutput {
        val root = JSONObject(rawJson)
        val summary = root.optString("summaryNote", "Extracted periods ready for review.")
        val arr = root.optJSONArray("periods") ?: error("No periods array returned in JSON.")
        val drafts = buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val day = obj.optInt("dayOfWeek", 1).coerceIn(1, 6)
                val start = obj.optString("startTime", "09:00").ifBlank { "09:00" }
                val end = obj.optString("endTime", "09:55").ifBlank { "09:55" }
                val type = obj.optString("periodType", "Lecture")
                    .takeIf { it in listOf("Lecture", "Lab", "Tutorial", "Seminar") } ?: "Lecture"
                val merged = obj.optBoolean("isMergedLab", type.equals("Lab", ignoreCase = true))
                val name = obj.optString("subjectName", "Untitled Class").ifBlank { "Untitled Class" }
                val code = obj.optString("subjectCode", "").ifBlank {
                    name.split(" ").take(2).joinToString("") { it.take(2).uppercase() }.ifBlank { "SUB" }
                }
                add(
                    ExtractedPeriodDraft(
                        id = "draft_${UUID.randomUUID().toString().take(8)}",
                        dayOfWeek = day,
                        startTime = start,
                        endTime = end,
                        subjectCode = code.uppercase(),
                        subjectName = name,
                        facultyName = obj.optString("facultyName", ""),
                        room = obj.optString("room", ""),
                        periodType = type,
                        isMergedLab = merged,
                    )
                )
            }
        }
        if (drafts.isEmpty()) {
            error("No class periods were detected. Try a higher-contrast image or add them manually.")
        }
        return ExtractionOutput(drafts = drafts, summaryNote = summary, modelUsed = modelUsed)
    }

    private fun decodeScaledBitmap(context: Context, uri: Uri, maxDimension: Int = 1800): Bitmap? {
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, boundsOpts)
        }
        if (boundsOpts.outWidth <= 0 || boundsOpts.outHeight <= 0) return null
        var sampleSize = 1
        while (boundsOpts.outWidth / sampleSize > maxDimension || boundsOpts.outHeight / sampleSize > maxDimension) {
            sampleSize *= 2
        }
        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        return context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, decodeOpts)
        }
    }
}
