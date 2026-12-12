package com.thebugbusters.noriweatherapp.ai.gemini

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class GeminiKeyValidatorTest {

    private lateinit var server: MockWebServer
    private lateinit var validator: GeminiKeyValidator

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        validator = GeminiKeyValidator(
            client = OkHttpClient(),
            model = "modelo-teste",
            ioDispatcher = Dispatchers.Unconfined,
            baseUrl = server.url("/v1beta/").toString(),
            appHeaders = { mapOf("X-Android-Package" to "com.exemplo") },
        )
    }

    @After
    fun tearDown() {
        server.close()
    }

    @Test
    fun `chave aceita pela API e valida e vai no header`() = runTest {
        server.enqueue(MockResponse.Builder().code(200).body("{}").build())

        assertTrue(validator.isValid(" chave-boa "))

        val request = server.takeRequest()
        assertEquals("GET", request.method)
        assertEquals("/v1beta/models/modelo-teste", request.url.encodedPath)
        assertEquals("chave-boa", request.headers["x-goog-api-key"])
        assertEquals("com.exemplo", request.headers["X-Android-Package"])
        assertFalse(request.url.toString().contains("chave-boa"))
    }

    @Test
    fun `chave recusada e invalida`() = runTest {
        server.enqueue(MockResponse.Builder().code(400).body("{}").build())

        assertFalse(validator.isValid("chave-ruim"))
    }

    @Test
    fun `cota esgotada ainda prova que a chave e valida`() = runTest {
        server.enqueue(MockResponse.Builder().code(429).body("{}").build())

        assertTrue(validator.isValid("chave-sem-cota"))
    }

    @Test
    fun `chave em branco nem chega a API`() = runTest {
        assertFalse(validator.isValid("   "))
        assertEquals(0, server.requestCount)
    }
}
