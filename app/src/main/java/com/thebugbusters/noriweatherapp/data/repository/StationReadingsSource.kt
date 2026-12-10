package com.thebugbusters.noriweatherapp.data.repository

import com.thebugbusters.noriweatherapp.core.common.DataResult
import com.thebugbusters.noriweatherapp.core.common.runCatchingData
import com.thebugbusters.noriweatherapp.data.remote.api.MetarApi
import com.thebugbusters.noriweatherapp.data.remote.dto.toReading
import com.thebugbusters.noriweatherapp.domain.model.StationReading
import com.thebugbusters.noriweatherapp.domain.rules.ObservedTemperature
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.roundToLong

/**
 * Boletins das estações em volta de cada cidade, para a temperatura e a condição medidas.
 *
 * - Uma consulta pequena por cidade: uma área grande (o Brasil todo) volta com estações faltando.
 * - No máximo [MAX_PARALLEL] consultas ao mesmo tempo e cache em memória de [CACHE_TTL_MS]
 *   (os boletins saem de hora em hora): as capitais da Busca não refazem consultas a cada tecla.
 * - Tudo é opcional: falha, resposta vazia ou demora acima de [TIMEOUT_MS] deixam a cidade sem
 *   boletins, e ela fica com a previsão do modelo. O cancelamento é repassado.
 */
class StationReadingsSource(
    private val api: MetarApi,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    private val cacheLock = Mutex()
    private val cache = mutableMapOf<String, Pair<Long, List<StationReading>>>()
    private val permits = Semaphore(MAX_PARALLEL)

    suspend fun near(latitude: Double, longitude: Double): List<StationReading> =
        nearAll(listOf(latitude to longitude)).single()

    /**
     * Boletins de cada coordenada, na mesma ordem. Se o tempo limite estourar, as cidades que já
     * tiverem resposta ficam com ela; só as que faltam ficam sem boletins.
     */
    suspend fun nearAll(points: List<Pair<Double, Double>>): List<List<StationReading>> {
        val results = Array(points.size) { emptyList<StationReading>() }
        withTimeoutOrNull(TIMEOUT_MS) {
            // coroutineScope só termina quando todas acabam ou são canceladas: as escritas em
            // `results` ficam visíveis aqui fora.
            coroutineScope {
                points.forEachIndexed { index, (lat, lon) ->
                    launch { results[index] = cachedOrFetch(lat, lon) }
                }
            }
        }
        return results.toList()
    }

    private suspend fun cachedOrFetch(latitude: Double, longitude: Double): List<StationReading> {
        val key = cacheKey(latitude, longitude)
        cacheLock.withLock {
            cache[key]?.takeIf { clock() - it.first < CACHE_TTL_MS }?.let { return it.second }
        }
        val result = permits.withPermit {
            runCatchingData { api.getMetars(bbox(latitude, longitude)).orEmpty().mapNotNull { it.toReading() } }
        }
        // Falha não vai para o cache: a próxima tela tenta de novo.
        val readings = (result as? DataResult.Success)?.data ?: return emptyList()
        cacheLock.withLock { cache[key] = clock() to readings }
        return readings
    }

    /** Quadrado com folga de [ObservedTemperature.MAX_DISTANCE_KM] em volta da coordenada. */
    private fun bbox(latitude: Double, longitude: Double): String {
        val latDelta = ObservedTemperature.MAX_DISTANCE_KM / KM_PER_DEGREE
        // Perto dos polos o grau de longitude encolhe; o máximo evita dividir por quase zero.
        val lonDelta = latDelta / max(abs(cos(Math.toRadians(latitude))), MIN_COS_LATITUDE)
        return listOf(
            (latitude - latDelta).coerceAtLeast(-90.0),
            longitude - lonDelta,
            (latitude + latDelta).coerceAtMost(90.0),
            longitude + lonDelta,
        ).joinToString(",") { String.format(Locale.US, "%.3f", it) }
    }

    /** Coordenadas a menos de ~1 km dividem a mesma consulta. */
    private fun cacheKey(latitude: Double, longitude: Double): String =
        "${(latitude * 100).roundToLong()},${(longitude * 100).roundToLong()}"

    companion object {
        const val MAX_PARALLEL = 6
        const val CACHE_TTL_MS = 5 * 60 * 1000L
        /**
         * A tela espera a cidade mais lenta. O serviço costuma responder em ~0,2 s, mas a primeira
         * conexão leva ~4 s e algumas regiões passam de 7 s: essas ficam com a previsão.
         */
        const val TIMEOUT_MS = 5_000L
        private const val KM_PER_DEGREE = 111.0
        private const val MIN_COS_LATITUDE = 0.1
    }
}
