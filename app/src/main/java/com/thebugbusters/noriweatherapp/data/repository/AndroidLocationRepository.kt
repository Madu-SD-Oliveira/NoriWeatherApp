package com.thebugbusters.noriweatherapp.data.repository

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Address
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.CancellationSignal
import com.thebugbusters.noriweatherapp.core.common.AppDispatchers
import com.thebugbusters.noriweatherapp.core.common.DataResult
import com.thebugbusters.noriweatherapp.domain.model.City
import com.thebugbusters.noriweatherapp.domain.repository.GeocodingRepository
import com.thebugbusters.noriweatherapp.domain.repository.LocationRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.IOException
import java.util.Locale
import kotlin.coroutines.resume

/**
 * Localização aproximada pelo [LocationManager] do sistema (sem Play Services) e nome da
 * cidade pelo [Geocoder]. O nome é buscado na Open-Meteo para a cidade ter o mesmo id da
 * busca: assim ela pode ser salva nas favoritas como qualquer outra.
 */
class AndroidLocationRepository(
    private val context: Context,
    private val geocodingRepository: GeocodingRepository,
    private val dispatchers: AppDispatchers,
) : LocationRepository {

    private val locationManager = context.getSystemService(LocationManager::class.java)

    override suspend fun currentCity(): City? = withContext(dispatchers.io) {
        if (!hasPermission()) return@withContext null
        val location = lastKnownLocation() ?: freshLocation() ?: return@withContext null
        val cityName = cityName(location) ?: return@withContext null
        val match = (geocodingRepository.search(cityName) as? DataResult.Success)?.data
            ?.minByOrNull { it.distanceTo(location) }
        match ?: City(
            id = UNSAVED_CITY_ID,
            name = cityName,
            region = null,
            country = null,
            latitude = location.latitude,
            longitude = location.longitude,
        )
    }

    private fun hasPermission(): Boolean =
        context.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

    @SuppressLint("MissingPermission") // Conferida em hasPermission().
    private fun lastKnownLocation(): Location? =
        locationManager.getProviders(true)
            .mapNotNull { provider -> runCatching { locationManager.getLastKnownLocation(provider) }.getOrNull() }
            .filter { System.currentTimeMillis() - it.time < MAX_LOCATION_AGE_MS }
            .maxByOrNull { it.time }

    @SuppressLint("MissingPermission") // Conferida em hasPermission().
    private suspend fun freshLocation(): Location? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return null
        val provider = when {
            locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER) -> LocationManager.NETWORK_PROVIDER
            locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER) -> LocationManager.GPS_PROVIDER
            else -> return null
        }
        return withTimeoutOrNull(LOCATION_TIMEOUT_MS) {
            suspendCancellableCoroutine { continuation ->
                val signal = CancellationSignal()
                continuation.invokeOnCancellation { signal.cancel() }
                locationManager.getCurrentLocation(provider, signal, context.mainExecutor) { location ->
                    continuation.resume(location)
                }
            }
        }
    }

    private suspend fun cityName(location: Location): String? {
        if (!Geocoder.isPresent()) return null
        val geocoder = Geocoder(context, Locale.getDefault())
        val address: Address? = try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                suspendCancellableCoroutine { continuation ->
                    geocoder.getFromLocation(location.latitude, location.longitude, 1, object : Geocoder.GeocodeListener {
                        override fun onGeocode(addresses: MutableList<Address>) {
                            continuation.resume(addresses.firstOrNull())
                        }

                        override fun onError(errorMessage: String?) {
                            continuation.resume(null)
                        }
                    })
                }
            } else {
                @Suppress("DEPRECATION")
                geocoder.getFromLocation(location.latitude, location.longitude, 1)?.firstOrNull()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: IOException) {
            null
        }
        return address?.locality ?: address?.subAdminArea
    }

    private fun City.distanceTo(location: Location): Float {
        val result = FloatArray(1)
        Location.distanceBetween(latitude, longitude, location.latitude, location.longitude, result)
        return result[0]
    }

    private companion object {
        /** Cidade fora da Open-Meteo: aparece na lista, mas o id não colide com os da API. */
        const val UNSAVED_CITY_ID = -1L
        const val LOCATION_TIMEOUT_MS = 10_000L
        const val MAX_LOCATION_AGE_MS = 30 * 60 * 1000L
    }
}
