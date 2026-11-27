package ru.golovach.m6z3.presentation

import ru.golovach.m6z3.data.remote.HttpError

sealed interface UiState<out T> {
    data object Idle : UiState<Nothing>
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

fun Throwable.toUserMessage(): String = when (this) {
    is HttpError -> when (code) {
        400, 401 -> "Неверные данные (логин или пароль)"
        403 -> "Доступ запрещён — войдите заново"
        else -> "Ошибка сервера (HTTP $code)"
    }
    is java.net.UnknownHostException, is java.net.ConnectException -> "Нет соединения с интернетом"
    is java.net.SocketTimeoutException -> "Сервер не отвечает"
    else -> message ?: "Неизвестная ошибка"
}
