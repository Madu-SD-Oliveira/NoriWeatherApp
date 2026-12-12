package com.thebugbusters.noriweatherapp.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "favorite_city",
    indices = [Index(value = ["ownerId", "cityId"], unique = true)],
)
data class FavoriteCityEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val ownerId: String,
    val cityId: Long,
    val name: String,
    val region: String?,
    val country: String?,
    val lat: Double,
    val lon: Double,
    val position: Int,
    val createdAt: Long,
)

/** Última previsão de cada cidade, guardada como JSON. Sempre em Celsius. */
@Entity(tableName = "weather_cache")
data class WeatherCacheEntity(
    @PrimaryKey val cityKey: String,
    val payloadJson: String,
    val fetchedAt: Long,
)

@Entity(
    tableName = "chat_message",
    indices = [Index(value = ["ownerId", "createdAt"])],
)
data class ChatMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val ownerId: String,
    /** `user` ou `assistant`. */
    @ColumnInfo(name = "role") val role: String,
    val text: String,
    val createdAt: Long,
)

@Entity(tableName = "api_key")
data class ApiKeyEntity(
    @PrimaryKey val ownerId: String,
    val apiKey: String,
)
