package com.thebugbusters.noriweatherapp.di

import android.content.Context
import android.location.LocationManager
import com.thebugbusters.noriweatherapp.ai.gemini.AndroidAppIdentity
import com.thebugbusters.noriweatherapp.feature.chat.ChatViewModel
import io.mockk.every
import io.mockk.mockk
import org.junit.After
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.test.KoinTest
import org.koin.test.get

class DiModulesTest : KoinTest {

    @After
    fun tearDown() {
        stopKoin()
    }

    @Test
    fun `androidAppIdentity is registered in Koin`() {
        val mockContext = mockk<Context>(relaxed = true)
        startKoin {
            androidContext(mockContext)
            modules(appModules)
        }

        val identity: AndroidAppIdentity = get()
        assertNotNull(identity)
    }

    @Test
    fun `ChatViewModel can be resolved from Koin`() {
        val mockLocationManager = mockk<LocationManager>(relaxed = true)
        val mockContext = mockk<Context>(relaxed = true) {
            every { getSystemService(Context.LOCATION_SERVICE) } returns mockLocationManager
            every { getSystemService(LocationManager::class.java) } returns mockLocationManager
        }
        startKoin {
            androidContext(mockContext)
            modules(appModules)
        }

        val viewModel: ChatViewModel = get()
        assertNotNull(viewModel)
    }
}
