package com.duoc.visionsyncc1.viewmodel

import com.duoc.visionsyncc1.data.UserDao
import com.duoc.visionsyncc1.model.UserEntity
import com.duoc.visionsyncc1.repository.UserRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.lang.reflect.Proxy

@OptIn(ExperimentalCoroutinesApi::class)
class LoginViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `al cambiar email actualiza el campo y limpia errores`() {
        val viewModel = crearViewModelParaPrueba()

        viewModel.onEmailChange("correo@ejemplo.cl")

        val estado = viewModel.uiState.value
        assertEquals("correo@ejemplo.cl", estado.email)
        assertNull(estado.emailError)
        assertFalse(estado.loginExitoso)
        assertNull(estado.errorGeneral)
    }

    @Test
    fun `intentarLogin con email vacio marca errorEmail y no inicia sesion`() = runTest {
        val viewModel = crearViewModelParaPrueba()

        viewModel.onEmailChange("")
        viewModel.onContrasenaChange("123456")
        viewModel.intentarLogin()
        advanceUntilIdle()

        val estado = viewModel.uiState.value
        assertEquals("El email es obligatorio", estado.emailError)
        assertFalse(estado.loginExitoso)
    }

    @Test
    fun `intentarLogin con contrasena vacia marca errorContrasena y no inicia sesion`() = runTest {
        val viewModel = crearViewModelParaPrueba()

        viewModel.onEmailChange("usuario@correo.cl")
        viewModel.onContrasenaChange("")
        viewModel.intentarLogin()
        advanceUntilIdle()

        val estado = viewModel.uiState.value
        assertEquals("La contraseña no puede estar vacía", estado.contrasenaError)
        assertFalse(estado.loginExitoso)
    }

    @Test
    fun `intentarLogin con credenciales validas marca loginExitoso y guarda usuario`() = runTest {
        val fakeDao = crearDaoFalsoConUsuario(
            email = "ana@visionsync.cl",
            contrasena = "123"
        )
        val repository = UserRepository(fakeDao)
        val viewModel = LoginViewModel(repository)

        viewModel.onEmailChange("ana@visionsync.cl")
        viewModel.onContrasenaChange("123")
        viewModel.intentarLogin()
        advanceUntilIdle()

        val estado = viewModel.uiState.value
        assertTrue(estado.loginExitoso)
        assertNotNull(estado.usuario)
        assertEquals("ana@visionsync.cl", estado.usuario?.email)
        assertNull(estado.emailError)
        assertNull(estado.contrasenaError)
        assertNull(estado.errorGeneral)
    }

    @Test
    fun `limpiarEstadoExito limpia loginExitoso y usuario`() = runTest {
        val fakeDao = crearDaoFalsoConUsuario(
            email = "ana@visionsync.cl",
            contrasena = "123"
        )
        val viewModel = LoginViewModel(UserRepository(fakeDao))

        viewModel.onEmailChange("ana@visionsync.cl")
        viewModel.onContrasenaChange("123")
        viewModel.intentarLogin()
        advanceUntilIdle()

        viewModel.limpiarEstadoExito()

        val estado = viewModel.uiState.value
        assertFalse(estado.loginExitoso)
        assertNull(estado.usuario)
    }

    private fun crearViewModelParaPrueba(): LoginViewModel {
        return LoginViewModel(UserRepository(crearDaoFalsoConUsuario()))
    }

    private fun crearDaoFalsoConUsuario(
        email: String? = null,
        contrasena: String = "123"
    ): UserDao {
        val usuarios = mutableListOf<UserEntity>()
        if (email != null) {
            usuarios.add(
                UserEntity(
                    email = email,
                    passwordHash = contrasena,
                    nombre = "Ana Prueba",
                    rol = "TECNOLOGO"
                )
            )
        }

        return Proxy.newProxyInstance(
            UserDao::class.java.classLoader,
            arrayOf(UserDao::class.java)
        ) { _, method, args ->
            when (method.name) {
                "obtenerPorEmail" -> {
                    val buscado = (args?.firstOrNull() as? String)?.trim()?.lowercase()
                    usuarios.find { it.email.trim().lowercase() == buscado }
                }
                "insertar" -> {
                    (args?.firstOrNull() as? UserEntity)?.let {
                        usuarios.add(it)
                    }
                    Unit
                }
                "eliminarTodos" -> {
                    usuarios.clear()
                    Unit
                }
                "observarTodos" -> flowOf(usuarios.toList())
                else -> null
            }
        } as UserDao
    }
}