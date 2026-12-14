package com.thebugbusters.noriweatherapp.feature.settings

import com.thebugbusters.noriweatherapp.data.fake.FakeSettingsRepository
import com.thebugbusters.noriweatherapp.domain.model.AppLanguage
import com.thebugbusters.noriweatherapp.domain.model.TemperatureUnit
import com.thebugbusters.noriweatherapp.domain.model.UserPreferences
import com.thebugbusters.noriweatherapp.domain.repository.SettingsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `fica null ate o DataStore responder e depois mostra o que esta salvo`() = runTest(dispatcher) {
        val repository = FakeSettingsRepository(
            UserPreferences(unit = TemperatureUnit.FAHRENHEIT, languageTag = "es"),
        )
        val viewModel = SettingsViewModel(repository)

        assertNull(viewModel.settings.value)
        backgroundScope.launch { viewModel.settings.collect {} }
        advanceUntilIdle()

        assertEquals(GeneralSettings(AppLanguage.SPANISH, TemperatureUnit.FAHRENHEIT), viewModel.settings.value)
    }

    @Test
    fun `salvar grava a unidade e a tag do idioma`() = runTest(dispatcher) {
        val repository = FakeSettingsRepository()
        val viewModel = SettingsViewModel(repository)
        backgroundScope.launch { viewModel.settings.collect {} }

        viewModel.save(GeneralSettings(AppLanguage.ENGLISH, TemperatureUnit.FAHRENHEIT))
        advanceUntilIdle()

        val saved = repository.preferences.first()
        assertEquals(TemperatureUnit.FAHRENHEIT, saved.unit)
        assertEquals("en", saved.languageTag)
        assertEquals(GeneralSettings(AppLanguage.ENGLISH, TemperatureUnit.FAHRENHEIT), viewModel.settings.value)
    }

    @Test
    fun `falha ao salvar nao derruba o app e mantem as preferencias anteriores`() = runTest(dispatcher) {
        val fake = FakeSettingsRepository()
        val failing = object : SettingsRepository by fake {
            override suspend fun setUnit(unit: TemperatureUnit) = throw IOException("disco cheio")
        }
        val viewModel = SettingsViewModel(failing)
        backgroundScope.launch { viewModel.settings.collect {} }

        viewModel.save(GeneralSettings(AppLanguage.ENGLISH, TemperatureUnit.FAHRENHEIT))
        advanceUntilIdle()

        assertEquals(GeneralSettings(AppLanguage.PORTUGUESE, TemperatureUnit.CELSIUS), viewModel.settings.value)
    }
}
