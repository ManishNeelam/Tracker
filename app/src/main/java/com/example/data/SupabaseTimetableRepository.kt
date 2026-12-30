package com.example.data

import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/**
 * Lightweight PostgREST sync helper for Supabase when configured and authenticated.
 * Falls back silently to local DataStore when running in Demo/Local Mode.
 */
class SupabaseTimetableRepository(
    private val baseUrl: String = BuildConfig.SUPABASE_URL.trim().trimEnd('/'),
    private val anonKey: String = BuildConfig.SUPABASE_ANON_KEY.trim(),
) {
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    private val jsonType = "application/json; charset=utf-8".toMediaType()

    val isConfigured: Boolean
        get() = baseUrl.startsWith("https://") &&
            !baseUrl.contains("YOUR_SUPABASE") &&
            anonKey.length > 10 &&
            !anonKey.contains("YOUR_SUPABASE")

    suspend fun publishShareBundle(
        session: SupabaseSession,
        bundle: SharedTimetableBundle,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        if (!isConfigured) return@withContext Result.success(Unit)
        runCatching {
            val payload = JSONObject()
                .put("user_id", session.userId)
                .put("share_code", bundle.shareCode)
                .put("title", bundle.title)
                .put("section_label", bundle.sectionLabel)
                .put("semester_label", bundle.semesterLabel)
                .put("payload_json", serializeBundle(bundle))
                .toString()

            val request = Request.Builder()
                .url("$baseUrl/rest/v1/shared_timetables")
                .addHeader("apikey", anonKey)
                .addHeader("Authorization", "Bearer ${session.accessToken}")
                .addHeader("Content-Type", "application/json")
                .addHeader("Prefer", "resolution=merge-duplicates")
                .post(payload.toRequestBody(jsonType))
                .build()

            httpClient.newCall(request).execute().use { res ->
                if (!res.isSuccessful) {
                    val detail = res.body?.string().orEmpty().take(120)
                    val msg = if (res.code == 404 || "shared_timetables" in detail) {
                        "shared_timetables table not found. Run supabase/schema.sql in Supabase SQL Editor."
                    } else {
                        "Supabase sync failed (${res.code})."
                    }
                    error(msg)
                }
            }
        }
    }

    suspend fun fetchShareBundleResult(
        session: SupabaseSession?,
        code: String,
    ): Result<SharedTimetableBundle?> = withContext(Dispatchers.IO) {
        if (!isConfigured) {
            return@withContext Result.failure(IllegalStateException("Supabase isn't configured on this device."))
        }
        if (session == null) {
            return@withContext Result.failure(IllegalStateException("Sign in with Supabase to import codes from other devices."))
        }
        runCatching {
            val clean = code.trim().uppercase()
            val request = Request.Builder()
                .url("$baseUrl/rest/v1/shared_timetables?share_code=eq.$clean&select=*")
                .addHeader("apikey", anonKey)
                .addHeader("Authorization", "Bearer ${session.accessToken}")
                .get()
                .build()

            httpClient.newCall(request).execute().use { res ->
                val body = res.body?.string().orEmpty()
                if (!res.isSuccessful) {
                    val msg = if (res.code == 404 || "shared_timetables" in body) {
                        "shared_timetables table missing in Supabase. Run supabase/schema.sql in your SQL Editor."
                    } else if (res.code == 401) {
                        "Session expired. Sign out and sign back in to Supabase."
                    } else {
                        "Cloud lookup failed (${res.code})."
                    }
                    error(msg)
                }
                val arr = JSONArray(body)
                if (arr.length() == 0) return@use null
                val row = arr.getJSONObject(0)
                val payload = row.optJSONObject("payload_json") ?: return@use null
                deserializeBundle(payload, row.optString("share_code", clean))
            }
        }
    }

    suspend fun fetchShareBundle(
        session: SupabaseSession?,
        code: String,
    ): SharedTimetableBundle? = fetchShareBundleResult(session, code).getOrNull()

    private fun serializeBundle(b: SharedTimetableBundle): JSONObject {
        val subs = JSONArray()
        b.subjects.forEach { s ->
            subs.put(
                JSONObject()
                    .put("id", s.id)
                    .put("code", s.code)
                    .put("name", s.name)
                    .put("instructor", s.instructor)
                    .put("room", s.room)
                    .put("credits", s.credits)
                    .put("colorHex", colorToHex(s.color))
            )
        }
        val periods = JSONArray()
        b.periods.forEach { p ->
            periods.put(
                JSONObject()
                    .put("id", p.id)
                    .put("subjectId", p.subjectId)
                    .put("dayOfWeek", p.dayOfWeek)
                    .put("startTime", p.startTime)
                    .put("endTime", p.endTime)
                    .put("room", p.room)
                    .put("periodType", p.periodType)
                    .put("facultyOverride", p.facultyOverride)
            )
        }
        return JSONObject()
            .put("title", b.title)
            .put("sectionLabel", b.sectionLabel)
            .put("semesterLabel", b.semesterLabel)
            .put("createdByName", b.createdByName)
            .put("subjects", subs)
            .put("periods", periods)
    }

    private fun deserializeBundle(payload: JSONObject, shareCode: String): SharedTimetableBundle {
        val subsArr = payload.optJSONArray("subjects") ?: JSONArray()
        val subs = buildList {
            for (i in 0 until subsArr.length()) {
                val o = subsArr.getJSONObject(i)
                add(
                    SubjectItem(
                        id = o.getString("id"),
                        code = o.getString("code"),
                        name = o.getString("name"),
                        instructor = o.optString("instructor", ""),
                        room = o.optString("room", ""),
                        credits = o.optDouble("credits", 3.0),
                        color = hexToColor(o.optString("colorHex", "#2563EB")),
                        attended = 0,
                        total = 0,
                    )
                )
            }
        }
        val pArr = payload.optJSONArray("periods") ?: JSONArray()
        val periods = buildList {
            for (i in 0 until pArr.length()) {
                val o = pArr.getJSONObject(i)
                add(
                    ClassPeriodItem(
                        id = o.getString("id"),
                        subjectId = o.getString("subjectId"),
                        dayOfWeek = o.optInt("dayOfWeek", 1).coerceIn(1, 6),
                        startTime = o.optString("startTime", "09:00"),
                        endTime = o.optString("endTime", "09:55"),
                        room = o.optString("room", ""),
                        periodType = o.optString("periodType", "Lecture"),
                        facultyOverride = o.optString("facultyOverride", ""),
                    )
                )
            }
        }
        return SharedTimetableBundle(
            shareCode = shareCode,
            title = payload.optString("title", "Shared Batch Timetable"),
            sectionLabel = payload.optString("sectionLabel", shareCode),
            semesterLabel = payload.optString("semesterLabel", "Spring 2026"),
            createdByName = payload.optString("createdByName", "Classmate"),
            subjects = subs,
            periods = periods,
            isOwnGenerated = false,
        )
    }
}
