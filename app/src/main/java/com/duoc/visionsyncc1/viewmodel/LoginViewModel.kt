package com.duoc.visionsyncc1.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.duoc.visionsyncc1.model.UserEntity
import com.duoc.visionsyncc1.repository.AuthRepository
import com.duoc.visionsyncc1.repository.UserRepository
import com.duoc.visionsyncc1.repository.toUserEntity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LoginUiState(
    val email: String = "",
    val contrasena: String = "",
    val emailError: String? = null,
    val contrasenaError: String? = null,
    val loginExitoso: Boolean = false,
    val errorGeneral: String? = null,
    val usuario: UserEntity? = null
)

class LoginViewModel(
    private val authRepository: AuthRepository,
    private val userRepository: UserRepository? = null
) : ViewModel() {

    private val emailRegex = Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")

    private val usuariosDemoRespaldo = listOf(
        UserEntity(1, "tecnologo@visionsync.test", "demo1234", "Tecnólogo Médico Demo", "TECNOLOGO"),
        UserEntity(2, "medico@visionsync.test", "demo1234", "Dr. Médico Oftalmólogo Demo", "MEDICO"),
        UserEntity(3, "paciente@visionsync.test", "demo1234", "Paciente Ficticio Uno", "PACIENTE"),
        UserEntity(4, "admin@visionsync.test", "demo1234", "Administrador Demo", "ADMINISTRADOR"),
        UserEntity(5, "jduarte@gmail.com", "123456", "José Duarte", "TECNOLOGO"),
        UserEntity(6, "mgarcia@gmail.com", "123456", "María García", "MEDICO"),
        UserEntity(7, "pperez@gmail.com", "123456", "Pedro Pérez", "PACIENTE"),
        UserEntity(8, "admin@visionsync.cl", "123456", "Administrador", "ADMINISTRADOR")
    )

    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    fun onEmailChange(valor: String) {
        _uiState.update {
            it.copy(email = valor, emailError = null, loginExitoso = false, errorGeneral = null)
        }
    }

    fun onContrasenaChange(valor: String) {
        _uiState.update {
            it.copy(contrasena = valor, contrasenaError = null, loginExitoso = false, errorGeneral = null)
        }
    }

    fun intentarLogin() {
        val estadoActual = _uiState.value
        var hayError = false

        val errorEmail = if (estadoActual.email.isBlank()) {
            hayError = true
            "El email es obligatorio"
        } else if (!emailRegex.matches(estadoActual.email.trim())) {
            hayError = true
            "Formato de email inválido"
        } else null

        val errorContrasena = if (estadoActual.contrasena.isBlank()) {
            hayError = true
            "La contraseña no puede estar vacía"
        } else null

        if (hayError) {
            _uiState.update {
                it.copy(
                    emailError = errorEmail,
                    contrasenaError = errorContrasena,
                    loginExitoso = false
                )
            }
            return
        }

        viewModelScope.launch {
            val emailNormalizado = estadoActual.email.trim().lowercase()
            val result = authRepository.login(estadoActual.email.trim(), estadoActual.contrasena)

            result.onSuccess { loginResult ->
                _uiState.update {
                    it.copy(
                        loginExitoso = true,
                        usuario = loginResult.toUserEntity(),
                        errorGeneral = null
                    )
                }
            }.onFailure { e ->
                if (userRepository != null) {
                    val local = userRepository.obtenerPorEmail(emailNormalizado)
                    if (local != null) {
                        if (userRepository.verificarContrasena(estadoActual.contrasena, local.passwordHash)) {
                            _uiState.update {
                                it.copy(loginExitoso = true, usuario = local, errorGeneral = null)
                            }
                        } else {
                            _uiState.update {
                                it.copy(contrasenaError = "Contraseña incorrecta", loginExitoso = false)
                            }
                        }
                        return@launch
                    }

                    val demo = usuariosDemoRespaldo.find { it.email == emailNormalizado }
                    if (demo != null) {
                        if (demo.passwordHash == estadoActual.contrasena) {
                            _uiState.update {
                                it.copy(loginExitoso = true, usuario = demo, errorGeneral = null)
                            }
                        } else {
                            _uiState.update {
                                it.copy(contrasenaError = "Contraseña incorrecta", loginExitoso = false)
                            }
                        }
                        return@launch
                    }

                    _uiState.update {
                        it.copy(
                            emailError = "Usuario no registrado. Usa un perfil de prueba o crea una cuenta.",
                            loginExitoso = false
                        )
                    }
                    return@launch
                }

                _uiState.update {
                    it.copy(
                        errorGeneral = "Error de conexión: ${e.message}",
                        loginExitoso = false
                    )
                }
            }
        }
    }

    fun limpiarEstadoExito() {
        _uiState.update { it.copy(loginExitoso = false, usuario = null) }
    }
}
