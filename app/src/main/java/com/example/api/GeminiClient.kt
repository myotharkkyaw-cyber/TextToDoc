package com.example.api

import android.graphics.Bitmap
import android.util.Base64
import android.util.Log
import com.example.BuildConfig
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.ByteArrayOutputStream
import java.util.concurrent.TimeUnit

private const val TAG = "GeminiClient"

@JsonClass(generateAdapter = true)
data class InlineData(
    val mimeType: String,
    val data: String
)

@JsonClass(generateAdapter = true)
data class Part(
    val text: String? = null,
    val inlineData: InlineData? = null
)

@JsonClass(generateAdapter = true)
data class Content(
    val parts: List<Part>
)

@JsonClass(generateAdapter = true)
data class GenerateContentRequest(
    val contents: List<Content>
)

object GeminiClient {
    private const val BASE_URL = "https://generativelanguage.googleapis.com/"
    
    private val client = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    private val moshi = Moshi.Builder()
        .add(KotlinJsonAdapterFactory())
        .build()

    private val requestAdapter = moshi.adapter(GenerateContentRequest::class.java)

    /**
     * Transcribes and structures handwritten/printed documentation using Gemini.
     */
    suspend fun transcribeAndStructure(
        bitmap: Bitmap,
        documentStyle: String
    ): Result<String> = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
            return@withContext Result.failure(
                Exception("API Key is missing. Please add your GEMINI_API_KEY in the Secrets panel in AI Studio.")
            )
        }

        try {
            // Compress and encode image to Base64
            val base64Image = bitmap.toBase64()
            
            val prompt = """
                You are a professional document transcription, formatting, and optical character recognition (OCR) expert.
                Your job is to carefully read the provided image containing handwritten or printed text, and transform it into a highly polished, professionally structured document tailored to the template style: '$documentStyle'.
                
                Follow these strict guidelines:
                1. Carefully transcribe ALL readable text from the image. Do not omit any lines, data points, or names.
                2. Structure the output beautifully according to the style '$documentStyle' (e.g. use proper headers, clean spacing, paragraphs, bullet lists, or tables).
                3. Use standard elegant Markdown format (using # for main titles, ## for sections, * or - for lists, **bolding** for keys/actions, etc.).
                4. For table data, use proper Markdown table styling (| Header | Header |).
                5. Do not include any meta chat, preambles ("Here is your transcription:"), conversational fillers ("I hope this helps!"), or markdown code blocks (such as ```markdown ... ```) around your output.
                6. Deliver ONLY the raw text and structure of the document itself.
            """.trimIndent()

            val requestObj = GenerateContentRequest(
                contents = listOf(
                    Content(
                        parts = listOf(
                            Part(text = prompt),
                            Part(inlineData = InlineData(mimeType = "image/jpeg", data = base64Image))
                        )
                    )
                )
            )

            val jsonBody = requestAdapter.toJson(requestObj)
            val requestBody = jsonBody.toRequestBody("application/json".toMediaType())

            val modelName = "gemini-3.5-flash"
            val request = Request.Builder()
                .url("${BASE_URL}v1beta/models/$modelName:generateContent?key=$apiKey")
                .post(requestBody)
                .build()

            Log.d(TAG, "Sending request to Gemini with model $modelName...")
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    val code = response.code
                    val message = response.body?.string() ?: ""
                    Log.e(TAG, "Request failed with code $code: $message")
                    return@withContext Result.failure(Exception("Gemini API Error ($code): $message"))
                }

                val responseBody = response.body?.string() ?: ""
                Log.d(TAG, "Raw response received. Size: ${responseBody.length}")
                
                val parsedText = extractTextFromResponse(responseBody)
                if (parsedText.isNullOrBlank()) {
                    return@withContext Result.failure(Exception("Failed to extract transcription text from response."))
                }
                
                Result.success(parsedText)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error performing transcription", e)
            Result.failure(e)
        }
    }

    private fun extractTextFromResponse(jsonResponse: String): String? {
        return try {
            // Resilient lookup of text content without deep nesting models breaking
            val mapAdapter = moshi.adapter(Map::class.java)
            val root = mapAdapter.fromJson(jsonResponse) ?: return null
            
            val candidates = root["candidates"] as? List<*> ?: return null
            val firstCandidate = candidates.firstOrNull() as? Map<*, *> ?: return null
            val content = firstCandidate["content"] as? Map<*, *> ?: return null
            val parts = content["parts"] as? List<*> ?: return null
            val firstPart = parts.firstOrNull() as? Map<*, *> ?: return null
            firstPart["text"] as? String
        } catch (e: Exception) {
            Log.e(TAG, "Failed to parse JSON response", e)
            null
        }
    }

    private fun Bitmap.toBase64(): String {
        val outputStream = ByteArrayOutputStream()
        // Save quality vs size
        compress(Bitmap.CompressFormat.JPEG, 85, outputStream)
        val imageBytes = outputStream.toByteArray()
        return Base64.encodeToString(imageBytes, Base64.NO_WRAP)
    }
}
