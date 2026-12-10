package com.thebugbusters.noriweatherapp.feature.details

import com.thebugbusters.noriweatherapp.core.common.DataResult
import com.thebugbusters.noriweatherapp.core.common.ErrorType
import com.thebugbusters.noriweatherapp.core.common.UiState
import com.thebugbusters.noriweatherapp.data.fake.FakeWeatherRepository
import com.thebugbusters.noriweatherapp.domain.model.City
import com.thebugbusters.noriweatherapp.domain.model.DefaultCity
import com.thebugbusters.noriweatherapp.domain.model.SuggestedCities
import com.thebugbusters.noriweatherapp.domain.model.Weather
import com.thebugbusters.noriweatherapp.domain.repository.WeatherRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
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
class WeatherDetailsViewModelTest {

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
    fun `mostra a cidade da rota com o cache, sem nova requisicao`() = runTest(dispatcher) {
        val rio = SuggestedCities[1]
        val repository = CacheThenNetwork(sampleWeather(rio))
        val viewModel = WeatherDetailsViewModel(rio, repository, minuteTicks = flowOf(Unit))
        backgroundScope.launch { viewModel.uiState.collect {} }
        advanceUntilIdle()

        assertEquals(listOf(rio), repository.requested)
        assertEquals(rio.name, (viewModel.uiState.value as UiState.Success).data.city)
        assertFalse("não deveria ir à rede depois do cache", repository.networkRequested)
    }

    @Test
    fun `tentar de novo refaz a busca depois de um erro`() = runTest(dispatcher) {
        val weather = sampleWeather(DefaultCity)
        var attempts = 0
        val repository = object : WeatherRepository by FakeWeatherRepository() {
            override fun observeWeather(city: City): Flow<DataResult<Weather>> = flow {
                attempts++
                emit(if (attempts == 1) DataResult.Failure(ErrorType.NoInternet) else DataResult.Success(weather))
            }
        }
        val viewModel = WeatherDetailsViewModel(DefaultCity, repository, minuteTicks = flowOf(Unit))
        backgroundScope.launch { viewModel.uiState.collect {} }
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value is UiState.Error)

        viewModel.retry()
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value is UiState.Success)
    }

    private suspend fun sampleWeather(city: City): Weather =
        (FakeWeatherRepository().observeWeather(city).first { it is DataResult.Success } as DataResult.Success).data

    /** Emite o cache e, se alguém continuar coletando, marca que foi à rede. */
    private class CacheThenNetwork(private val weather: Weather) : WeatherRepository by FakeWeatherRepository() {
        val requested = mutableListOf<City>()
        var networkRequested = false

        override fun observeWeather(city: City): Flow<DataResult<Weather>> = flow {
            requested += city
            emit(DataResult.Success(weather))
            networkRequested = true
            emit(DataResult.Success(weather))
        }
    }
}
