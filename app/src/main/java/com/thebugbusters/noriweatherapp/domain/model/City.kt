package com.thebugbusters.noriweatherapp.domain.model

/** Cidade como vem da busca (Open-Meteo Geocoding). [id] é o id da própria API. */
data class City(
    val id: Long,
    val name: String,
    val region: String?,
    val country: String?,
    val latitude: Double,
    val longitude: Double,
    val timezone: String? = null,
)

/**
 * Cidade usada quando não há cidade escolhida nem permissão de localização (RF-02).
 * Decisão pendente da equipe no plano (seção 4, item 4); São Paulo é a sugestão.
 */
val DefaultCity = City(
    id = 3448439,
    name = "São Paulo",
    region = "São Paulo",
    country = "Brasil",
    latitude = -23.5475,
    longitude = -46.63611,
    timezone = "America/Sao_Paulo",
)
