package com.thebugbusters.noriweatherapp.ai.gemini

import com.thebugbusters.noriweatherapp.domain.repository.ApiKeyValidator
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request

/**
 * Testa a chave do Gemini pedindo os dados do modelo (`GET models/{model}`), que não gasta
 * cota de geração. A chave vai no header, como no [GeminiAssistant], nunca na URL.
 * 429 também conta como válida: a chave existe, só a cota acabou.
 */
class GeminiKeyValidator(
    private val client: OkHttpClient,
    private val model: String,
    private val ioDispatcher: CoroutineDispatcher,
    private val baseUrl: String = GeminiAssistant.BASE_URL,
    private val appHeaders: () -> Map<String, String> = { emptyMap() },
) : ApiKeyValidator {

    override suspend fun isValid(key: String): Boolean {
        if (key.isBlank()) return false
        val request = Request.Builder()
            .url("${baseUrl.trimEnd('/')}/models/$model")
            .header("x-goog-api-key", key.trim())
            .apply { appHeaders().forEach { (name, value) -> header(name, value) } }
            .get()
            .build()
        return withContext(ioDispatcher) {
            try {
                client.newCall(request).execute().use { it.isSuccessful || it.code == HTTP_TOO_MANY_REQUESTS }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                false
            }
        }
    }

    private companion object {
        const val HTTP_TOO_MANY_REQUESTS = 429
    }
}
