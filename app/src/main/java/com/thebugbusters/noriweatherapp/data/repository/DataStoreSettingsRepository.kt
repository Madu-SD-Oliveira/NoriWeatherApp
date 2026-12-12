package com.thebugbusters.noriweatherapp.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.thebugbusters.noriweatherapp.auth.SessionManager
import com.thebugbusters.noriweatherapp.domain.model.AiInterest
import com.thebugbusters.noriweatherapp.domain.model.AppTheme
import com.thebugbusters.noriweatherapp.domain.model.City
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
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.IOException

private val json = Json { ignoreUnknownKeys = true }

/** Formato salvo da cidade escolhida. Separado de [City] para o domínio não depender de serialização. */
@Serializable
private data class StoredCity(
    val id: Long,
    val name: String,
    val region: String? = null,
    val country: String? = null,
    val latitude: Double,
    val longitude: Double,
    val timezone: String? = null,
) {
    fun toCity() = City(id, name, region, country, latitude, longitude, timezone)

    companion object {
        fun from(city: City) =
            StoredCity(city.id, city.name, city.region, city.country, city.latitude, city.longitude, city.timezone)
    }
}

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

    override suspend fun setSelectedCity(city: City?) = edit { owner ->
        if (city == null) {
            remove(Keys.selectedCity(owner))
        } else {
            this[Keys.selectedCity(owner)] = json.encodeToString(StoredCity.serializer(), StoredCity.from(city))
        }
    }

    override suspend fun setAiInterests(interests: Set<AiInterest>) = edit { owner ->
        this[Keys.aiPreferences(owner)] = interests.mapTo(mutableSetOf()) { it.name }
    }

    override suspend fun setTheme(theme: AppTheme) = edit { owner ->
        this[Keys.themeMode(owner)] = theme.name
    }

    override suspend fun setShowQuickPrompts(show: Boolean) = edit { owner ->
        this[Keys.showQuickPrompts(owner)] = show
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
            selectedCity = this[Keys.selectedCity(owner)]?.let(::decodeCity),
            aiInterests = this[Keys.aiPreferences(owner)]
                ?.mapNotNullTo(mutableSetOf()) { name -> AiInterest.entries.firstOrNull { it.name == name } }
                ?: defaults.aiInterests,
            theme = enumOrDefault(this[Keys.themeMode(owner)], defaults.theme),
            showQuickPrompts = this[Keys.showQuickPrompts(owner)] ?: defaults.showQuickPrompts,
        )
    }

    /** Valor corrompido ou de outra versão: volta ao automático em vez de quebrar. */
    private fun decodeCity(value: String): City? =
        runCatching { json.decodeFromString(StoredCity.serializer(), value).toCity() }.getOrNull()

    private inline fun <reified E : Enum<E>> enumOrDefault(name: String?, default: E): E =
        enumValues<E>().firstOrNull { it.name == name } ?: default

    private object Keys {
        fun unit(owner: String) = stringPreferencesKey("${owner}_unit")
        fun fontScale(owner: String) = stringPreferencesKey("${owner}_fontScale")
        fun language(owner: String) = stringPreferencesKey("${owner}_language")
        /** A cidade inteira em JSON: a previsão precisa das coordenadas, não só do id. */
        fun selectedCity(owner: String) = stringPreferencesKey("${owner}_selectedCity")
        fun aiPreferences(owner: String) = stringSetPreferencesKey("${owner}_aiPreferences")
        fun themeMode(owner: String) = stringPreferencesKey("${owner}_themeMode")
        fun showQuickPrompts(owner: String) = booleanPreferencesKey("${owner}_showQuickPrompts")
    }
}
