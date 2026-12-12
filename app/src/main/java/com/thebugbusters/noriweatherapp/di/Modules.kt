package com.thebugbusters.noriweatherapp.di

import androidx.room.Room
import com.thebugbusters.noriweatherapp.AppViewModel
import com.thebugbusters.noriweatherapp.BuildConfig
import com.thebugbusters.noriweatherapp.ai.AiAssistant
import com.thebugbusters.noriweatherapp.ai.FallbackAssistant
import com.thebugbusters.noriweatherapp.ai.RuleBasedAssistant
import com.thebugbusters.noriweatherapp.ai.WeatherContextBuilder
import com.thebugbusters.noriweatherapp.ai.gemini.AndroidAppIdentity
import com.thebugbusters.noriweatherapp.ai.gemini.GeminiAssistant
import com.thebugbusters.noriweatherapp.auth.AuthRepository
import com.thebugbusters.noriweatherapp.auth.GuestAuthRepository
import com.thebugbusters.noriweatherapp.auth.SessionManager
import com.thebugbusters.noriweatherapp.core.common.AppDispatchers
import com.thebugbusters.noriweatherapp.core.network.AviationWeather
import com.thebugbusters.noriweatherapp.core.network.NetworkJson
import com.thebugbusters.noriweatherapp.core.network.OpenMeteo
import com.thebugbusters.noriweatherapp.core.network.createOkHttpClient
import com.thebugbusters.noriweatherapp.core.network.createRetrofit
import com.thebugbusters.noriweatherapp.data.local.AppDatabase
import com.thebugbusters.noriweatherapp.data.local.dao.ApiKeyDao
import com.thebugbusters.noriweatherapp.data.remote.api.AirQualityApi
import com.thebugbusters.noriweatherapp.data.remote.api.GeocodingApi
import com.thebugbusters.noriweatherapp.data.remote.api.MetarApi
import com.thebugbusters.noriweatherapp.data.remote.api.WeatherApi
import com.thebugbusters.noriweatherapp.data.repository.DataStoreSettingsRepository
import com.thebugbusters.noriweatherapp.data.repository.AndroidLocationRepository
import com.thebugbusters.noriweatherapp.data.repository.GeocodingRepositoryImpl
import com.thebugbusters.noriweatherapp.data.repository.RoomFavoritesRepository
import com.thebugbusters.noriweatherapp.data.repository.StationReadingsSource
import com.thebugbusters.noriweatherapp.data.repository.WeatherRepositoryImpl
import com.thebugbusters.noriweatherapp.data.repository.settingsDataStore
import com.thebugbusters.noriweatherapp.domain.repository.FavoritesRepository
import com.thebugbusters.noriweatherapp.domain.city.ActiveCityResolver
import com.thebugbusters.noriweatherapp.domain.model.City
import com.thebugbusters.noriweatherapp.domain.repository.LocationRepository
import com.thebugbusters.noriweatherapp.domain.repository.GeocodingRepository
import com.thebugbusters.noriweatherapp.domain.repository.SettingsRepository
import com.thebugbusters.noriweatherapp.domain.repository.WeatherRepository
import com.thebugbusters.noriweatherapp.feature.chat.ChatViewModel
import com.thebugbusters.noriweatherapp.feature.details.WeatherDetailsViewModel
import com.thebugbusters.noriweatherapp.feature.favorites.FavoritesViewModel
import com.thebugbusters.noriweatherapp.feature.home.HomeViewModel
import com.thebugbusters.noriweatherapp.feature.search.SearchViewModel
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.core.qualifier.named
import org.koin.dsl.module
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import java.util.concurrent.TimeUnit

/** Nomes dos clientes Retrofit, um por host da Open-Meteo. */
object RetrofitQualifiers {
    val Forecast = named("forecast")
    val AirQuality = named("airQuality")
    val Geocoding = named("geocoding")
    val AviationWeather = named("aviationWeather")
}

val coreModule = module {
    single { AppDispatchers() }
    single { NetworkJson }
}

val networkModule = module {
    single { createOkHttpClient(enableLogging = BuildConfig.DEBUG) }
    single(RetrofitQualifiers.Forecast) { createRetrofit(OpenMeteo.FORECAST_BASE_URL, get(), get()) }
    single(RetrofitQualifiers.AirQuality) { createRetrofit(OpenMeteo.AIR_QUALITY_BASE_URL, get(), get()) }
    single(RetrofitQualifiers.Geocoding) { createRetrofit(OpenMeteo.GEOCODING_BASE_URL, get(), get()) }
    single(RetrofitQualifiers.AviationWeather) { createRetrofit(AviationWeather.BASE_URL, get(), get()) }

    single<WeatherApi> { get<Retrofit>(RetrofitQualifiers.Forecast).create(WeatherApi::class.java) }
    single<AirQualityApi> { get<Retrofit>(RetrofitQualifiers.AirQuality).create(AirQualityApi::class.java) }
    single<GeocodingApi> { get<Retrofit>(RetrofitQualifiers.Geocoding).create(GeocodingApi::class.java) }
    single<MetarApi> { get<Retrofit>(RetrofitQualifiers.AviationWeather).create(MetarApi::class.java) }
}

val databaseModule = module {
    single {
        Room.databaseBuilder(androidContext(), AppDatabase::class.java, AppDatabase.NAME)
            .fallbackToDestructiveMigration(true)
            .build()
    }
    single { get<AppDatabase>().favoriteCityDao() }
    single { get<AppDatabase>().weatherCacheDao() }
    single { get<AppDatabase>().chatMessageDao() }
    single { get<AppDatabase>().apiKeyDao() }
}

val authModule = module {
    single<AuthRepository> { GuestAuthRepository() }
    singleOf(::SessionManager)
}

/**
 * Repositórios reais: previsão e busca na Open-Meteo, favoritas no Room, preferências no
 * DataStore e localização pelo LocationManager do sistema.
 */
val dataModule = module {
    single { StationReadingsSource(get()) }
    single<WeatherRepository> { WeatherRepositoryImpl(get(), get(), get(), get(), stations = get()) }
    single<GeocodingRepository> { GeocodingRepositoryImpl(get(), get()) }
    single<FavoritesRepository> { RoomFavoritesRepository(get(), get()) }
    single<LocationRepository> { AndroidLocationRepository(androidContext(), get(), get()) }
    singleOf(::ActiveCityResolver)
    single<SettingsRepository> { DataStoreSettingsRepository(androidContext().settingsDataStore, get()) }
}

/**
 * Com `GEMINI_API_KEY` no `local.properties` ou chave salva pelo usuário no Room,
 * o chat usa o Gemini e cai para as regras se ele falhar. Sem chave, usa só as regras.
 */
val aiModule = module {
    single { AndroidAppIdentity(androidContext()) }
    single<AiAssistant> {
        val rules = RuleBasedAssistant()
        val identity = get<AndroidAppIdentity>()
        val apiKeyDao = get<ApiKeyDao>()
        val sessionManager = get<SessionManager>()
        val gemini = GeminiAssistant(
            // Respostas em streaming demoram mais que a Open-Meteo para começar.
            client = get<OkHttpClient>().newBuilder()
                .readTimeout(GEMINI_READ_TIMEOUT_SECONDS, TimeUnit.SECONDS)
                .build(),
            json = get(),
            apiKeyProvider = {
                apiKeyDao.getKey(sessionManager.currentOwnerId())?.trim()?.takeIf { it.isNotEmpty() }
                    ?: BuildConfig.GEMINI_API_KEY.takeIf { it.isNotBlank() }
            },
            model = BuildConfig.GEMINI_MODEL,
            ioDispatcher = get<AppDispatchers>().io,
            appHeaders = { identity.headers },
        )
        FallbackAssistant(primary = gemini, fallback = rules)
    }
    singleOf(::WeatherContextBuilder)
}

private const val GEMINI_READ_TIMEOUT_SECONDS = 30L

val viewModelModule = module {
    viewModelOf(::AppViewModel)
    viewModelOf(::HomeViewModel)
    // A cidade vem da rota dos Detalhes: `koinViewModel { parametersOf(city) }`.
    viewModel { (city: City) -> WeatherDetailsViewModel(city = city, weatherRepository = get()) }
    viewModelOf(::SearchViewModel)
    viewModelOf(::FavoritesViewModel)
    viewModelOf(::ChatViewModel)
}

val appModules = listOf(
    coreModule,
    networkModule,
    databaseModule,
    authModule,
    dataModule,
    aiModule,
    viewModelModule,
)
