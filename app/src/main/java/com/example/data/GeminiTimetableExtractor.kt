package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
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
        - Map Monday=1, Tuesday=2, Wednesday=3, Thursday=4, Friday=5, Saturday=6. Ignore Break and Lunch columns.
        - Convert all times to 24-hour HH:mm format (e.g., 9:00 -> 09:00, 1:55 -> 13:55, 2:00 PM -> 14:00). Note that afternoon slots written as 01:00–05:00 in college timetables are PM (13:00–17:00).
        - Read the SUBJECT/LAB LEGEND table at the bottom (if present) to expand abbreviations (e.g., ECA, CS, CPA, LDIC, DDHDL-II) into full subject names and faculty names.
        - If a cell has split batches (e.g., "PCB Lab B1/LDIC Lab B2"), keep the combined label clearly or include the lab code, and mark periodType = "Lab" and isMergedLab = true if it spans 2+ consecutive slots.
        - Read the default classroom/room number from the header (e.g., "Room No.: 221 MB") and apply it to theory periods unless another room/lab room is listed in the legend.
        - CRITICAL: Detect merged cells spanning 2 or 3 consecutive hours (especially Lab/Practical sessions) as ONE single entry with the full startTime to endTime span and set isMergedLab = true and periodType = "Lab".
        - Keep subject codes concise, uppercase, and consistent across repeated occurrences of the same course.
    """.trimIndent()

    companion object {
        fun isFirebaseReady(context: Context): Boolean {
            if (FirebaseApp.getApps(context).isNotEmpty()) return true
            return runCatching { FirebaseApp.initializeApp(context) != null }.getOrDefault(false) &&
                FirebaseApp.getApps(context).isNotEmpty()
        }

        fun currentFirebaseProjectId(context: Context): String {
            return runCatching {
                FirebaseApp.getApps(context).firstOrNull()?.options?.projectId.orEmpty()
            }.getOrDefault("")
        }

        /**
         * Parses a standard google-services.json file and initializes the default FirebaseApp
         * at runtime on APKs built without bundling google-services.json.
         */
        fun initializeFromGoogleServicesJson(context: Context, rawJson: String): Result<String> = runCatching {
            val root = JSONObject(rawJson.trim())
            val projectInfo = root.optJSONObject("project_info")
                ?: error("Missing project_info in google-services.json.")
            val projectId = projectInfo.optString("project_id").trim()
            val projectNumber = projectInfo.optString("project_number").trim()
            val storageBucket = projectInfo.optString("storage_bucket").trim()
            val clients = root.optJSONArray("client")
                ?: error("Missing client array in google-services.json.")
            if (clients.length() == 0) error("No Android client entry found in google-services.json.")

            val targetPkg = context.packageName
            var selected = clients.optJSONObject(0)
            for (i in 0 until clients.length()) {
                val c = clients.optJSONObject(i) ?: continue
                val pkg = c.optJSONObject("client_info")
                    ?.optJSONObject("android_client_info")
                    ?.optString("package_name")
                    .orEmpty()
                if (pkg == targetPkg) {
                    selected = c
                    break
                }
            }
            val appId = selected?.optJSONObject("client_info")?.optString("mobilesdk_app_id")?.trim().orEmpty()
            val apiKey = selected?.optJSONArray("api_key")?.optJSONObject(0)?.optString("current_key")?.trim().orEmpty()

            if (projectId.isBlank() || appId.isBlank() || apiKey.isBlank()) {
                error("google-services.json is missing project_id, mobilesdk_app_id, or api_key.")
            }

            if (FirebaseApp.getApps(context).isEmpty()) {
                val options = FirebaseOptions.Builder()
                    .setProjectId(projectId)
                    .setApplicationId(appId)
                    .setApiKey(apiKey)
                    .apply {
                        if (projectNumber.isNotBlank()) setGcmSenderId(projectNumber)
                        if (storageBucket.isNotBlank()) setStorageBucket(storageBucket)
                    }
                    .build()
                FirebaseApp.initializeApp(context, options)
            }
            projectId
        }
    }

    suspend fun extractTimetable(
        context: Context,
        file: UploadedTimetableFile,
    ): ExtractionOutput = withContext(Dispatchers.IO) {
        if (!isFirebaseReady(context)) {
            error(
                "Firebase AI isn't initialized in this APK yet. " +
                    "Import google-services.json below, or use the Manual Editor / Batch Share code."
            )
        }
        val uri = Uri.parse(file.uriString)
        val inputContent = try {
            if (file.isPdf) {
                val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                    ?: error("Could not open the selected PDF file. Please pick it again.")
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
        } catch (e: SecurityException) {
            error("Android revoked access to this file. Tap Swap and pick the timetable again.")
        }

        val (jsonString, modelName) = try {
            runWithFallback { model, name ->
                val buffer = StringBuilder()
                model.generateContentStream(inputContent).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        buffer.append(delta)
                    }
                }
                buffer.toString() to name
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            error(friendlyExtractionError(e))
        }

        if (jsonString.isBlank()) {
            error("Gemini returned an empty response. Try a clearer image or edit manually.")
        }

        parseExtractionJson(jsonString, modelName)
    }

    private fun friendlyExtractionError(e: Exception): String {
        val raw = e.message.orEmpty()
        val lower = raw.lowercase()
        return when {
            "app check" in lower || "403" in lower || "attestation" in lower ->
                "Firebase App Check rejected this sideloaded debug APK. Run AI Upload in the AI Studio preview and transfer via Batch Share code, or enter periods beside your preview below."
            "401" in lower || "api key" in lower || "permission" in lower ->
                "Firebase AI access was denied. Re-import a valid google-services.json or use the Manual Editor beside your file."
            "unknownhost" in lower || "unable to resolve host" in lower || "network" in lower ->
                "No internet connection. Connect to Wi-Fi/5G and tap Retry AI, or enter periods manually."
            "quota" in lower || "429" in lower || "resource_exhausted" in lower ->
                "AI service is temporarily busy. Wait a few seconds and tap Retry AI."
            raw.isNotBlank() -> raw
            else -> "Extraction failed. Keep the uploaded timetable open alongside the manual editor."
        }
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
        val cleaned = rawJson.trim()
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()
        val jsonPayload = if (cleaned.startsWith("{")) cleaned else {
            val startIdx = cleaned.indexOf('{')
            val endIdx = cleaned.lastIndexOf('}')
            if (startIdx >= 0 && endIdx > startIdx) cleaned.substring(startIdx, endIdx + 1) else cleaned
        }
        val root = runCatching { JSONObject(jsonPayload) }
            .getOrElse { error("Could not parse AI output cleanly. Tap Retry AI or add periods manually.") }
        val summary = root.optString("summaryNote", "Extracted periods ready for review.")
        val arr = root.optJSONArray("periods") ?: error("No periods array returned in JSON.")
        val drafts = buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val day = obj.optInt("dayOfWeek", 1).coerceIn(1, 6)
                val start = normalizeTime(obj.optString("startTime", "09:00"), "09:00")
                val end = normalizeTime(obj.optString("endTime", "09:55"), "09:55")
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
        return ExtractionOutput(
            drafts = drafts.sortedWith(compareBy({ it.dayOfWeek }, { it.startTime })),
            summaryNote = summary,
            modelUsed = modelUsed,
        )
    }

    private fun normalizeTime(raw: String, fallback: String): String {
        val t = raw.trim().uppercase()
        if (t.isBlank()) return fallback
        val amPmMatch = Regex("^(\\d{1,2}):(\\d{2})\\s*(AM|PM)$").matchEntire(t)
        if (amPmMatch != null) {
            var h = amPmMatch.groupValues[1].toIntOrNull() ?: return fallback
            val m = amPmMatch.groupValues[2].toIntOrNull() ?: return fallback
            val suffix = amPmMatch.groupValues[3]
            if (suffix == "PM" && h < 12) h += 12
            if (suffix == "AM" && h == 12) h = 0
            return "%02d:%02d".format(h.coerceIn(0, 23), m.coerceIn(0, 59))
        }
        val plainMatch = Regex("^(\\d{1,2}):(\\d{2})$").matchEntire(t)
        if (plainMatch != null) {
            val h = plainMatch.groupValues[1].toIntOrNull() ?: return fallback
            val m = plainMatch.groupValues[2].toIntOrNull() ?: return fallback
            return "%02d:%02d".format(h.coerceIn(0, 23), m.coerceIn(0, 59))
        }
        return fallback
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
