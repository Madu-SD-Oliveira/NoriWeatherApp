package com.thebugbusters.noriweatherapp.feature.home

import androidx.lifecycle.SavedStateHandle
import com.thebugbusters.noriweatherapp.core.common.DataResult
import com.thebugbusters.noriweatherapp.core.common.UiState
import com.thebugbusters.noriweatherapp.data.fake.FakeCities
import com.thebugbusters.noriweatherapp.data.fake.FakeLocationRepository
import com.thebugbusters.noriweatherapp.data.fake.FakeSettingsRepository
import com.thebugbusters.noriweatherapp.data.fake.FakeWeatherRepository
import com.thebugbusters.noriweatherapp.domain.city.ActiveCityResolver
import com.thebugbusters.noriweatherapp.domain.model.City
import com.thebugbusters.noriweatherapp.domain.model.DefaultCity
import com.thebugbusters.noriweatherapp.domain.model.Weather
import com.thebugbusters.noriweatherapp.domain.repository.WeatherRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {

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
    fun `indicador de refresh so para quando a rede responde`() = runTest(dispatcher) {
        val weather = sampleWeather()
        val repository = CacheThenNetwork(weather, networkDelayMs = 1_000)
        val viewModel = HomeViewModel(repository, resolver(), SavedStateHandle())
        backgroundScope.launch { viewModel.uiState.collect {} }
        advanceUntilIdle()

        viewModel.refresh()
        advanceTimeBy(500) // cache já emitido, rede ainda pendente
        assertTrue(viewModel.uiState.value is UiState.Success)
        assertTrue(viewModel.isRefreshing.value)

        advanceTimeBy(1_000)
        assertFalse(viewModel.isRefreshing.value)
    }

    @Test
    fun `falha da atualizacao chega a tela`() = runTest(dispatcher) {
        val weather = sampleWeather()
        val repository = object : WeatherRepository by FakeWeatherRepository() {
            override fun observeWeather(city: City): Flow<DataResult<Weather>> = flow {
                emit(DataResult.Success(weather))
                emit(DataResult.Success(weather, isStale = true, refreshFailed = true))
            }
        }
        val viewModel = HomeViewModel(repository, resolver(), SavedStateHandle())
        backgroundScope.launch { viewModel.uiState.collect {} }
        advanceUntilIdle()

        val state = (viewModel.uiState.value as UiState.Success).data
        assertTrue(state.refreshFailed)
        assertTrue(state.minutesSinceUpdate != null)
    }

    @Test
    fun `escolher outra cidade busca a previsao dela`() = runTest(dispatcher) {
        val requested = mutableListOf<City>()
        val repository = object : WeatherRepository by FakeWeatherRepository() {
            override fun observeWeather(city: City): Flow<DataResult<Weather>> {
                requested += city
                return FakeWeatherRepository().observeWeather(city)
            }
        }
        val settings = FakeSettingsRepository()
        val viewModel = HomeViewModel(repository, ActiveCityResolver(settings, FakeLocationRepository(null)), SavedStateHandle())
        backgroundScope.launch { viewModel.uiState.collect {} }
        advanceUntilIdle()

        val recife = FakeCities.all.first { it.name == "Recife" }
        settings.setSelectedCity(recife)
        advanceUntilIdle()

        assertEquals(listOf(DefaultCity, recife), requested)
        assertEquals("Recife", (viewModel.uiState.value as UiState.Success).data.city)
    }

    @Test
    fun `detalhes abrem para a cidade do clima exibido`() = runTest(dispatcher) {
        val viewModel = HomeViewModel(FakeWeatherRepository(), resolver(), SavedStateHandle())
        assertEquals(null, viewModel.detailsCity)
        backgroundScope.launch { viewModel.uiState.collect {} }
        advanceUntilIdle()

        assertEquals(DefaultCity.id, viewModel.detailsCity?.id)
    }

    private fun resolver() = ActiveCityResolver(FakeSettingsRepository(), FakeLocationRepository(null))

    private suspend fun sampleWeather(): Weather =
        (FakeWeatherRepository().observeWeather(DefaultCity)
            .first { it is DataResult.Success } as DataResult.Success).data

    /** Emite o cache na hora e o dado da rede depois de [networkDelayMs]. */
    private class CacheThenNetwork(
        private val weather: Weather,
        private val networkDelayMs: Long,
    ) : WeatherRepository by FakeWeatherRepository() {
        override fun observeWeather(city: City): Flow<DataResult<Weather>> = flow {
            emit(DataResult.Success(weather))
            delay(networkDelayMs)
            emit(DataResult.Success(weather))
        }
    }
}
