package com.example.api

import android.util.Log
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

object LyricsService {

    private const val TAG = "LyricsService"
    private const val BASE_URL = "https://generativelanguage.googleapis.com/v1beta/models/gemini-3.5-flash:generateContent"

    // High performance OkHttpClient with optimized 30s timeouts
    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    /**
     * Fetches and formats lyrics for a song title and artist using Gemini 3.5 Flash.
     * Always converts and returns clean, immersive line lyrics, preferably synchronized with clock times.
     */
    suspend fun fetchAndFormatLyrics(title: String, artist: String): Result<String> = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
            Log.e(TAG, "Gemini API key is not configured inside BuildConfig.")
            return@withContext Result.failure(Exception("Gemini API key is not configured in Secrets."))
        }

        val prompt = """
            Please find the accurate lyrics for the song "$title" by "$artist".
            Format them in clean synchronized LRC format where each line starts with a timeline tag like [mm:ss.xx] (e.g., [00:15.50] Lyric line).
            If exact timestamps are unknown, generate estimated timestamps spaced gracefully (about 4 to 8 seconds apart) representing realistic song progression to allow the lyrics to scroll and transition beautifully in a player.
            
            Strict constraint: Output ONLY the formatted lyrics lines. Do NOT write any introduction (e.g., "Here are the lyrics"), no track summaries, no conversational greetings, and no conversational chat.
        """.trimIndent()

        try {
            val requestBodyJson = JSONObject().apply {
                val contentsArray = JSONArray().apply {
                    put(JSONObject().apply {
                        put("parts", JSONArray().apply {
                            put(JSONObject().apply {
                                put("text", prompt)
                            })
                        })
                    })
                }
                put("contents", contentsArray)
                
                put("systemInstruction", JSONObject().apply {
                    put("parts", JSONArray().apply {
                        put(JSONObject().apply {
                            put("text", "You are a professional lyrical database. Output only raw, clock-synchronized LRC format text with no conversation or commentary.")
                        })
                    })
                })
            }

            val mediaType = "application/json; charset=utf-8".toMediaType()
            val requestBody = requestBodyJson.toString().toRequestBody(mediaType)
            
            val request = Request.Builder()
                .url("$BASE_URL?key=$apiKey")
                .post(requestBody)
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    val code = response.code
                    return@withContext Result.failure(Exception("Lyrics request failed with code $code"))
                }

                val responseStr = response.body?.string()
                if (responseStr.isNullOrEmpty()) {
                    return@withContext Result.failure(Exception("API returned empty lyrics content"))
                }

                val jsonResponse = JSONObject(responseStr)
                val candidates = jsonResponse.optJSONArray("candidates")
                if (candidates == null || candidates.length() == 0) {
                    return@withContext Result.failure(Exception("No lyric candidates returned from AI"))
                }

                val content = candidates.getJSONObject(0).optJSONObject("content")
                val parts = content?.optJSONArray("parts")
                if (parts == null || parts.length() == 0) {
                    return@withContext Result.failure(Exception("No text parts found in candidate"))
                }

                val lyricsText = parts.getJSONObject(0).optString("text", "").trim()
                if (lyricsText.isEmpty()) {
                    return@withContext Result.failure(Exception("Fetched lyrics are empty"))
                }

                return@withContext Result.success(lyricsText)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Lyrics retrieval encounter error", e)
            return@withContext Result.failure(e)
        }
    }
}
