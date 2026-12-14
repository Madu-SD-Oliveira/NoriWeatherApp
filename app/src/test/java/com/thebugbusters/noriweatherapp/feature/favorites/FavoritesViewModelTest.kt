package com.thebugbusters.noriweatherapp.feature.favorites

import com.thebugbusters.noriweatherapp.R
import com.thebugbusters.noriweatherapp.core.common.DataResult
import com.thebugbusters.noriweatherapp.core.common.ErrorType
import com.thebugbusters.noriweatherapp.core.common.UiState
import com.thebugbusters.noriweatherapp.core.common.uiText
import com.thebugbusters.noriweatherapp.data.fake.FakeCities
import com.thebugbusters.noriweatherapp.data.fake.FakeFavoritesRepository
import com.thebugbusters.noriweatherapp.data.fake.FakeSettingsRepository
import com.thebugbusters.noriweatherapp.domain.model.City
import com.thebugbusters.noriweatherapp.domain.model.CurrentSnapshot
import com.thebugbusters.noriweatherapp.domain.model.Weather
import com.thebugbusters.noriweatherapp.domain.model.WeatherCondition
import com.thebugbusters.noriweatherapp.domain.repository.WeatherRepository
import com.thebugbusters.noriweatherapp.feature.home.SkyCondition
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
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
class FavoritesViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val rio = FakeCities.all[1]
    private val settings = FakeSettingsRepository()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `abrir uma favorita a torna a cidade escolhida`() = runTest(dispatcher) {
        val viewModel = FavoritesViewModel(favorites(rio), ScriptedWeather(success()), settings)

        viewModel.select(rio)
        advanceUntilIdle()

        assertEquals(rio, settings.preferences.first().selectedCity)
    }

    @Test
    fun `mostra a condicao de cada favorita`() = runTest(dispatcher) {
        val weather = ScriptedWeather(success(FakeCities.SaoPaulo.id to 24.4, rio.id to 30.0))
        val viewModel = FavoritesViewModel(favorites(FakeCities.SaoPaulo, rio), weather, settings)
        backgroundScope.launch { viewModel.uiState.collect {} }
        advanceUntilIdle()

        val items = (viewModel.uiState.value as UiState.Success).data.items
        assertEquals(listOf(24, 30), items.map { it.temperature })
        assertEquals(SkyCondition.SUNNY, items.first().condition)
        assertEquals(1, weather.calls) // uma requisição para todas
    }

    @Test
    fun `sem favoritas mostra o estado vazio`() = runTest(dispatcher) {
        val viewModel = FavoritesViewModel(favorites(), ScriptedWeather(success()), settings)
        backgroundScope.launch { viewModel.uiState.collect {} }
        advanceUntilIdle()

        assertEquals(UiState.Empty, viewModel.uiState.value)
    }

    @Test
    fun `remover a ultima favorita mostra o vazio e desfazer restaura a lista`() = runTest(dispatcher) {
        val viewModel = FavoritesViewModel(favorites(rio), ScriptedWeather(success()), settings)
        backgroundScope.launch { viewModel.uiState.collect {} }
        advanceUntilIdle()

        viewModel.remove(rio.id)
        advanceUntilIdle()
        assertEquals(UiState.Empty, viewModel.uiState.value)

        viewModel.restore(rio)
        advanceUntilIdle()
        assertEquals(rio.id, (viewModel.uiState.value as UiState.Success).data.items.single().city.id)
    }

    @Test
    fun `falha no refresh mantem os valores e avisa`() = runTest(dispatcher) {
        val weather = ScriptedWeather(success(FakeCities.SaoPaulo.id to 24.0), DataResult.Failure(ErrorType.NoInternet))
        val viewModel = FavoritesViewModel(favorites(FakeCities.SaoPaulo), weather, settings)
        backgroundScope.launch { viewModel.uiState.collect {} }
        advanceUntilIdle()

        viewModel.refresh()
        assertTrue(viewModel.isRefreshing.value)
        advanceUntilIdle()

        val state = (viewModel.uiState.value as UiState.Success).data
        assertTrue(state.refreshFailed)
        assertEquals(24, state.items.single().temperature)
        assertFalse(viewModel.isRefreshing.value)
    }

    @Test
    fun `ao remover uma cidade as outras nao perdem o valor`() = runTest(dispatcher) {
        val weather = ScriptedWeather(success(FakeCities.SaoPaulo.id to 24.0, rio.id to 30.0), delayMs = 1_000)
        val favorites = favorites(FakeCities.SaoPaulo, rio)
        val viewModel = FavoritesViewModel(favorites, weather, settings)
        backgroundScope.launch { viewModel.uiState.collect {} }
        advanceUntilIdle()

        viewModel.remove(FakeCities.SaoPaulo.id)
        advanceTimeBy(500) // lista nova emitida, requisição ainda pendente

        val items = (viewModel.uiState.value as UiState.Success).data.items
        assertEquals(listOf(rio.id), items.map { it.city.id })
        assertEquals(30, items.single().temperature)
    }

    @Test
    fun `cartao traz periodo local, faixa do dia e a dica`() {
        val snapshot = CurrentSnapshot(
            temperature = 17.6,
            condition = WeatherCondition.CLOUDY,
            isDay = true,
            localTime = java.time.LocalDateTime.of(2026, 12, 8, 9, 10),
            min = 9.6,
            max = 18.2,
            rainStartHour = 14,
        )

        val item = snapshot.toItem(rio)

        assertEquals(18, item.temperature)
        assertEquals(com.thebugbusters.noriweatherapp.feature.home.DayPeriod.MORNING, item.period)
        assertEquals(10, item.min)
        assertEquals(18, item.max)
        assertEquals(uiText(R.string.favorite_tip_rain_at, 14), item.tip)
    }

    private fun favorites(vararg cities: City) = FakeFavoritesRepository(cities.toList())

    private fun success(vararg temperatures: Pair<Long, Double>): DataResult<Map<Long, CurrentSnapshot>> =
        DataResult.Success(
            temperatures.associate { (id, temperature) -> id to CurrentSnapshot(temperature, WeatherCondition.CLEAR, isDay = true) },
        )

    /** Responde, em ordem, os resultados dados; o último se repete. */
    private class ScriptedWeather(
        vararg results: DataResult<Map<Long, CurrentSnapshot>>,
        private val delayMs: Long = 0,
    ) : WeatherRepository {
        private val queue = results.toMutableList()
        var calls = 0

        override fun observeWeather(city: City): Flow<DataResult<Weather>> = emptyFlow()

        override suspend fun currentConditions(cities: List<City>): DataResult<Map<Long, CurrentSnapshot>> {
            calls++
            delay(delayMs)
            return if (queue.size > 1) queue.removeAt(0) else queue.first()
        }
    }
}
