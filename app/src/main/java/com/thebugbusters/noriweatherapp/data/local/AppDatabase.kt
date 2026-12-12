package com.thebugbusters.noriweatherapp.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.thebugbusters.noriweatherapp.data.local.dao.ApiKeyDao
import com.thebugbusters.noriweatherapp.data.local.dao.ChatMessageDao
import com.thebugbusters.noriweatherapp.data.local.dao.FavoriteCityDao
import com.thebugbusters.noriweatherapp.data.local.dao.WeatherCacheDao
import com.thebugbusters.noriweatherapp.data.local.entity.ApiKeyEntity
import com.thebugbusters.noriweatherapp.data.local.entity.ChatMessageEntity
import com.thebugbusters.noriweatherapp.data.local.entity.FavoriteCityEntity
import com.thebugbusters.noriweatherapp.data.local.entity.WeatherCacheEntity

/**
 * Banco local. Ao mudar qualquer entidade: suba [version], escreva a Migration
 * e confira o schema exportado em `app/schemas` no PR.
 */
@Database(
    entities = [FavoriteCityEntity::class, WeatherCacheEntity::class, ChatMessageEntity::class, ApiKeyEntity::class],
    version = 2,
    exportSchema = true,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun favoriteCityDao(): FavoriteCityDao

    abstract fun weatherCacheDao(): WeatherCacheDao

    abstract fun chatMessageDao(): ChatMessageDao

    abstract fun apiKeyDao(): ApiKeyDao

    companion object {
        const val NAME = "nori.db"
    }
}
