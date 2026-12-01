package com.duoc.visionsyncc1.repository

import com.duoc.visionsyncc1.model.UserEntity
import com.duoc.visionsyncc1.network.CambiarPasswordRequest
import com.duoc.visionsyncc1.network.CambiarPasswordResponse
import com.duoc.visionsyncc1.network.LoginRequest
import com.duoc.visionsyncc1.network.LoginResponse
import com.duoc.visionsyncc1.network.RecuperarRequest
import com.duoc.visionsyncc1.network.RecuperarResponse
import com.duoc.visionsyncc1.network.RegistroRequest
import com.duoc.visionsyncc1.network.RegistroResponse
import com.duoc.visionsyncc1.network.RestablecerRequest
import com.duoc.visionsyncc1.network.RestablecerResponse
import com.duoc.visionsyncc1.network.SesionStorage
import com.duoc.visionsyncc1.network.UsuarioDto
import com.duoc.visionsyncc1.network.VisionSyncApi
import com.duoc.visionsyncc1.network.ActualizarPerfilRequest
import kotlin.runCatching

/**
 * Repositorio de autenticación - Login real contra backend.
 * Reemplaza el login local con contraseñas en Room.
 */
class AuthRepository(
    private val api: VisionSyncApi,
    private val sesionStorage: SesionStorage
) {

    /**
     * Login contra el backend.
     * Guarda el token cifrado y devuelve rol, nombre y pacienteId.
     */
    suspend fun login(email: String, password: String): Result<LoginResult> = runCatching {
        val request = LoginRequest(email = email.trim().lowercase(), password = password)
        val response = api.login(request)

        // Guardar token cifrado
        sesionStorage.guardar(response.token)

        LoginResult(
            token = response.token,
            rol = response.rol,
            nombre = response.nombre,
            pacienteId = response.pacienteId
        )
    }

    /**
     * Registro de nuevo usuario.
     */
    suspend fun registrar(email: String, password: String, nombre: String, rol: String = "PACIENTE"): Result<RegistroResult> = runCatching {
        val request = RegistroRequest(email = email.trim().lowercase(), password = password, nombre = nombre, rol = rol)
        val response = api.registrar(request)

        RegistroResult(
            id = response.id,
            email = response.email,
            nombre = response.nombre,
            rol = response.rol
        )
    }

    /**
     * Solicitar recuperación de contraseña (envía email con token).
     */
    suspend fun recuperar(email: String): Result<RecuperarResult> = runCatching {
        val request = RecuperarRequest(email = email.trim().lowercase())
        val response = api.recuperar(request)

        RecuperarResult(mensaje = response.mensaje)
    }

    /**
     * Restablecer contraseña con token recibido por email.
     */
    suspend fun restablecer(token: String, password: String): Result<RestablecerResult> = runCatching {
        val request = RestablecerRequest(token = token, password = password)
        val response = api.restablecer(request)

        RestablecerResult(mensaje = response.mensaje)
    }

    /**
     * Obtener perfil del usuario autenticado.
     */
    suspend fun obtenerPerfil(): Result<UsuarioDto> = runCatching {
        api.obtenerPerfil()
    }

    /**
     * Actualizar perfil del usuario autenticado (nombre, email).
     */
    suspend fun actualizarPerfil(nombre: String? = null, email: String? = null): Result<UsuarioDto> = runCatching {
        val request = ActualizarPerfilRequest(nombre = nombre, email = email?.trim()?.lowercase())
        api.actualizarPerfil(request)
    }

    /**
     * Cambiar contraseña del usuario autenticado.
     */
    suspend fun cambiarPassword(passwordActual: String, passwordNuevo: String): Result<CambiarPasswordResult> = runCatching {
        val request = CambiarPasswordRequest(passwordActual = passwordActual, passwordNuevo = passwordNuevo)
        val response = api.cambiarPassword(request)

        CambiarPasswordResult(mensaje = response.mensaje)
    }

    /**
     * Cerrar sesión: borra el token y navega al login.
     */
    fun logout() {
        sesionStorage.borrar()
    }

    /**
     * Verifica si hay una sesión activa (token guardado).
     */
    fun hasActiveSession(): Boolean = sesionStorage.leer() != null
}

data class LoginResult(
    val token: String,
    val rol: String,
    val nombre: String,
    val pacienteId: Long?
)

data class RegistroResult(
    val id: Long,
    val email: String,
    val nombre: String,
    val rol: String
)

data class RecuperarResult(
    val mensaje: String
)

data class RestablecerResult(
    val mensaje: String
)

data class CambiarPasswordResult(
    val mensaje: String
)

/**
 * Mapeo de LoginResult a UserEntity para compatibilidad con navegación existente
 */
fun LoginResult.toUserEntity(): UserEntity = UserEntity(
    id = 0, // Se asignará al obtener del backend si es necesario
    email = "", // No viene en login response, se puede obtener aparte
    passwordHash = "", // Ya no se guarda en la app
    nombre = nombre,
    rol = rol
)