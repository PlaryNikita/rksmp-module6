package ru.golovach.m6z2.presentation

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

fun Throwable.toUserMessage(): String = when (this) {
    is java.net.UnknownHostException, is java.net.ConnectException -> "Нет соединения с сервером"
    is java.net.SocketTimeoutException -> "Сервер не отвечает (таймаут)"
    else -> message ?: "Неизвестная ошибка"
}
