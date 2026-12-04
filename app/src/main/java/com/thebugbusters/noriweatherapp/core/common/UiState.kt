package com.thebugbusters.noriweatherapp.core.common

/**
 * Estado de uma tela. Toda tela expõe um `StateFlow<UiState<T>>` pelo ViewModel.
 *
 * [Empty] cobre o estado «vazio» da seção 10.4 do requisito (ex.: sem favoritas).
 */
sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>

    data class Success<T>(val data: T, val isStale: Boolean = false) : UiState<T>

    data object Empty : UiState<Nothing>

    data class Error(val type: ErrorType) : UiState<Nothing>
}

/** Converte o resultado da camada de dados em estado de tela. */
fun <T> DataResult<T>.toUiState(isEmpty: (T) -> Boolean = { false }): UiState<T> = when (this) {
    is DataResult.Success -> if (isEmpty(data)) UiState.Empty else UiState.Success(data, isStale)
    is DataResult.Failure -> UiState.Error(error)
}
