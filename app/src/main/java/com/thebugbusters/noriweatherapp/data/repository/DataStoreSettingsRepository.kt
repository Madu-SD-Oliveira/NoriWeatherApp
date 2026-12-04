package com.thebugbusters.noriweatherapp.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.thebugbusters.noriweatherapp.auth.SessionManager
import com.thebugbusters.noriweatherapp.domain.model.AiInterest
import com.thebugbusters.noriweatherapp.domain.model.AppTheme
import com.thebugbusters.noriweatherapp.domain.model.TemperatureUnit
import com.thebugbusters.noriweatherapp.domain.model.TextSize
import com.thebugbusters.noriweatherapp.domain.model.UserPreferences
import com.thebugbusters.noriweatherapp.domain.repository.SettingsRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import java.io.IOException

val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

/**
 * Preferências no DataStore. Cada chave leva o `ownerId` como prefixo (ex.: `local_unit`),
 * para que uma conta futura tenha as próprias preferências.
 */
class DataStoreSettingsRepository(
    private val dataStore: DataStore<Preferences>,
    private val sessionManager: SessionManager,
) : SettingsRepository {

    @OptIn(ExperimentalCoroutinesApi::class)
    override val preferences: Flow<UserPreferences> = sessionManager.ownerId
        .flatMapLatest { owner ->
            dataStore.data
                .catch { error -> if (error is IOException) emit(emptyPreferences()) else throw error }
                .map { it.toUserPreferences(owner) }
        }
        .distinctUntilChanged()

    override suspend fun setUnit(unit: TemperatureUnit) = edit { owner ->
        this[Keys.unit(owner)] = unit.name
    }

    override suspend fun setTextSize(textSize: TextSize) = edit { owner ->
        this[Keys.fontScale(owner)] = textSize.name
    }

    override suspend fun setLanguage(languageTag: String) = edit { owner ->
        this[Keys.language(owner)] = languageTag
    }

    override suspend fun setSelectedCity(cityId: Long?) = edit { owner ->
        if (cityId == null) remove(Keys.selectedCityId(owner)) else this[Keys.selectedCityId(owner)] = cityId
    }

    override suspend fun setAiInterests(interests: Set<AiInterest>) = edit { owner ->
        this[Keys.aiPreferences(owner)] = interests.mapTo(mutableSetOf()) { it.name }
    }

    override suspend fun setTheme(theme: AppTheme) = edit { owner ->
        this[Keys.themeMode(owner)] = theme.name
    }

    private suspend fun edit(block: MutablePreferences.(owner: String) -> Unit) {
        val owner = sessionManager.currentOwnerId()
        dataStore.edit { it.block(owner) }
    }

    private fun Preferences.toUserPreferences(owner: String): UserPreferences {
        val defaults = UserPreferences()
        return UserPreferences(
            unit = enumOrDefault(this[Keys.unit(owner)], defaults.unit),
            textSize = enumOrDefault(this[Keys.fontScale(owner)], defaults.textSize),
            languageTag = this[Keys.language(owner)] ?: defaults.languageTag,
            selectedCityId = this[Keys.selectedCityId(owner)],
            aiInterests = this[Keys.aiPreferences(owner)]
                ?.mapNotNullTo(mutableSetOf()) { name -> AiInterest.entries.firstOrNull { it.name == name } }
                ?: defaults.aiInterests,
            theme = enumOrDefault(this[Keys.themeMode(owner)], defaults.theme),
        )
    }

    private inline fun <reified E : Enum<E>> enumOrDefault(name: String?, default: E): E =
        enumValues<E>().firstOrNull { it.name == name } ?: default

    private object Keys {
        fun unit(owner: String) = stringPreferencesKey("${owner}_unit")
        fun fontScale(owner: String) = stringPreferencesKey("${owner}_fontScale")
        fun language(owner: String) = stringPreferencesKey("${owner}_language")
        fun selectedCityId(owner: String) = longPreferencesKey("${owner}_selectedCityId")
        fun aiPreferences(owner: String) = stringSetPreferencesKey("${owner}_aiPreferences")
        fun themeMode(owner: String) = stringPreferencesKey("${owner}_themeMode")
    }
}
