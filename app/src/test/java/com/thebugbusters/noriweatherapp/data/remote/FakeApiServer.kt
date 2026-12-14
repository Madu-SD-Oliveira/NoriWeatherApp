package com.thebugbusters.noriweatherapp.data.remote

import com.thebugbusters.noriweatherapp.core.network.createOkHttpClient
import com.thebugbusters.noriweatherapp.core.network.createRetrofit
import mockwebserver3.Dispatcher
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.RecordedRequest
import mockwebserver3.SocketEffect
import okhttp3.HttpUrl
import java.io.Closeable
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.TimeUnit

/**
 * Servidor local que faz o papel da Open-Meteo e do Aviation Weather nos testes de rede.
 *
 * As respostas são separadas por caminho (`/forecast`, `/air-quality`…), porque o repositório
 * chama a previsão e a qualidade do ar em paralelo e a ordem de chegada muda a cada execução.
 * Cada caminho tem uma fila; a última resposta da fila se repete nas chamadas seguintes.
 *
 * O cliente é o do app ([createOkHttpClient], com a nova tentativa do `RetryInterceptor`),
 * só com o tempo limite curto para o teste de timeout não demorar 20 s.
 */
class FakeApiServer : Closeable {

    private val server = MockWebServer()
    private val routes = ConcurrentHashMap<String, ArrayDeque<MockResponse>>()
    private val received = CopyOnWriteArrayList<HttpUrl>()

    init {
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val url = request.url
                received += url
                val queue = routes[url.encodedPath] ?: return MockResponse.Builder().code(404).build()
                return synchronized(queue) { if (queue.size > 1) queue.removeFirst() else queue.first() }
            }
        }
        server.start()
    }

    private val client = createOkHttpClient(enableLogging = false).newBuilder()
        .connectTimeout(TIMEOUT_MS, TimeUnit.MILLISECONDS)
        .readTimeout(TIMEOUT_MS, TimeUnit.MILLISECONDS)
        .build()

    /** Responde [responses] em ordem nas chamadas a [path]. */
    fun on(path: String, vararg responses: MockResponse) {
        routes[path] = ArrayDeque(responses.toList())
    }

    /** Requisições recebidas em [path], na ordem. */
    fun requests(path: String): List<HttpUrl> = received.filter { it.encodedPath == path }

    fun <T> api(service: Class<T>): T =
        createRetrofit(server.url("/").toString(), client).create(service)

    override fun close() {
        server.close()
    }

    companion object {
        const val TIMEOUT_MS = 300L

        fun json(body: String, code: Int = 200): MockResponse =
            MockResponse.Builder().code(code).addHeader("Content-Type", "application/json").body(body).build()

        fun status(code: Int): MockResponse = MockResponse.Builder().code(code).build()

        /** O servidor aceita a conexão e nunca responde: o cliente estoura o tempo limite. */
        fun noResponse(): MockResponse = MockResponse.Builder().onResponseStart(SocketEffect.Stall).build()
    }
}
