package com.thebugbusters.noriweatherapp.data.remote.dto

import com.thebugbusters.noriweatherapp.domain.model.StationReading
import com.thebugbusters.noriweatherapp.domain.rules.metarCondition
import kotlinx.serialization.Serializable
import java.time.Instant

/** Um boletim METAR. Só os campos que o app usa. */
@Serializable
data class MetarDto(
    val icaoId: String? = null,
    val name: String? = null,
    /** Hora da medição, em segundos desde 1970 (UTC). */
    val obsTime: Long? = null,
    /** Em °C. */
    val temp: Double? = null,
    val lat: Double? = null,
    val lon: Double? = null,
    /** Em metros. */
    val elev: Double? = null,
    /** Tempo presente, ex.: "+TSRA HZ", "VCSH". */
    val wxString: String? = null,
    /** Maior cobertura de nuvens: CLR, FEW, SCT, BKN, OVC, CAVOK… */
    val cover: String? = null,
)

/** Boletim sem estação, posição, hora ou temperatura não serve: vira `null`. */
fun MetarDto.toReading(): StationReading? = StationReading(
    stationId = icaoId ?: return null,
    stationName = name ?: icaoId,
    latitude = lat ?: return null,
    longitude = lon ?: return null,
    elevation = elev,
    temperature = temp ?: return null,
    observedAt = Instant.ofEpochSecond(obsTime ?: return null),
    condition = metarCondition(wxString, cover),
)
