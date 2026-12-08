package com.thebugbusters.noriweatherapp.core.common

import kotlinx.coroutines.CancellationException

/**
 * Resultado da camada de dados. Não depende de UI: o ViewModel converte com [toUiState].
 *
 * [Success.isStale] marca dados vindos do cache com mais de 30 minutos.
 * [Success.refreshFailed] marca dados do cache entregues porque a atualização pela rede falhou.
 */
sealed interface DataResult<out T> {
    data class Success<T>(
        val data: T,
        val isStale: Boolean = false,
        val refreshFailed: Boolean = false,
    ) : DataResult<T>

    data class Failure(val error: ErrorType) : DataResult<Nothing>
}

/**
 * Executa [block] convertendo exceções em [DataResult.Failure].
 * Cancelamento de corrotina é sempre repassado, nunca engolido.
 */
suspend inline fun <T> runCatchingData(crossinline block: suspend () -> T): DataResult<T> =
    try {
        DataResult.Success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Throwable) {
        DataResult.Failure(e.toErrorType())
    }

/** Transforma o dado de sucesso, mantendo `isStale`, `refreshFailed` e as falhas como estão. */
inline fun <T, R> DataResult<T>.map(transform: (T) -> R): DataResult<R> = when (this) {
    is DataResult.Success -> DataResult.Success(transform(data), isStale, refreshFailed)
    is DataResult.Failure -> this
}
