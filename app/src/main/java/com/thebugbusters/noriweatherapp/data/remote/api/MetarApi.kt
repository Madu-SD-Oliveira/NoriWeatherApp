package com.thebugbusters.noriweatherapp.data.remote.api

import com.thebugbusters.noriweatherapp.data.remote.dto.MetarDto
import retrofit2.http.GET
import retrofit2.http.Query

/**
 * Boletins METAR (medições de aeroportos do mundo todo) do Aviation Weather Center, serviço
 * público e gratuito do governo dos EUA, sem chave. Limite: 100 requisições por minuto.
 */
interface MetarApi {
    /**
     * Boletins das últimas [hours] horas dentro de [bbox] (`latMín,lonMín,latMáx,lonMáx`).
     * Sem estação na área, a API responde 204 sem corpo, que vira `null`.
     */
    @GET("api/data/metar")
    suspend fun getMetars(
        @Query("bbox") bbox: String,
        @Query("hours") hours: Int = 2,
        @Query("format") format: String = "json",
    ): List<MetarDto>?
}
