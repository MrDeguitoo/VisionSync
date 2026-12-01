package com.duoc.visionsyncc1.exception

import retrofit2.HttpException
import java.io.IOException

/**
 * Jerarquía de excepciones propias de la app.
 * Demuestra herencia y polimorfismo (requisito POO del encargo).
 */
sealed class AppException(
    message: String,
    cause: Throwable? = null
) : Exception(message, cause) {

    /** Sin conexión a internet - muestra datos guardados en Room */
    class SinConexion(cause: Throwable? = null) :
        AppException("Sin conexión. Mostrando los datos guardados.", cause)

    /** Sesión expirada (401) - redirigir a login */
    class NoAutorizado : AppException("Tu sesión expiró. Inicia sesión nuevamente.")

    /** Sin permisos para la acción (403) */
    class SinPermiso : AppException("No tienes permiso para esta acción.")

    /** Recurso no encontrado (404) */
    class NoEncontrado(recurso: String) : AppException("No se encontró $recurso.")

    /** Error de validación de datos de entrada */
    class Validacion(mensaje: String) : AppException(mensaje)

    /** Error genérico del servidor (5xx, timeout, etc.) */
    class Servidor(cause: Throwable? = null) :
        AppException("El servidor no está disponible. Intenta más tarde.", cause)
}

/**
 * Extensión para convertir cualquier Throwable a AppException.
 * Centraliza el mapeo de errores de red/HTTP a excepciones de dominio.
 */
fun Throwable.aAppException(): AppException = when (this) {
    is AppException -> this
    is IOException -> AppException.SinConexion(this)
    is HttpException -> when (this.code()) {
        401 -> AppException.NoAutorizado()
        403 -> AppException.SinPermiso()
        404 -> AppException.NoEncontrado("el recurso")
        else -> AppException.Servidor(this)
    }
    else -> AppException.Servidor(this)
}