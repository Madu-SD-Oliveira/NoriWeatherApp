package com.thebugbusters.noriweatherapp.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.thebugbusters.noriweatherapp.data.local.entity.ApiKeyEntity
import com.thebugbusters.noriweatherapp.data.local.entity.ChatMessageEntity
import com.thebugbusters.noriweatherapp.data.local.entity.FavoriteCityEntity
import com.thebugbusters.noriweatherapp.data.local.entity.WeatherCacheEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface FavoriteCityDao {
    @Query("SELECT * FROM favorite_city WHERE ownerId = :ownerId ORDER BY position")
    fun observeAll(ownerId: String): Flow<List<FavoriteCityEntity>>

    @Query("SELECT COALESCE(MAX(position), -1) FROM favorite_city WHERE ownerId = :ownerId")
    suspend fun maxPosition(ownerId: String): Int

    @Upsert
    suspend fun upsert(entity: FavoriteCityEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnoring(entity: FavoriteCityEntity): Long

    /**
     * Salva no fim da lista. Se a cidade já é favorita, não faz nada (mantém a posição).
     * Numa transação, para duas inclusões seguidas não pegarem a mesma posição.
     */
    @Transaction
    suspend fun insertAtEnd(entity: FavoriteCityEntity) {
        insertIgnoring(entity.copy(position = maxPosition(entity.ownerId) + 1))
    }

    @Query("DELETE FROM favorite_city WHERE ownerId = :ownerId AND cityId = :cityId")
    suspend fun delete(ownerId: String, cityId: Long)
}

@Dao
interface WeatherCacheDao {
    @Query("SELECT * FROM weather_cache WHERE cityKey = :cityKey")
    suspend fun get(cityKey: String): WeatherCacheEntity?

    @Upsert
    suspend fun upsert(entity: WeatherCacheEntity)
}

@Dao
interface ChatMessageDao {
    @Query("SELECT * FROM chat_message WHERE ownerId = :ownerId ORDER BY createdAt")
    fun observeAll(ownerId: String): Flow<List<ChatMessageEntity>>

    @Insert
    suspend fun insert(entity: ChatMessageEntity): Long

    @Query("DELETE FROM chat_message WHERE ownerId = :ownerId")
    suspend fun clear(ownerId: String)
}

@Dao
interface ApiKeyDao {
    @Query("SELECT apiKey FROM api_key WHERE ownerId = :ownerId")
    suspend fun getKey(ownerId: String): String?

    @Upsert
    suspend fun upsert(entity: ApiKeyEntity)

    @Query("DELETE FROM api_key WHERE ownerId = :ownerId")
    suspend fun delete(ownerId: String)
}
