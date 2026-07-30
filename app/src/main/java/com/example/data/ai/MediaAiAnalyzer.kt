package com.example.data.ai

import com.example.BuildConfig
import com.squareup.moshi.Json
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

data class AiContentPart(@Json(name = "text") val text: String)

data class AiContent(@Json(name = "parts") val parts: List<AiContentPart>)

data class AiThinkingConfig(@Json(name = "thinkingLevel") val thinkingLevel: String = "high")

data class AiGenerationConfig(
    @Json(name = "temperature") val temperature: Float = 0.4f,
    @Json(name = "thinkingConfig") val thinkingConfig: AiThinkingConfig = AiThinkingConfig(thinkingLevel = "high")
)

data class AiGenerateRequest(
    @Json(name = "contents") val contents: List<AiContent>,
    @Json(name = "generationConfig") val generationConfig: AiGenerationConfig = AiGenerationConfig()
)

data class AiCandidatePart(@Json(name = "text") val text: String? = null)

data class AiCandidateContent(@Json(name = "parts") val parts: List<AiCandidatePart>? = null)

data class AiCandidate(@Json(name = "content") val content: AiCandidateContent? = null)

data class AiGenerateResponse(@Json(name = "candidates") val candidates: List<AiCandidate>? = null)

interface GeminiRestService {
    @POST("v1beta/models/gemini-3.1-pro-preview:generateContent")
    suspend fun generateWithThinking(
        @Query("key") apiKey: String,
        @Body request: AiGenerateRequest
    ): AiGenerateResponse
}

object MediaAiAnalyzer {

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    private val moshi = Moshi.Builder()
        .add(KotlinJsonAdapterFactory())
        .build()

    private val retrofit = Retrofit.Builder()
        .baseUrl("https://generativelanguage.googleapis.com/")
        .client(okHttpClient)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()

    private val apiService = retrofit.create(GeminiRestService::class.java)

    suspend fun analyzeMediaContextWithThinking(urlOrTitle: String, prompt: String): String = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
            return@withContext "Gemini API key is not configured in Secrets. Enter your GEMINI_API_KEY in Secrets panel to enable AI Thinking Mode."
        }

        val fullPrompt = """
            You are Muneer Media Assistant using high reasoning.
            Analyze this media URL/title: '$urlOrTitle'.
            User Request: '$prompt'.
            Provide a clear, high-level summary, key tags, content categorization, and copyright license advisory for authorized public usage.
        """.trimIndent()

        val request = AiGenerateRequest(
            contents = listOf(AiContent(parts = listOf(AiContentPart(text = fullPrompt)))),
            generationConfig = AiGenerationConfig(
                temperature = 0.2f,
                thinkingConfig = AiThinkingConfig(thinkingLevel = "high")
            )
        )

        try {
            val response = apiService.generateWithThinking(apiKey, request)
            val text = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
            text ?: "AI analysis completed with empty response."
        } catch (e: Exception) {
            "AI Reasoning Analysis Note: ${e.localizedMessage ?: "Unable to connect to Gemini API"}"
        }
    }
}
