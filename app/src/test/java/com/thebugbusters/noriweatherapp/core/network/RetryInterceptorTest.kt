package com.thebugbusters.noriweatherapp.core.network

import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

class RetryInterceptorTest {

    private lateinit var server: MockWebServer
    private val client = OkHttpClient.Builder().addInterceptor(RetryInterceptor(maxRetries = 1)).build()

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
    }

    @After
    fun tearDown() {
        server.close()
    }

    @Test
    fun `GET com 500 tenta de novo e devolve o sucesso`() {
        server.enqueue(MockResponse.Builder().code(500).build())
        server.enqueue(MockResponse.Builder().code(200).body("ok").build())

        val response = client.newCall(Request.Builder().url(server.url("/")).build()).execute()

        assertEquals(200, response.code)
        assertEquals("ok", response.body.string())
        assertEquals(2, server.requestCount)
    }

    @Test
    fun `GET tenta so uma vez a mais`() {
        repeat(3) { server.enqueue(MockResponse.Builder().code(503).build()) }

        val response = client.newCall(Request.Builder().url(server.url("/")).build()).execute()

        assertEquals(503, response.code)
        assertEquals(2, server.requestCount)
    }

    @Test
    fun `POST nao e repetido`() {
        server.enqueue(MockResponse.Builder().code(500).build())
        server.enqueue(MockResponse.Builder().code(200).build())

        val request = Request.Builder().url(server.url("/")).post("{}".toRequestBody()).build()
        val response = client.newCall(request).execute()

        assertEquals(500, response.code)
        assertEquals(1, server.requestCount)
    }
}
