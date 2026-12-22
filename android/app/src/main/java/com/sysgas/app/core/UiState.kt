package com.sysgas.app.core

import kotlinx.coroutines.CancellationException

/** Estado de una carga de datos en pantalla. */
sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

/**
 * Igual que runCatching, pero deja pasar la cancelación de corrutinas
 * (si no, una pantalla cerrada podría seguir "fallando" y mostrar errores falsos).
 */
inline fun <T> runCatchingCancellable(block: () -> T): Result<T> =
    try {
        Result.success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

/** Mensaje claro para el usuario según el tipo de error. */
fun Throwable.toUserMessage(fallback: String = "Algo salió mal. Intenta de nuevo."): String {
    val name = this::class.simpleName.orEmpty()
    return when {
        this is UserFacingException -> message ?: fallback
        name.contains("UnknownHost") || name.contains("ConnectException") || name.contains("HttpRequestTimeout") ||
            name.contains("SocketTimeout") || name.contains("IOException") ->
            "Sin conexión. Revisa tu internet e intenta de nuevo."
        else -> fallback
    }
}

/** Error cuyo mensaje ya está escrito para el usuario. */
class UserFacingException(message: String) : Exception(message)
