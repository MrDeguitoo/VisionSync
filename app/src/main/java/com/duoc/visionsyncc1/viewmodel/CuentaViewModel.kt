package com.duoc.visionsyncc1.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.duoc.visionsyncc1.exception.AppException
import com.duoc.visionsyncc1.exception.aAppException
import com.duoc.visionsyncc1.model.UserEntity
import com.duoc.visionsyncc1.repository.AuthRepository
import com.duoc.visionsyncc1.repository.UserRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CuentaUiState(
    val nombre: String = "",
    val email: String = "",
    val password: String = "",
    val confirmarPassword: String = "",
    val rol: String = "PACIENTE",
    val tokenRecuperacion: String = "",
    val passwordActual: String = "",
    val nombreError: String? = null,
    val emailError: String? = null,
    val passwordError: String? = null,
    val confirmarError: String? = null,
    val tokenError: String? = null,
    val passwordActualError: String? = null,
    val cargando: Boolean = false,
    val mensajeExito: String? = null,
    val errorGeneral: String? = null,
    val operacionCompletada: Boolean = false
)

/**
 * ViewModel para Registro de Usuarios, Recuperación de Contraseña y Modificación de Perfil.
 * Desacopla todas las validaciones de la UI y opera contra el backend con respaldo local offline.
 */
class CuentaViewModel(
    private val authRepository: AuthRepository,
    private val userRepository: UserRepository? = null
) : ViewModel() {

    private val emailRegex = Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")

    private val _uiState = MutableStateFlow(CuentaUiState())
    val uiState: StateFlow<CuentaUiState> = _uiState.asStateFlow()

    fun onNombreChange(valor: String) {
        _uiState.update { it.copy(nombre = valor, nombreError = null, errorGeneral = null, mensajeExito = null) }
    }

    fun onEmailChange(valor: String) {
        _uiState.update { it.copy(email = valor, emailError = null, errorGeneral = null, mensajeExito = null) }
    }

    fun onPasswordChange(valor: String) {
        _uiState.update { it.copy(password = valor, passwordError = null, errorGeneral = null, mensajeExito = null) }
    }

    fun onConfirmarPasswordChange(valor: String) {
        _uiState.update { it.copy(confirmarPassword = valor, confirmarError = null, errorGeneral = null, mensajeExito = null) }
    }

    fun onRolChange(valor: String) {
        _uiState.update { it.copy(rol = valor) }
    }

    fun onTokenRecuperacionChange(valor: String) {
        _uiState.update { it.copy(tokenRecuperacion = valor, tokenError = null, errorGeneral = null, mensajeExito = null) }
    }

    fun onPasswordActualChange(valor: String) {
        _uiState.update { it.copy(passwordActual = valor, passwordActualError = null, errorGeneral = null, mensajeExito = null) }
    }

    fun inicializarPerfil(usuario: UserEntity?) {
        if (usuario != null) {
            _uiState.update {
                it.copy(
                    nombre = usuario.nombre,
                    email = usuario.email,
                    rol = usuario.rol,
                    mensajeExito = null,
                    errorGeneral = null
                )
            }
        }
    }

    fun registrarUsuario() {
        val s = _uiState.value
        val errNombre = if (s.nombre.isBlank()) "El nombre completo es obligatorio" else null
        val errEmail = validarEmail(s.email)
        val errPass = if (s.password.length < 6) "La contraseña debe tener al menos 6 caracteres" else null
        val errConf = if (s.confirmarPassword != s.password) "Las contraseñas no coinciden" else null

        if (errNombre != null || errEmail != null || errPass != null || errConf != null) {
            _uiState.update {
                it.copy(
                    nombreError = errNombre,
                    emailError = errEmail,
                    passwordError = errPass,
                    confirmarError = errConf,
                    operacionCompletada = false
                )
            }
            return
        }

        _uiState.update { it.copy(cargando = true, errorGeneral = null, mensajeExito = null) }
        viewModelScope.launch {
            val emailLimpio = s.email.trim().lowercase()
            val result = authRepository.registrar(emailLimpio, s.password, s.nombre.trim(), s.rol)
            result.onSuccess {
                userRepository?.guardar(
                    UserEntity(email = emailLimpio, passwordHash = s.password, nombre = s.nombre.trim(), rol = s.rol)
                )
                _uiState.update {
                    it.copy(
                        cargando = false,
                        mensajeExito = "Cuenta creada correctamente para $emailLimpio",
                        operacionCompletada = true
                    )
                }
            }.onFailure { err ->
                val appEx = err.aAppException()
                if (appEx is AppException.SinConexion && userRepository != null) {
                    val existente = userRepository.obtenerPorEmail(emailLimpio)
                    if (existente != null) {
                        _uiState.update {
                            it.copy(cargando = false, emailError = "Ya existe un usuario registrado con este email")
                        }
                    } else {
                        userRepository.guardar(
                            UserEntity(email = emailLimpio, passwordHash = s.password, nombre = s.nombre.trim(), rol = s.rol)
                        )
                        _uiState.update {
                            it.copy(
                                cargando = false,
                                mensajeExito = "Cuenta registrada en modo sin conexión. Ya puedes iniciar sesión.",
                                operacionCompletada = true
                            )
                        }
                    }
                } else {
                    _uiState.update { it.copy(cargando = false, errorGeneral = appEx.message) }
                }
            }
        }
    }

    fun solicitarRecuperacion() {
        val s = _uiState.value
        val errEmail = validarEmail(s.email)
        if (errEmail != null) {
            _uiState.update { it.copy(emailError = errEmail) }
            return
        }

        _uiState.update { it.copy(cargando = true, errorGeneral = null, mensajeExito = null) }
        viewModelScope.launch {
            val emailLimpio = s.email.trim().lowercase()
            val result = authRepository.recuperar(emailLimpio)
            result.onSuccess { resp ->
                _uiState.update {
                    it.copy(cargando = false, mensajeExito = resp.mensaje)
                }
            }.onFailure { err ->
                val appEx = err.aAppException()
                if (appEx is AppException.SinConexion) {
                    _uiState.update {
                        it.copy(
                            cargando = false,
                            mensajeExito = "Modo demostración sin conexión: usa el código DEMO-2026 para restablecer tu contraseña."
                        )
                    }
                } else {
                    _uiState.update { it.copy(cargando = false, errorGeneral = appEx.message) }
                }
            }
        }
    }

    fun restablecerContrasena() {
        val s = _uiState.value
        val errToken = if (s.tokenRecuperacion.isBlank()) "Ingresa el código de recuperación" else null
        val errPass = if (s.password.length < 6) "La nueva contraseña debe tener al menos 6 caracteres" else null
        if (errToken != null || errPass != null) {
            _uiState.update { it.copy(tokenError = errToken, passwordError = errPass) }
            return
        }

        _uiState.update { it.copy(cargando = true, errorGeneral = null, mensajeExito = null) }
        viewModelScope.launch {
            val result = authRepository.restablecer(s.tokenRecuperacion.trim(), s.password)
            result.onSuccess { resp ->
                _uiState.update {
                    it.copy(cargando = false, mensajeExito = resp.mensaje, operacionCompletada = true)
                }
            }.onFailure { err ->
                val appEx = err.aAppException()
                if (appEx is AppException.SinConexion && userRepository != null && s.email.isNotBlank()) {
                    val usuarioLocal = userRepository.obtenerPorEmail(s.email.trim().lowercase())
                    if (usuarioLocal != null) {
                        userRepository.actualizar(usuarioLocal.copy(passwordHash = s.password))
                        _uiState.update {
                            it.copy(
                                cargando = false,
                                mensajeExito = "Contraseña actualizada localmente.",
                                operacionCompletada = true
                            )
                        }
                    } else {
                        _uiState.update { it.copy(cargando = false, errorGeneral = "No se encontró el usuario local") }
                    }
                } else {
                    _uiState.update { it.copy(cargando = false, errorGeneral = appEx.message) }
                }
            }
        }
    }

    fun guardarPerfil(usuarioActual: UserEntity?, onUsuarioActualizado: (UserEntity) -> Unit = {}) {
        val s = _uiState.value
        val errNombre = if (s.nombre.isBlank()) "El nombre no puede estar vacío" else null
        val errEmail = validarEmail(s.email)
        if (errNombre != null || errEmail != null) {
            _uiState.update { it.copy(nombreError = errNombre, emailError = errEmail) }
            return
        }

        _uiState.update { it.copy(cargando = true, errorGeneral = null, mensajeExito = null) }
        viewModelScope.launch {
            val emailLimpio = s.email.trim().lowercase()
            val nombreLimpio = s.nombre.trim()
            val result = authRepository.actualizarPerfil(nombre = nombreLimpio, email = emailLimpio)
            result.onSuccess { dto ->
                val actualizado = UserEntity(
                    id = usuarioActual?.id ?: dto.id.toInt(),
                    email = dto.email,
                    passwordHash = usuarioActual?.passwordHash ?: "",
                    nombre = dto.nombre,
                    rol = dto.rol
                )
                userRepository?.actualizar(actualizado)
                onUsuarioActualizado(actualizado)
                _uiState.update {
                    it.copy(cargando = false, mensajeExito = "Perfil actualizado correctamente")
                }
            }.onFailure { err ->
                val appEx = err.aAppException()
                if (appEx is AppException.SinConexion && usuarioActual != null) {
                    val actualizado = usuarioActual.copy(nombre = nombreLimpio, email = emailLimpio)
                    userRepository?.actualizar(actualizado)
                    onUsuarioActualizado(actualizado)
                    _uiState.update {
                        it.copy(cargando = false, mensajeExito = "Perfil guardado localmente (sin conexión)")
                    }
                } else {
                    _uiState.update { it.copy(cargando = false, errorGeneral = appEx.message) }
                }
            }
        }
    }

    fun cambiarContrasenaPerfil(usuarioActual: UserEntity? = null) {
        val s = _uiState.value
        val errActual = if (s.passwordActual.isBlank()) "Ingresa tu contraseña actual" else null
        val errNueva = if (s.password.length < 6) "La nueva contraseña debe tener al menos 6 caracteres" else null
        if (errActual != null || errNueva != null) {
            _uiState.update { it.copy(passwordActualError = errActual, passwordError = errNueva) }
            return
        }

        _uiState.update { it.copy(cargando = true, errorGeneral = null, mensajeExito = null) }
        viewModelScope.launch {
            val result = authRepository.cambiarPassword(s.passwordActual, s.password)
            result.onSuccess { resp ->
                _uiState.update {
                    it.copy(cargando = false, passwordActual = "", password = "", mensajeExito = resp.mensaje)
                }
            }.onFailure { err ->
                val appEx = err.aAppException()
                if (appEx is AppException.SinConexion && usuarioActual != null && userRepository != null) {
                    userRepository.actualizar(usuarioActual.copy(passwordHash = s.password))
                    _uiState.update {
                        it.copy(
                            cargando = false,
                            passwordActual = "",
                            password = "",
                            mensajeExito = "Contraseña actualizada localmente"
                        )
                    }
                } else {
                    _uiState.update { it.copy(cargando = false, errorGeneral = appEx.message) }
                }
            }
        }
    }

    private fun validarEmail(email: String): String? = when {
        email.isBlank() -> "El email es obligatorio"
        !emailRegex.matches(email.trim()) -> "Formato de email inválido"
        else -> null
    }
}
