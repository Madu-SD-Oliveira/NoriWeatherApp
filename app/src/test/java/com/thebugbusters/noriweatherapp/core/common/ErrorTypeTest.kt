package com.thebugbusters.noriweatherapp.core.common

import kotlinx.serialization.SerializationException
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

class ErrorTypeTest {

    @Test
    fun `sem DNS vira NoInternet`() {
        assertEquals(ErrorType.NoInternet, UnknownHostException().toErrorType())
    }

    @Test
    fun `outras falhas de IO viram NoInternet`() {
        assertEquals(ErrorType.NoInternet, IOException("reset").toErrorType())
    }

    @Test
    fun `timeout de socket vira Timeout`() {
        assertEquals(ErrorType.Timeout, SocketTimeoutException().toErrorType())
    }

    @Test
    fun `http 404 vira NotFound e 5xx vira Server`() {
        assertEquals(ErrorType.NotFound, httpError(404).toErrorType())
        assertEquals(ErrorType.Server, httpError(503).toErrorType())
        assertEquals(ErrorType.Unknown, httpError(429).toErrorType())
    }

    @Test
    fun `json inesperado vira Unknown`() {
        assertEquals(ErrorType.Unknown, SerializationException("campo faltando").toErrorType())
    }

    @Test
    fun `runCatchingData converte excecao em Failure`() = kotlinx.coroutines.test.runTest {
        val result = runCatchingData<Int> { throw UnknownHostException() }
        assertEquals(DataResult.Failure(ErrorType.NoInternet), result)
    }

    private fun httpError(code: Int) =
        HttpException(Response.error<Any>(code, "".toResponseBody()))
}
