package com.thebugbusters.noriweatherapp.data.repository

import com.thebugbusters.noriweatherapp.auth.SessionManager
import com.thebugbusters.noriweatherapp.data.local.dao.FavoriteCityDao
import com.thebugbusters.noriweatherapp.data.local.entity.FavoriteCityEntity
import com.thebugbusters.noriweatherapp.domain.model.City
import com.thebugbusters.noriweatherapp.domain.repository.FavoritesRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map

/**
 * Favoritas no Room, separadas por dono (`ownerId` da sessão) e na ordem de [FavoriteCityEntity.position].
 * Uma cidade nova entra no fim da lista; salvar de novo a mesma cidade não muda a posição.
 */
class RoomFavoritesRepository(
    private val dao: FavoriteCityDao,
    private val sessionManager: SessionManager,
    private val clock: () -> Long = System::currentTimeMillis,
) : FavoritesRepository {

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observeFavorites(): Flow<List<City>> = sessionManager.ownerId
        .flatMapLatest { ownerId -> dao.observeAll(ownerId) }
        .map { entities -> entities.map { it.toCity() } }

    override suspend fun add(city: City) {
        dao.insertAtEnd(
            FavoriteCityEntity(
                ownerId = sessionManager.currentOwnerId(),
                cityId = city.id,
                name = city.name,
                region = city.region,
                country = city.country,
                lat = city.latitude,
                lon = city.longitude,
                position = 0, // definida pelo DAO, dentro da transação
                createdAt = clock(),
            ),
        )
    }

    override suspend fun remove(cityId: Long) {
        dao.delete(sessionManager.currentOwnerId(), cityId)
    }
}

private fun FavoriteCityEntity.toCity() = City(
    id = cityId,
    name = name,
    region = region,
    country = country,
    latitude = lat,
    longitude = lon,
)
