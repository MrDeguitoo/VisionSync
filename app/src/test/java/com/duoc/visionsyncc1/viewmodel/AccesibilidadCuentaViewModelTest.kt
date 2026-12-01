package com.duoc.visionsyncc1.viewmodel

import com.duoc.visionsyncc1.model.UserEntity
import com.duoc.visionsyncc1.network.UsuarioDto
import com.duoc.visionsyncc1.repository.AuthRepository
import com.duoc.visionsyncc1.repository.CambiarPasswordResult
import com.duoc.visionsyncc1.repository.RecuperarResult
import com.duoc.visionsyncc1.repository.RegistroResult
import com.duoc.visionsyncc1.repository.RestablecerResult
import com.duoc.visionsyncc1.repository.UserRepository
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
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class AccesibilidadCuentaViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `AccesibilidadViewModel respeta limites 0_8 a 1_6 y persiste cambios`() {
        var ultimaGuardada = 0f
        val vm = AccesibilidadViewModel(escalaInicial = 1.0f, onGuardarEscala = { ultimaGuardada = it })

        vm.aumentarFuente()
        assertEquals(1.1f, vm.escalaFuente.value, 0.01f)
        assertEquals(1.1f, ultimaGuardada, 0.01f)

        vm.fijarEscala(3.0f)
        assertEquals(1.6f, vm.escalaFuente.value, 0.01f)

        vm.fijarEscala(0.2f)
        assertEquals(0.8f, vm.escalaFuente.value, 0.01f)

        vm.disminuirFuente()
        assertEquals(0.8f, vm.escalaFuente.value, 0.01f)

        vm.restablecerFuente()
        assertEquals(1.0f, vm.escalaFuente.value, 0.01f)

        vm.alternarModoOscuro(false)
        assertEquals(true, vm.modoOscuro.value)
        vm.alternarModoOscuro(true)
        assertEquals(false, vm.modoOscuro.value)
    }

    @Test
    fun `CuentaViewModel valida registro y soporta exito online y respaldo offline`() = runTest(dispatcher) {
        val auth = mockk<AuthRepository>()
        val userRepo = mockk<UserRepository>(relaxed = true)
        val vm = CuentaViewModel(auth, userRepo)

        // Validación de campos vacíos / inválidos
        vm.registrarUsuario()
        assertNotNull(vm.uiState.value.nombreError)
        assertNotNull(vm.uiState.value.emailError)
        assertNotNull(vm.uiState.value.passwordError)

        vm.onNombreChange("Paciente Nuevo")
        vm.onEmailChange("nuevo@visionsync.test")
        vm.onPasswordChange("demo1234")
        vm.onConfirmarPasswordChange("otra")
        vm.registrarUsuario()
        assertNotNull(vm.uiState.value.confirmarError)

        // Éxito online
        coEvery { auth.registrar(any(), any(), any(), any()) } returns Result.success(
            RegistroResult(10L, "nuevo@visionsync.test", "Paciente Nuevo", "PACIENTE")
        )
        vm.onConfirmarPasswordChange("demo1234")
        vm.onRolChange("PACIENTE")
        vm.registrarUsuario()
        advanceUntilIdle()
        assertTrue(vm.uiState.value.operacionCompletada)

        // Respaldo offline cuando no hay red
        coEvery { auth.registrar(any(), any(), any(), any()) } returns Result.failure(IOException("sin red"))
        coEvery { userRepo.obtenerPorEmail("offline@visionsync.test") } returns null
        vm.onEmailChange("offline@visionsync.test")
        vm.registrarUsuario()
        advanceUntilIdle()
        assertTrue(vm.uiState.value.operacionCompletada)
        coVerify { userRepo.guardar(match { it.email == "offline@visionsync.test" }) }
    }

    @Test
    fun `CuentaViewModel soporta recuperar restablecer y editar perfil`() = runTest(dispatcher) {
        val auth = mockk<AuthRepository>()
        val userRepo = mockk<UserRepository>(relaxed = true)
        val vm = CuentaViewModel(auth, userRepo)
        val usuarioBase = UserEntity(1, "medico@visionsync.test", "demo1234", "Médico", "MEDICO")

        vm.inicializarPerfil(usuarioBase)
        assertEquals("Médico", vm.uiState.value.nombre)

        coEvery { auth.recuperar("medico@visionsync.test") } returns Result.success(RecuperarResult("Enviado"))
        vm.solicitarRecuperacion()
        advanceUntilIdle()
        assertEquals("Enviado", vm.uiState.value.mensajeExito)

        coEvery { auth.restablecer("CODIGO", "nueva123") } returns Result.success(RestablecerResult("OK"))
        vm.onTokenRecuperacionChange("CODIGO")
        vm.onPasswordChange("nueva123")
        vm.restablecerContrasena()
        advanceUntilIdle()
        assertTrue(vm.uiState.value.operacionCompletada)

        coEvery { auth.actualizarPerfil(any(), any()) } returns Result.success(
            UsuarioDto(1L, "medico@visionsync.test", "Dra. Editada", "MEDICO")
        )
        var actualizado: UserEntity? = null
        vm.onNombreChange("Dra. Editada")
        vm.guardarPerfil(usuarioBase) { actualizado = it }
        advanceUntilIdle()
        assertEquals("Dra. Editada", actualizado?.nombre)

        coEvery { auth.cambiarPassword("demo1234", "nueva123") } returns Result.success(CambiarPasswordResult("Clave cambiada"))
        vm.onPasswordActualChange("demo1234")
        vm.onPasswordChange("nueva123")
        vm.cambiarContrasenaPerfil(usuarioBase)
        advanceUntilIdle()
        assertEquals("Clave cambiada", vm.uiState.value.mensajeExito)
    }

    @Test
    fun `LoginViewModel usa respaldo local en Room cuando el backend no tiene conexion`() = runTest(dispatcher) {
        val auth = mockk<AuthRepository>()
        val userRepo = mockk<UserRepository>()
        val localUser = UserEntity(1, "medico@visionsync.test", "demo1234", "Médico Local", "MEDICO")

        coEvery { auth.login(any(), any()) } returns Result.failure(IOException("sin red"))
        coEvery { userRepo.obtenerPorEmail("medico@visionsync.test") } returns localUser
        every { userRepo.verificarContrasena("demo1234", "demo1234") } returns true

        val vm = LoginViewModel(auth, userRepo)
        vm.onEmailChange("medico@visionsync.test")
        vm.onContrasenaChange("demo1234")
        vm.intentarLogin()
        advanceUntilIdle()

        assertTrue(vm.uiState.value.loginExitoso)
        assertEquals("MEDICO", vm.uiState.value.usuario?.rol)
        assertNull(vm.uiState.value.errorGeneral)
        vm.limpiarEstadoExito()
        assertFalse(vm.uiState.value.loginExitoso)
    }
}
