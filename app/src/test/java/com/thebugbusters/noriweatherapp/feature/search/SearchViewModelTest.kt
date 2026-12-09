package com.thebugbusters.noriweatherapp.feature.search

import androidx.lifecycle.SavedStateHandle
import com.thebugbusters.noriweatherapp.core.common.DataResult
import com.thebugbusters.noriweatherapp.core.common.ErrorType
import com.thebugbusters.noriweatherapp.core.common.UiState
import com.thebugbusters.noriweatherapp.data.fake.FakeCities
import com.thebugbusters.noriweatherapp.data.fake.FakeFavoritesRepository
import com.thebugbusters.noriweatherapp.data.fake.FakeWeatherRepository
import com.thebugbusters.noriweatherapp.domain.model.City
import com.thebugbusters.noriweatherapp.domain.repository.GeocodingRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Exemplo de teste de ViewModel sem Turbine: o StateFlow é coletado em `backgroundScope`
 * e o tempo virtual do `runTest` controla o debounce.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class SearchViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val geocoding = RecordingGeocoding()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `digitar rapido busca so o ultimo texto`() = runTest(dispatcher) {
        val viewModel = SearchViewModel(geocoding, FakeWeatherRepository(), FakeFavoritesRepository(), SavedStateHandle())
        backgroundScope.launch { viewModel.uiState.collect {} }

        viewModel.onQueryChange("Sa")
        advanceTimeBy(100)
        viewModel.onQueryChange("São")
        advanceTimeBy(100)
        viewModel.onQueryChange("São Paulo")
        advanceUntilIdle()

        assertEquals(listOf("São Paulo"), geocoding.queries)
        val state = viewModel.uiState.value
        assertTrue(state is UiState.Success)
        assertEquals("São Paulo", (state as UiState.Success).data.results.single().city.name)
    }

    @Test
    fun `resultado marca cidades que ja sao favoritas`() = runTest(dispatcher) {
        val viewModel = SearchViewModel(geocoding, FakeWeatherRepository(), FakeFavoritesRepository(), SavedStateHandle())
        backgroundScope.launch { viewModel.uiState.collect {} }

        viewModel.onQueryChange("São Paulo")
        advanceUntilIdle()

        val item = (viewModel.uiState.value as UiState.Success).data.results.single()
        assertTrue(item.isFavorite)
    }

    @Test
    fun `texto curto nao busca e fica vazio`() = runTest(dispatcher) {
        val viewModel = SearchViewModel(geocoding, FakeWeatherRepository(), FakeFavoritesRepository(), SavedStateHandle())
        backgroundScope.launch { viewModel.uiState.collect {} }

        viewModel.onQueryChange("S")
        advanceUntilIdle()

        assertTrue(geocoding.queries.isEmpty())
        assertEquals(UiState.Empty, viewModel.uiState.value)
    }

    @Test
    fun `erro da busca vira estado de erro`() = runTest(dispatcher) {
        geocoding.failWith = ErrorType.NoInternet
        val viewModel = SearchViewModel(geocoding, FakeWeatherRepository(), FakeFavoritesRepository(), SavedStateHandle())
        backgroundScope.launch { viewModel.uiState.collect {} }

        viewModel.onQueryChange("Recife")
        advanceUntilIdle()

        assertEquals(UiState.Error(ErrorType.NoInternet), viewModel.uiState.value)
    }

    private class RecordingGeocoding : GeocodingRepository {
        val queries = mutableListOf<String>()
        var failWith: ErrorType? = null

        override suspend fun search(query: String): DataResult<List<City>> {
            queries += query
            failWith?.let { return DataResult.Failure(it) }
            return DataResult.Success(FakeCities.all.filter { it.name.startsWith(query) })
        }
    }
}
