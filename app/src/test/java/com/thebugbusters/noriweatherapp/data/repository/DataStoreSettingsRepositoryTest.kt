package com.thebugbusters.noriweatherapp.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.thebugbusters.noriweatherapp.auth.GuestAuthRepository
import com.thebugbusters.noriweatherapp.auth.SessionManager
import com.thebugbusters.noriweatherapp.domain.model.City
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class DataStoreSettingsRepositoryTest {

    @get:Rule
    val folder = TemporaryFolder()

    private val lisboa = City(2267057, "Lisboa", "Lisboa", "Portugal", 38.71667, -9.13333, "Europe/Lisbon")

    @Test
    fun `cidade escolhida volta inteira, com coordenadas`() = runTest {
        val (repository1, _) = repository()
        repository1.setSelectedCity(lisboa)
        assertEquals(lisboa, repository1.preferences.first().selectedCity)

        val (repository2, _) = repository()
        repository2.setSelectedCity(null)
        assertNull(repository2.preferences.first().selectedCity)
    }

    @Test
    fun `valor corrompido volta ao automatico`() = runTest {
        val (repository, dataStore) = repository()
        val owner = SessionManager(GuestAuthRepository()).currentOwnerId()

        dataStore.edit { it[stringPreferencesKey("${owner}_selectedCity")] = "{não é json" }

        assertNull(repository.preferences.first().selectedCity)
    }

    private fun kotlinx.coroutines.test.TestScope.repository() =
        PreferenceDataStoreFactory.create(scope = backgroundScope) {
            folder.newFolder().resolve("test_${System.currentTimeMillis()}.preferences_pb")
        }
        .let { store -> DataStoreSettingsRepository(store, SessionManager(GuestAuthRepository())) to store }
}
