package com.thebugbusters.noriweatherapp.domain.city

import com.thebugbusters.noriweatherapp.data.fake.FakeCities
import com.thebugbusters.noriweatherapp.data.fake.FakeLocationRepository
import com.thebugbusters.noriweatherapp.data.fake.FakeSettingsRepository
import com.thebugbusters.noriweatherapp.domain.model.City
import com.thebugbusters.noriweatherapp.domain.model.DefaultCity
import com.thebugbusters.noriweatherapp.domain.repository.LocationRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class ActiveCityResolverTest {

    private val recife = FakeCities.all.first { it.name == "Recife" }
    private val manaus = FakeCities.all.first { it.name == "Manaus" }

    @Test
    fun `cidade escolhida vence a localizacao`() = runTest {
        val settings = FakeSettingsRepository().apply { setSelectedCity(recife) }
        val resolver = ActiveCityResolver(settings, FakeLocationRepository(manaus))

        assertEquals(recife, resolver.current())
    }

    @Test
    fun `sem escolha usa a localizacao do aparelho`() = runTest {
        val resolver = ActiveCityResolver(FakeSettingsRepository(), FakeLocationRepository(manaus))

        assertEquals(manaus, resolver.current())
    }

    @Test
    fun `sem escolha e sem localizacao usa Sao Paulo`() = runTest {
        val resolver = ActiveCityResolver(FakeSettingsRepository(), FakeLocationRepository(city = null))

        assertEquals(DefaultCity, resolver.current())
    }

    @Test
    fun `erro na localizacao cai na cidade padrao`() = runTest {
        val failing = object : LocationRepository {
            override suspend fun currentCity(): City? = throw SecurityException("permissão revogada")
        }
        val resolver = ActiveCityResolver(FakeSettingsRepository(), failing)

        assertEquals(DefaultCity, resolver.current())
    }

    @Test
    fun `voltar ao automatico deixa de usar a cidade escolhida`() = runTest {
        val settings = FakeSettingsRepository().apply { setSelectedCity(recife) }
        val resolver = ActiveCityResolver(settings, FakeLocationRepository(manaus))

        settings.setSelectedCity(null)

        assertEquals(manaus, resolver.current())
    }
}
