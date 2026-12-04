package com.thebugbusters.noriweatherapp.core.network

import okhttp3.Interceptor
import okhttp3.Response
import java.io.IOException

/**
 * Repete requisições GET que falham por rede ou com erro 5xx.
 * O requisito pede uma nova tentativa (seção 5, Resiliência), então o padrão é 1.
 */
class RetryInterceptor(private val maxRetries: Int = 1) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val canRetry = request.method == "GET"
        var attempt = 0
        while (true) {
            val response = try {
                chain.proceed(request)
            } catch (e: IOException) {
                if (!canRetry || attempt >= maxRetries || chain.call().isCanceled()) throw e
                attempt++
                continue
            }
            if (canRetry && response.code in 500..599 && attempt < maxRetries) {
                response.close()
                attempt++
                continue
            }
            return response
        }
    }
}
