package com.thebugbusters.noriweatherapp

import com.thebugbusters.noriweatherapp.core.designsystem.theme.ThemeMode
import com.thebugbusters.noriweatherapp.data.fake.FakeSettingsRepository
import com.thebugbusters.noriweatherapp.domain.model.AppLanguage
import com.thebugbusters.noriweatherapp.domain.model.AppTheme
import com.thebugbusters.noriweatherapp.domain.model.TemperatureUnit
import com.thebugbusters.noriweatherapp.domain.model.UserPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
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

@OptIn(ExperimentalCoroutinesApi::class)
class AppViewModelTest {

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
    fun `antes do DataStore responder usa os padroes e o idioma fica null`() = runTest(dispatcher) {
        val viewModel = AppViewModel(FakeSettingsRepository(UserPreferences(theme = AppTheme.DARK)))

        assertEquals(ThemeMode.SYSTEM, viewModel.themeMode.value)
        assertEquals(TemperatureUnit.CELSIUS, viewModel.temperatureUnit.value)
        assertNull(viewModel.language.value)
    }

    @Test
    fun `mostra o tema, a unidade e o idioma salvos`() = runTest(dispatcher) {
        val viewModel = AppViewModel(
            FakeSettingsRepository(
                UserPreferences(theme = AppTheme.DARK, unit = TemperatureUnit.FAHRENHEIT, languageTag = "en-US"),
            ),
        )
        advanceUntilIdle()

        assertEquals(ThemeMode.DARK, viewModel.themeMode.value)
        assertEquals(TemperatureUnit.FAHRENHEIT, viewModel.temperatureUnit.value)
        assertEquals(AppLanguage.ENGLISH, viewModel.language.value)
    }

    @Test
    fun `alternar o tema salva claro ou escuro`() = runTest(dispatcher) {
        val repository = FakeSettingsRepository()
        val viewModel = AppViewModel(repository)

        viewModel.setDarkTheme(true)
        advanceUntilIdle()
        assertEquals(AppTheme.DARK, repository.preferences.first().theme)
        assertEquals(ThemeMode.DARK, viewModel.themeMode.value)

        viewModel.setDarkTheme(false)
        advanceUntilIdle()
        assertEquals(AppTheme.LIGHT, repository.preferences.first().theme)
        assertEquals(ThemeMode.LIGHT, viewModel.themeMode.value)
    }
}
