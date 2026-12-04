package com.thebugbusters.noriweatherapp.core.common

import kotlinx.serialization.SerializationException
import retrofit2.HttpException
import java.io.IOException
import java.io.InterruptedIOException
import java.net.UnknownHostException

enum class ErrorType { NoInternet, Timeout, NotFound, Server, Unknown }

/** Traduz exceções de rede e de parsing para os tipos de erro exibidos ao usuário. */
fun Throwable.toErrorType(): ErrorType = when (this) {
    // SocketTimeoutException e o timeout de chamada do OkHttp herdam de InterruptedIOException.
    is InterruptedIOException -> ErrorType.Timeout
    is UnknownHostException -> ErrorType.NoInternet
    is HttpException -> when (code()) {
        404 -> ErrorType.NotFound
        in 500..599 -> ErrorType.Server
        else -> ErrorType.Unknown
    }
    // JSON inesperado: a API mudou ou respondeu algo que não esperamos.
    is SerializationException -> ErrorType.Unknown
    is IOException -> ErrorType.NoInternet
    else -> ErrorType.Unknown
}
