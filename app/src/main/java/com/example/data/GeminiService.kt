package com.example.data

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class GeminiInlineData(
    @Json(name = "mimeType") val mimeType: String,
    @Json(name = "data") val data: String
)

@JsonClass(generateAdapter = true)
data class GeminiPart(
    @Json(name = "text") val text: String? = null,
    @Json(name = "inlineData") val inlineData: GeminiInlineData? = null
)

@JsonClass(generateAdapter = true)
data class GeminiContent(
    @Json(name = "parts") val parts: List<GeminiPart>
)

@JsonClass(generateAdapter = true)
data class GeminiGenerateRequest(
    @Json(name = "contents") val contents: List<GeminiContent>,
    @Json(name = "generationConfig") val generationConfig: GeminiGenerationConfig? = null,
    @Json(name = "systemInstruction") val systemInstruction: GeminiContent? = null
)

@JsonClass(generateAdapter = true)
data class GeminiResponseFormat(
    @Json(name = "mimeType") val mimeType: String
)

@JsonClass(generateAdapter = true)
data class GeminiGenerationConfig(
    @Json(name = "responseMimeType") val responseMimeType: String? = null,
    @Json(name = "temperature") val temperature: Double? = null
)

@JsonClass(generateAdapter = true)
data class GeminiCandidate(
    @Json(name = "content") val content: GeminiContent
)

@JsonClass(generateAdapter = true)
data class GeminiGenerateResponse(
    @Json(name = "candidates") val candidates: List<GeminiCandidate>? = null
)

// The target parsed output model from AI prediction
@JsonClass(generateAdapter = true)
data class AnimalAnalysisResult(
    val animalType: String, // Kedi, Köpek, Kuş, Diğer
    val condition: String, // Yaralı, Enfeksiyon, Halsiz, Sağlıklı, Diğer
    val confidence: Double,
    val analysisText: String
)

interface GeminiApiService {
    @POST("v1beta/models/gemini-3.5-flash:generateContent")
    suspend fun generateContent(
        @Query("key") apiKey: String,
        @Body request: GeminiGenerateRequest
    ): GeminiGenerateResponse
}

object RetrofitClient {
    private const val BASE_URL = "https://generativelanguage.googleapis.com/"

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    val service: GeminiApiService by lazy {
        val retrofit = Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
        retrofit.create(GeminiApiService::class.java)
    }

    // Helper parser for output JSON
    fun parseAnalysisResult(jsonStr: String): AnimalAnalysisResult {
        return try {
            val trimmed = jsonStr.trim()
            val cleaner = if (trimmed.startsWith("```json")) {
                trimmed.substringAfter("```json").substringBeforeLast("```").trim()
            } else if (trimmed.startsWith("```")) {
                trimmed.substringAfter("```").substringBeforeLast("```").trim()
            } else {
                trimmed
            }
            
            val adapter = moshi.adapter(AnimalAnalysisResult::class.java)
            adapter.fromJson(cleaner) ?: fallbackResult(cleaner)
        } catch (e: Exception) {
            fallbackResult(jsonStr)
        }
    }

    private fun fallbackResult(text: String): AnimalAnalysisResult {
        // Simple heuristic extraction from plain text if parsing has issues
        val animalStr = when {
            text.contains("kedi", ignoreCase = true) -> "Kedi"
            text.contains("köpek", ignoreCase = true) -> "Köpek"
            text.contains("kuş", ignoreCase = true) -> "Kuş"
            else -> "Diğer"
        }
        val conditionStr = when {
            text.contains("yaral", ignoreCase = true) -> "Yaralı"
            text.contains("enfeksiyon", ignoreCase = true) -> "Enfeksiyon"
            text.contains("halsiz", ignoreCase = true) -> "Halsiz"
            text.contains("sağlıklı", ignoreCase = true) -> "Sağlıklı"
            else -> "Diğer"
        }
        return AnimalAnalysisResult(
            animalType = animalStr,
            condition = conditionStr,
            confidence = 0.85,
            analysisText = text.take(200)
        )
    }
}
