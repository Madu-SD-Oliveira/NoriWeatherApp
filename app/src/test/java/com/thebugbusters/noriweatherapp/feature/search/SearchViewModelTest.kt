package com.thebugbusters.noriweatherapp.feature.search

import androidx.lifecycle.SavedStateHandle
import com.thebugbusters.noriweatherapp.core.common.DataResult
import com.thebugbusters.noriweatherapp.core.common.ErrorType
import com.thebugbusters.noriweatherapp.R
import com.thebugbusters.noriweatherapp.core.common.UiState
import com.thebugbusters.noriweatherapp.core.common.uiText
import com.thebugbusters.noriweatherapp.data.fake.FakeCities
import com.thebugbusters.noriweatherapp.data.fake.FakeFavoritesRepository
import com.thebugbusters.noriweatherapp.data.fake.FakeLocationRepository
import com.thebugbusters.noriweatherapp.data.fake.FakeSettingsRepository
import com.thebugbusters.noriweatherapp.data.fake.FakeWeatherRepository
import com.thebugbusters.noriweatherapp.domain.model.City
import com.thebugbusters.noriweatherapp.domain.model.CurrentSnapshot
import com.thebugbusters.noriweatherapp.domain.model.SuggestedCities
import com.thebugbusters.noriweatherapp.domain.model.Weather
import com.thebugbusters.noriweatherapp.domain.model.WeatherCondition
import com.thebugbusters.noriweatherapp.domain.repository.GeocodingRepository
import com.thebugbusters.noriweatherapp.domain.repository.WeatherRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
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
import java.time.LocalDateTime

/**
 * Exemplo de teste de ViewModel sem Turbine: o StateFlow é coletado em `backgroundScope`
 * e o tempo virtual do `runTest` controla o debounce.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class SearchViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val geocoding = RecordingGeocoding()
    private val location = FakeLocationRepository()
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
    fun `digitar rapido busca so o ultimo texto`() = runTest(dispatcher) {
        val viewModel = SearchViewModel(geocoding, FakeWeatherRepository(), FakeFavoritesRepository(), location, settings, SavedStateHandle())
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
        val viewModel = SearchViewModel(geocoding, FakeWeatherRepository(), FakeFavoritesRepository(), location, settings, SavedStateHandle())
        backgroundScope.launch { viewModel.uiState.collect {} }

        viewModel.onQueryChange("São Paulo")
        advanceUntilIdle()

        val item = (viewModel.uiState.value as UiState.Success).data.results.single()
        assertTrue(item.isFavorite)
    }

    @Test
    fun `texto curto nao busca e mostra as capitais sugeridas`() = runTest(dispatcher) {
        val viewModel = SearchViewModel(geocoding, FakeWeatherRepository(), FakeFavoritesRepository(), location, settings, SavedStateHandle())
        backgroundScope.launch { viewModel.uiState.collect {} }

        viewModel.onQueryChange("S")
        advanceUntilIdle()

        assertTrue(geocoding.queries.isEmpty())
        val names = (viewModel.uiState.value as UiState.Success).data.results.map { it.city.name }
        assertEquals(SuggestedCities.map { it.name }, names)
    }

    @Test
    fun `erro da busca vira estado de erro`() = runTest(dispatcher) {
        geocoding.failWith = ErrorType.NoInternet
        val viewModel = SearchViewModel(geocoding, FakeWeatherRepository(), FakeFavoritesRepository(), location, settings, SavedStateHandle())
        backgroundScope.launch { viewModel.uiState.collect {} }

        viewModel.onQueryChange("Recife")
        advanceUntilIdle()

        assertEquals(UiState.Error(ErrorType.NoInternet), viewModel.uiState.value)
    }

    @Test
    fun `cidade inexistente vira estado vazio`() = runTest(dispatcher) {
        geocoding.results = emptyList()
        val viewModel = SearchViewModel(geocoding, FakeWeatherRepository(), FakeFavoritesRepository(), location, settings, SavedStateHandle())
        backgroundScope.launch { viewModel.uiState.collect {} }

        viewModel.onQueryChange("Cidade inexistente")
        advanceUntilIdle()

        assertEquals(UiState.Empty, viewModel.uiState.value)
    }

    @Test
    fun `filtro de chuva mostra so as cidades com chuva`() = runTest(dispatcher) {
        val recife = FakeCities.all.first { it.name == "Recife" }
        geocoding.results = listOf(FakeCities.SaoPaulo, recife)
        val weather = ScriptedWeather(
            mapOf(
                FakeCities.SaoPaulo.id to WeatherCondition.CLEAR,
                recife.id to WeatherCondition.DRIZZLE,
            ),
        )
        val viewModel = SearchViewModel(geocoding, weather, FakeFavoritesRepository(), location, settings, SavedStateHandle())
        backgroundScope.launch { viewModel.uiState.collect {} }

        viewModel.onQueryChange("cidade")
        viewModel.selectFilter(SearchFilter.RAIN)
        advanceUntilIdle()

        val results = (viewModel.uiState.value as UiState.Success).data.results
        assertEquals(listOf("Recife"), results.map { it.city.name })

        viewModel.selectFilter(SearchFilter.CLOUDY)
        advanceUntilIdle()
        assertEquals(UiState.Empty, viewModel.uiState.value)

        viewModel.selectFilter(SearchFilter.ALL)
        advanceUntilIdle()
        assertEquals(2, (viewModel.uiState.value as UiState.Success).data.results.size)
    }

    @Test
    fun `favoritar nao refaz a requisicao nem apaga a temperatura`() = runTest(dispatcher) {
        val weather = ScriptedWeather(emptyMap())
        val viewModel = SearchViewModel(geocoding, weather, FakeFavoritesRepository(emptyList()), location, settings, SavedStateHandle())
        val states = mutableListOf<UiState<SearchUiState>>()
        backgroundScope.launch { viewModel.uiState.collect { states += it } }

        viewModel.onQueryChange("São Paulo")
        advanceUntilIdle()
        val before = (viewModel.uiState.value as UiState.Success).data.results.single()
        val callsBefore = weather.calls
        states.clear()

        viewModel.toggleFavorite(before)
        advanceUntilIdle()

        assertEquals(callsBefore, weather.calls)
        val after = states.map { (it as UiState.Success).data.results.single() }
        assertTrue(after.isNotEmpty())
        assertTrue(after.all { it.temperature == 20 })
        val final = (viewModel.uiState.value as UiState.Success).data.results.single()
        assertTrue(final.isFavorite)
        assertEquals(20, final.temperature)
    }

    @Test
    fun `excecao na previsao mostra as cidades sem temperatura`() = runTest(dispatcher) {
        val weather = ScriptedWeather(emptyMap(), throwError = true)
        val viewModel = SearchViewModel(geocoding, weather, FakeFavoritesRepository(), location, settings, SavedStateHandle())
        backgroundScope.launch { viewModel.uiState.collect {} }

        viewModel.onQueryChange("São Paulo")
        advanceUntilIdle()

        val item = (viewModel.uiState.value as UiState.Success).data.results.single()
        assertEquals(null, item.temperature)
        assertEquals(null, item.condition)
    }

    @Test
    fun `filtro escolhido sobrevive a recriacao do processo`() = runTest(dispatcher) {
        val handle = SavedStateHandle()
        SearchViewModel(geocoding, FakeWeatherRepository(), FakeFavoritesRepository(), location, settings, handle)
            .selectFilter(SearchFilter.SUNNY)

        val restored = SearchViewModel(geocoding, FakeWeatherRepository(), FakeFavoritesRepository(), location, settings, handle)

        assertEquals(SearchFilter.SUNNY, restored.selectedFilter.value)
    }

    @Test
    fun `local atual coloca a cidade do aparelho no topo sem repetir`() = runTest(dispatcher) {
        val recife = FakeCities.all.first { it.name == "Recife" }
        location.city = recife
        val viewModel = SearchViewModel(geocoding, FakeWeatherRepository(), FakeFavoritesRepository(), location, settings, SavedStateHandle())
        backgroundScope.launch { viewModel.uiState.collect {} }
        advanceUntilIdle()

        viewModel.toggleCurrentLocation()
        advanceUntilIdle()

        val results = (viewModel.uiState.value as UiState.Success).data.results
        assertEquals(recife.id, results.first().city.id)
        assertTrue(results.first().isCurrentLocation)
        assertEquals(1, results.count { it.city.id == recife.id })
        assertTrue(viewModel.isCurrentLocationSelected.value)

        viewModel.toggleCurrentLocation()
        advanceUntilIdle()
        assertEquals(SuggestedCities.first().id, (viewModel.uiState.value as UiState.Success).data.results.first().city.id)
    }

    @Test
    fun `local atual sem cidade desliga o chip e avisa`() = runTest(dispatcher) {
        location.city = null
        val viewModel = SearchViewModel(geocoding, FakeWeatherRepository(), FakeFavoritesRepository(), location, settings, SavedStateHandle())

        viewModel.toggleCurrentLocation()
        advanceUntilIdle()

        assertEquals(false, viewModel.isCurrentLocationSelected.value)
        assertEquals(LocationMessage.UNAVAILABLE, viewModel.locationMessage.value)
        viewModel.onLocationMessageShown()
        assertEquals(null, viewModel.locationMessage.value)
    }

    @Test
    fun `permissao negada mantem o chip desligado e avisa`() = runTest(dispatcher) {
        val viewModel = SearchViewModel(geocoding, FakeWeatherRepository(), FakeFavoritesRepository(), location, settings, SavedStateHandle())

        viewModel.onLocationPermissionDenied()

        assertEquals(false, viewModel.isCurrentLocationSelected.value)
        assertEquals(LocationMessage.PERMISSION_DENIED, viewModel.locationMessage.value)
    }

    @Test
    fun `resumo prioriza a chuva e depois a condicao do ceu`() {
        val noon = LocalDateTime.of(2026, 12, 9, 12, 0)
        fun snapshot(condition: WeatherCondition, rainStartHour: Int? = null) =
            CurrentSnapshot(20.0, condition, isDay = true, localTime = noon, rainStartHour = rainStartHour)

        assertEquals(uiText(R.string.search_summary_raining), snapshot(WeatherCondition.DRIZZLE).summary())
        assertEquals(uiText(R.string.search_summary_rain_at, 17), snapshot(WeatherCondition.CLEAR, rainStartHour = 17).summary())
        assertEquals(uiText(R.string.search_summary_rain_now), snapshot(WeatherCondition.CLOUDY, rainStartHour = 12).summary())
        assertEquals(uiText(R.string.search_summary_partly_cloudy), snapshot(WeatherCondition.PARTLY_CLOUDY).summary())
    }

    @Test
    fun `tocar numa cidade a escolhe e o local atual volta ao automatico`() = runTest(dispatcher) {
        val viewModel = SearchViewModel(geocoding, FakeWeatherRepository(), FakeFavoritesRepository(), location, settings, SavedStateHandle())
        val recife = FakeCities.all.first { it.name == "Recife" }

        viewModel.selectCity(CitySearchItem(city = recife))
        advanceUntilIdle()
        assertEquals(recife, settings.preferences.first().selectedCity)

        viewModel.selectCity(CitySearchItem(city = FakeCities.SaoPaulo, isCurrentLocation = true))
        advanceUntilIdle()
        assertEquals(null, settings.preferences.first().selectedCity)
    }

    @Test
    fun `busca mostra regiao e pais para diferenciar homonimos e sugestoes nao`() = runTest(dispatcher) {
        val lisboaPt = City(2267057, "Lisboa", "Lisboa", "Portugal", 38.71667, -9.13333)
        val lisboaBr = City(3458449, "Lisboa", "Paraíba", "Brasil", -7.0, -36.0)
        geocoding.results = listOf(lisboaPt, lisboaBr)
        val viewModel = SearchViewModel(geocoding, FakeWeatherRepository(), FakeFavoritesRepository(), location, settings, SavedStateHandle())
        backgroundScope.launch { viewModel.uiState.collect {} }
        advanceUntilIdle()

        assertTrue((viewModel.uiState.value as UiState.Success).data.results.all { it.place == null })

        viewModel.onQueryChange("Lisboa")
        advanceUntilIdle()

        val places = (viewModel.uiState.value as UiState.Success).data.results.map { it.place }
        assertEquals(listOf("Lisboa, Portugal", "Paraíba, Brasil"), places)
    }

    private class ScriptedWeather(
        private val conditions: Map<Long, WeatherCondition>,
        private val throwError: Boolean = false,
    ) : WeatherRepository {
        var calls = 0

        override fun observeWeather(city: City): Flow<DataResult<Weather>> = emptyFlow()

        override suspend fun currentConditions(cities: List<City>): DataResult<Map<Long, CurrentSnapshot>> {
            calls++
            if (throwError) throw IllegalStateException("resposta inválida")
            return DataResult.Success(
                cities.associate { city ->
                    city.id to CurrentSnapshot(20.0, conditions[city.id] ?: WeatherCondition.CLOUDY, isDay = true)
                },
            )
        }
    }

    private class RecordingGeocoding : GeocodingRepository {
        val queries = mutableListOf<String>()
        var failWith: ErrorType? = null
        var results: List<City>? = null

        override suspend fun search(query: String): DataResult<List<City>> {
            queries += query
            failWith?.let { return DataResult.Failure(it) }
            return DataResult.Success(results ?: FakeCities.all.filter { it.name.startsWith(query) })
        }
    }
}
