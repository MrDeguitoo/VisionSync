package com.duoc.visionsyncc1.viewmodel

import com.duoc.visionsyncc1.model.UserEntity
import com.duoc.visionsyncc1.repository.AuthRepository
import com.duoc.visionsyncc1.repository.LoginResult
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class LoginViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    private val loginResult = LoginResult(
        token = "test-token",
        rol = "MEDICO",
        nombre = "Médico Ficticio",
        pacienteId = 1L
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `login con campos vacios muestra errores y no consulta el repositorio`() = runTest(dispatcher) {
        // Dado: un formulario vacío
        val repo = mockk<AuthRepository>()
        val vm = LoginViewModel(repo)

        // Cuando: se intenta entrar
        vm.intentarLogin()

        // Entonces: hay un error por campo y nunca se consultó al repositorio
        val s = vm.uiState.value
        assertEquals("El email es obligatorio", s.emailError)
        assertEquals("La contraseña no puede estar vacía", s.contrasenaError)
        assertFalse(s.loginExitoso)
        coVerify(exactly = 0) { repo.login(any(), any()) }
    }

    @Test
    fun `login con email de formato invalido muestra error de formato`() = runTest(dispatcher) {
        // Dado: un email mal escrito y una contraseña
        val repo = mockk<AuthRepository>()
        val vm = LoginViewModel(repo)
        vm.onEmailChange("correo-malo")
        vm.onContrasenaChange("demo1234")

        // Cuando
        vm.intentarLogin()

        // Entonces: error de formato en el email, sin error de contraseña
        val s = vm.uiState.value
        assertEquals("Formato de email inválido", s.emailError)
        assertNull(s.contrasenaError)
        coVerify(exactly = 0) { repo.login(any(), any()) }
    }

    @Test
    fun `login con usuario inexistente muestra error general`() = runTest(dispatcher) {
        // Dado: un repositorio que devuelve error (usuario no encontrado)
        // El ViewModel pasa el email tal cual (trim pero no lowercase), el lowercasing lo hace el AuthRepository
        val repo = mockk<AuthRepository>()
        coEvery { repo.login("Nadie@VisionSync.test", "demo1234") } returns Result.failure(Exception("Usuario no encontrado"))
        val vm = LoginViewModel(repo)
        vm.onEmailChange("Nadie@VisionSync.test")
        vm.onContrasenaChange("demo1234")

        // Cuando
        vm.intentarLogin()
        advanceUntilIdle()

        // Entonces: error general y login no exitoso
        val s = vm.uiState.value
        assertTrue(s.errorGeneral?.contains("Error de conexión") == true)
        assertFalse(s.loginExitoso)
    }

    @Test
    fun `login con contrasena incorrecta muestra error general`() = runTest(dispatcher) {
        // Dado: un repositorio que devuelve error (contraseña incorrecta)
        val repo = mockk<AuthRepository>()
        coEvery { repo.login("medico@visionsync.test", "mala") } returns Result.failure(Exception("Credenciales inválidas"))
        val vm = LoginViewModel(repo)
        vm.onEmailChange("medico@visionsync.test")
        vm.onContrasenaChange("mala")

        // Cuando
        vm.intentarLogin()
        advanceUntilIdle()

        // Entonces
        val s = vm.uiState.value
        assertTrue(s.errorGeneral?.contains("Error de conexión") == true)
        assertFalse(s.loginExitoso)
        assertNull(s.usuario)
    }

    @Test
    fun `login con credenciales correctas es exitoso y entrega el usuario`() = runTest(dispatcher) {
        // Dado: un usuario que existe y una contraseña correcta
        val repo = mockk<AuthRepository>()
        coEvery { repo.login("Medico@VisionSync.test", "demo1234") } returns Result.success(loginResult)
        val vm = LoginViewModel(repo)
        vm.onEmailChange("Medico@VisionSync.test")
        vm.onContrasenaChange("demo1234")

        // Cuando
        vm.intentarLogin()
        advanceUntilIdle()

        // Entonces: login exitoso con el usuario correcto
        val s = vm.uiState.value
        assertTrue(s.loginExitoso)
        assertEquals("Médico Ficticio", s.usuario?.nombre)
        assertEquals("MEDICO", s.usuario?.rol)
        assertNull(s.errorGeneral)
    }

    @Test
    fun `al escribir en un campo se borra su error`() = runTest(dispatcher) {
        // Dado: un formulario vacío que ya mostró errores
        val vm = LoginViewModel(mockk())
        vm.intentarLogin()

        // Cuando: el usuario escribe en cada campo
        vm.onEmailChange("a")
        vm.onContrasenaChange("b")

        // Entonces: los errores desaparecen
        assertNull(vm.uiState.value.emailError)
        assertNull(vm.uiState.value.contrasenaError)
    }

    @Test
    fun `limpiarEstadoExito quita el exito y el usuario`() = runTest(dispatcher) {
        // Dado: un login exitoso
        val repo = mockk<AuthRepository>()
        coEvery { repo.login("medico@visionsync.test", "demo1234") } returns Result.success(loginResult)
        val vm = LoginViewModel(repo)
        vm.onEmailChange("medico@visionsync.test")
        vm.onContrasenaChange("demo1234")
        vm.intentarLogin()
        advanceUntilIdle()
        assertTrue(vm.uiState.value.loginExitoso)

        // Cuando
        vm.limpiarEstadoExito()

        // Entonces
        assertFalse(vm.uiState.value.loginExitoso)
        assertNull(vm.uiState.value.usuario)
    }
}