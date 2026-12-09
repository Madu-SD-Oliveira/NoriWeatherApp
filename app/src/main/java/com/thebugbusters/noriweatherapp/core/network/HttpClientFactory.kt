package com.thebugbusters.noriweatherapp.core.network

import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit

/** Endereços da Open-Meteo (gratuita, sem chave). Atribuição obrigatória no app e no README. */
object OpenMeteo {
    const val FORECAST_BASE_URL = "https://api.open-meteo.com/v1/"
    const val AIR_QUALITY_BASE_URL = "https://air-quality-api.open-meteo.com/v1/"
    const val GEOCODING_BASE_URL = "https://geocoding-api.open-meteo.com/v1/"
}

/** Medições de estações (METAR) do Aviation Weather Center (domínio público, sem chave). */
object AviationWeather {
    const val BASE_URL = "https://aviationweather.gov/"
}

private const val NETWORK_TIMEOUT_SECONDS = 10L

/** JSON tolerante: campos novos ou ausentes na API não derrubam o app. */
val NetworkJson: Json = Json {
    ignoreUnknownKeys = true
    explicitNulls = false
    coerceInputValues = true
}

/**
 * Cliente HTTP do app: timeout de 10 s, uma nova tentativa e log só em debug.
 * Em release nada de rede é escrito no Logcat (seção 13).
 */
fun createOkHttpClient(enableLogging: Boolean): OkHttpClient =
    OkHttpClient.Builder()
        .connectTimeout(NETWORK_TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .readTimeout(NETWORK_TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .writeTimeout(NETWORK_TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .addInterceptor(RetryInterceptor())
        .apply {
            if (enableLogging) {
                addInterceptor(
                    HttpLoggingInterceptor().apply { level = HttpLoggingInterceptor.Level.BASIC },
                )
            }
        }
        .build()

fun createRetrofit(baseUrl: String, client: OkHttpClient, json: Json = NetworkJson): Retrofit =
    Retrofit.Builder()
        .baseUrl(baseUrl)
        .client(client)
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()
