package com.example.data.remote

import com.example.data.local.SettingsRepository
import com.example.data.model.AssistantRequestDto
import com.example.data.model.AssistantResponseDto
import com.example.data.model.ErrorResponseDto
import com.example.data.model.ProviderStatusDto
import com.example.data.model.StatusResponseDto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.util.concurrent.TimeUnit

sealed class ApiResult<out T> {
    data class Success<T>(val data: T) : ApiResult<T>()
    data class Error(
        val messageBn: String,
        val httpCode: Int? = null,
        val providerStatuses: List<ProviderStatusDto> = emptyList(),
    ) : ApiResult<Nothing>()
}

class AssistantApiClient(
    private val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(35, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .build(),
    private val json: Json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    },
) {
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    suspend fun fetchStatus(baseUrl: String, clientToken: String): ApiResult<StatusResponseDto> =
        withContext(Dispatchers.IO) {
            val validation = SettingsRepository.validateBackendUrl(baseUrl)
            if (!validation.isValid) {
                return@withContext ApiResult.Error(validation.errorBn ?: "অবৈধ ব্যাকএন্ড URL।")
            }
            if (clientToken.isBlank()) {
                return@withContext ApiResult.Error("ক্লায়েন্ট অ্যাক্সেস টোকেন সেটিংসে যোগ করুন।")
            }

            val cleanUrl = baseUrl.trim().trimEnd('/')
            val request = Request.Builder()
                .url("$cleanUrl/v1/status?verify_live=true")
                .header("Authorization", "Bearer ${clientToken.trim()}")
                .header("X-Client-Version", "1.0")
                .get()
                .build()

            executeRequest(request) { body ->
                json.decodeFromString<StatusResponseDto>(body)
            }
        }

    suspend fun sendChat(
        baseUrl: String,
        clientToken: String,
        payload: AssistantRequestDto,
    ): ApiResult<AssistantResponseDto> = withContext(Dispatchers.IO) {
        val validation = SettingsRepository.validateBackendUrl(baseUrl)
        if (!validation.isValid) {
            return@withContext ApiResult.Error(validation.errorBn ?: "অবৈধ ব্যাকএন্ড URL।")
        }
        if (clientToken.isBlank()) {
            return@withContext ApiResult.Error("সার্ভারের সাথে কথা বলার আগে সেটিংস থেকে আপনার অ্যাক্সেস টোকেন দিন।")
        }

        val cleanUrl = baseUrl.trim().trimEnd('/')
        val bodyString = json.encodeToString(payload)
        val request = Request.Builder()
            .url("$cleanUrl/v1/assistant/chat")
            .header("Authorization", "Bearer ${clientToken.trim()}")
            .header("Content-Type", "application/json")
            .header("X-Client-Version", "1.0")
            .post(bodyString.toRequestBody(jsonMediaType))
            .build()

        executeRequest(request) { body ->
            json.decodeFromString<AssistantResponseDto>(body)
        }
    }

    private inline fun <T> executeRequest(
        request: Request,
        crossinline parser: (String) -> T,
    ): ApiResult<T> {
        return try {
            okHttpClient.newCall(request).execute().use { response ->
                val rawBody = response.body?.string().orEmpty()
                if (response.isSuccessful) {
                    val parsed = parser(rawBody)
                    ApiResult.Success(parsed)
                } else {
                    val errorDto = runCatching { json.decodeFromString<ErrorResponseDto>(rawBody) }.getOrNull()
                    val friendlyBn = when (response.code) {
                        401 -> "প্রমাণীকরণ ব্যর্থ হয়েছে। সেটিংসে সঠিক ক্লায়েন্ট অ্যাক্সেস টোকেন দিন।"
                        429 -> "অনেক দ্রুত অনুরোধ পাঠানো হয়েছে। কিছুক্ষণ অপেক্ষা করে আবার চেষ্টা করুন।"
                        503 -> errorDto?.detailBn
                            ?: "দুঃখিত, প্রাইমারি (OpenAI) ও ফলব্যাক (Gemini) এআই সেবা এই মুহূর্তে পাওয়া যাচ্ছে না।"
                        else -> errorDto?.detailBn
                            ?: "সার্ভার থেকে ত্রুটি এসেছে (কোড ${response.code})। আবার চেষ্টা করুন।"
                    }
                    ApiResult.Error(
                        messageBn = friendlyBn,
                        httpCode = response.code,
                        providerStatuses = errorDto?.providerStatuses ?: emptyList(),
                    )
                }
            }
        } catch (ioe: IOException) {
            ApiResult.Error("ব্যাকএন্ড সার্ভারের সাথে সংযোগ স্থাপন করা যায়নি। ইন্টারনেট বা সার্ভার URL পরীক্ষা করুন।")
        } catch (e: Exception) {
            ApiResult.Error("সার্ভারের উত্তর প্রক্রিয়া করতে সমস্যা হয়েছে: ${e.localizedMessage ?: "অজানা ত্রুটি"}")
        }
    }
}
