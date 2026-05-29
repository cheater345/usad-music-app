package com.example.media

import android.util.Log
import com.example.BuildConfig
import com.example.data.entity.TrackEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

object GeminiHelper {
    private const val TAG = "GeminiHelper"
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    suspend fun getRecommendations(prompt: String): List<TrackEntity> = withContext(Dispatchers.IO) {
        val apiKey = try {
            BuildConfig.GEMINI_API_KEY
        } catch (e: Exception) {
            ""
        }

        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
            Log.d(TAG, "No Gemini API Key found. Returning simulated offline recommendation.")
            return@withContext getOfflineMockRecommendations(prompt)
        }

        val systemPrompt = """
            You are USAD AI Music DJ. The user has described their music mood or asked for songs: "$prompt".
            Generate a list of exactly 4 creative music tracks that match this mood.
            Express your answer strictly as a JSON array where each object contains:
            - "title": Track name
            - "artist": Artist name
            - "album": Album name
            - "genre": Genre of the song
            - "explanation": Why this fits
            Avoid any markdown wrapper. Return ONLY the JSON array.
        """.trimIndent()

        val jsonPayload = JSONObject().apply {
            put("contents", JSONArray().apply {
                put(JSONObject().apply {
                    put("parts", JSONArray().apply {
                        put(JSONObject().apply {
                            put("text", systemPrompt)
                        })
                    })
                })
            })
        }

        return@withContext try {
            val request = Request.Builder()
                .url("https://generativelanguage.googleapis.com/v1beta/models/gemini-3.5-flash:generateContent?key=$apiKey")
                .post(jsonPayload.toString().toRequestBody(jsonMediaType))
                .build()

            val response = client.newCall(request).execute()
            if (response.isSuccessful) {
                val bodyString = response.body?.string() ?: ""
                parseGeminiJson(bodyString, prompt)
            } else {
                Log.e(TAG, "Gemini API error code: ${response.code}")
                getOfflineMockRecommendations(prompt)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Gemini request failure: ${e.message}", e)
            getOfflineMockRecommendations(prompt)
        }
    }

    private fun parseGeminiJson(rawResponse: String, originalPrompt: String): List<TrackEntity> {
        try {
            val rootObj = JSONObject(rawResponse)
            val candidates = rootObj.getJSONArray("candidates")
            val firstCandidate = candidates.getJSONObject(0)
            val content = firstCandidate.getJSONObject("content")
            val parts = content.getJSONArray("parts")
            var text = parts.getJSONObject(0).getString("text").trim()

            // Strip markdown JSON styling if any
            if (text.startsWith("```json")) {
                text = text.substringAfter("```json").substringBeforeLast("```").trim()
            } else if (text.startsWith("```")) {
                text = text.substringAfter("```").substringBeforeLast("```").trim()
            }

            val jsonArray = JSONArray(text)
            val list = mutableListOf<TrackEntity>()

            for (i in 0 until minOf(jsonArray.length(), 4)) {
                val item = jsonArray.getJSONObject(i)
                val title = item.optString("title", "AI Vibe")
                val artist = item.optString("artist", "USAD AI Creator")
                val album = item.optString("album", "Infinite Synths")
                val genre = item.optString("genre", "Ambient")

                // Map to our high-quality soundhelix mp3 streams cyclically
                val streamUrlIdx = (i % 10) + 1
                val streamUrl = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-$streamUrlIdx.mp3"

                list.add(
                    TrackEntity(
                        id = "ai_${System.currentTimeMillis()}_$i",
                        title = title,
                        artist = "$artist ($genre)",
                        album = album,
                        durationMs = 280000 + (streamUrlIdx * 20000L), // simulated duration
                        audioUrl = streamUrl,
                        imageUrl = "https://picsum.photos/400/400?sig=${100 + i}",
                        isDownloaded = false,
                        localFilePath = null,
                        isFavorite = false
                    )
                )
            }
            return list
        } catch (e: Exception) {
            Log.e(TAG, "Failed parsing Gemini JSON model content. Fallback to Mock recommendations.", e)
            return getOfflineMockRecommendations(originalPrompt)
        }
    }

    private fun getOfflineMockRecommendations(prompt: String): List<TrackEntity> {
        // High quality offline fallback generator based on the query keyword
        val query = prompt.lowercase()
        val suffix = when {
            query.contains("lofi") || query.contains("chill") || query.contains("sad") -> "Lofi Rest"
            query.contains("workout") || query.contains("fast") || query.contains("gym") -> "Neon Gym Power"
            query.contains("classic") || query.contains("study") -> "Baroque Piano Solitude"
            else -> "Dynamic Harmony"
        }

        return listOf(
            TrackEntity(
                id = "mock_ai_1",
                title = "Nebula Dreams ($suffix)",
                artist = "AI Soundscapes",
                album = "Cosmic Discovery",
                durationMs = 312000,
                audioUrl = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-5.mp3",
                imageUrl = "https://picsum.photos/400/400?sig=15",
                isDownloaded = false,
                localFilePath = null,
                isFavorite = false
            ),
            TrackEntity(
                id = "mock_ai_2",
                title = "Sunset Chaser ($suffix)",
                artist = "Retro Synth DJ",
                album = "Cyber Dreams",
                durationMs = 423000,
                audioUrl = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-2.mp3",
                imageUrl = "https://picsum.photos/400/400?sig=16",
                isDownloaded = false,
                localFilePath = null,
                isFavorite = false
            ),
            TrackEntity(
                id = "mock_ai_3",
                title = "Rainy Street Corner",
                artist = "Cafe Jazz Ensemble",
                album = "Tokyo Midnight Chills",
                durationMs = 344000,
                audioUrl = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-3.mp3",
                imageUrl = "https://picsum.photos/400/400?sig=17",
                isDownloaded = false,
                localFilePath = null,
                isFavorite = false
            ),
            TrackEntity(
                id = "mock_ai_4",
                title = "Acoustic Whispers",
                artist = "Serene Guitarist",
                album = "Solitary Woods",
                durationMs = 302000,
                audioUrl = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-4.mp3",
                imageUrl = "https://picsum.photos/400/400?sig=18",
                isDownloaded = false,
                localFilePath = null,
                isFavorite = false
            )
        )
    }
}
