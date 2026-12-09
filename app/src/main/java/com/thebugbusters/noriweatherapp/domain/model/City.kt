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

/**
 * Capitais mostradas na busca enquanto o campo está vazio, na ordem do protótipo.
 * Os ids são os da Open-Meteo, iguais aos que a busca devolve.
 */
val SuggestedCities = listOf(
    DefaultCity,
    City(3451190, "Rio de Janeiro", "Rio de Janeiro", "Brasil", -22.90642, -43.18223, "America/Sao_Paulo"),
    City(3464975, "Curitiba", "Paraná", "Brasil", -25.42778, -49.27306, "America/Sao_Paulo"),
    City(3470127, "Belo Horizonte", "Minas Gerais", "Brasil", -19.92083, -43.93778, "America/Sao_Paulo"),
    City(3463237, "Florianópolis", "Santa Catarina", "Brasil", -27.59667, -48.54917, "America/Sao_Paulo"),
    City(3469058, "Brasília", "Distrito Federal", "Brasil", -15.77972, -47.92972, "America/Sao_Paulo"),
    City(3452925, "Porto Alegre", "Rio Grande do Sul", "Brasil", -30.03306, -51.23, "America/Sao_Paulo"),
    City(3450554, "Salvador", "Bahia", "Brasil", -12.97111, -38.51083, "America/Bahia"),
    City(3390760, "Recife", "Pernambuco", "Brasil", -8.05389, -34.88111, "America/Recife"),
    City(3399415, "Fortaleza", "Ceará", "Brasil", -3.71722, -38.54306, "America/Fortaleza"),
    City(3663517, "Manaus", "Amazonas", "Brasil", -3.10194, -60.025, "America/Manaus"),
)
