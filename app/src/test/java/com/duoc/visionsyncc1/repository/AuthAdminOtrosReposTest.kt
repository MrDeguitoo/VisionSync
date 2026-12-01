package com.duoc.visionsyncc1.repository

import com.duoc.visionsyncc1.data.AppDatabase
import com.duoc.visionsyncc1.data.ConsultaDao
import com.duoc.visionsyncc1.data.ExamenDao
import com.duoc.visionsyncc1.data.PacienteDao
import com.duoc.visionsyncc1.data.UserDao
import com.duoc.visionsyncc1.model.ConsultaEntity
import com.duoc.visionsyncc1.model.PacienteEntity
import com.duoc.visionsyncc1.model.UserEntity
import com.duoc.visionsyncc1.network.CambiarPasswordResponse
import com.duoc.visionsyncc1.network.FhirApi
import com.duoc.visionsyncc1.network.FhirBundle
import com.duoc.visionsyncc1.network.FhirEntry
import com.duoc.visionsyncc1.network.FhirName
import com.duoc.visionsyncc1.network.FhirPatient
import com.duoc.visionsyncc1.network.LoginResponse
import com.duoc.visionsyncc1.network.RecuperarResponse
import com.duoc.visionsyncc1.network.RegistroResponse
import com.duoc.visionsyncc1.network.RestablecerResponse
import com.duoc.visionsyncc1.network.SesionStorage
import com.duoc.visionsyncc1.network.UsuarioDto
import com.duoc.visionsyncc1.network.VisionSyncApi
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class AuthAdminOtrosReposTest {

    @Test
    fun `AuthRepository ejecuta login registro recuperar restablecer perfil y sesion`() = runTest {
        val api = mockk<VisionSyncApi>()
        val storage = mockk<SesionStorage>(relaxed = true)
        val repo = AuthRepository(api, storage)

        coEvery { api.login(any()) } returns LoginResponse("jwt-123", "MEDICO", "Dra. Ana", null)
        val login = repo.login("  MEDICO@visionsync.test ", "demo1234")
        assertTrue(login.isSuccess)
        assertEquals("MEDICO", login.getOrNull()?.rol)
        assertEquals("MEDICO", login.getOrNull()?.toUserEntity()?.rol)
        verify { storage.guardar("jwt-123") }

        coEvery { api.registrar(any()) } returns RegistroResponse(7L, "nuevo@test.cl", "Nuevo", "PACIENTE")
        val reg = repo.registrar("Nuevo@Test.cl", "clave123", "Nuevo")
        assertEquals("nuevo@test.cl", reg.getOrNull()?.email)

        coEvery { api.recuperar(any()) } returns RecuperarResponse("Código enviado")
        assertEquals("Código enviado", repo.recuperar("nuevo@test.cl").getOrNull()?.mensaje)

        coEvery { api.restablecer(any()) } returns RestablecerResponse("Restablecida")
        assertEquals("Restablecida", repo.restablecer("TOK", "nueva123").getOrNull()?.mensaje)

        val dto = UsuarioDto(1L, "medico@test.cl", "Dra. Ana", "MEDICO")
        coEvery { api.obtenerPerfil() } returns dto
        coEvery { api.actualizarPerfil(any()) } returns dto.copy(nombre = "Dra. Ana Editada")
        coEvery { api.cambiarPassword(any()) } returns CambiarPasswordResponse("Actualizada")

        assertEquals("Dra. Ana", repo.obtenerPerfil().getOrNull()?.nombre)
        assertEquals("Dra. Ana Editada", repo.actualizarPerfil("Dra. Ana Editada", "medico@test.cl").getOrNull()?.nombre)
        assertEquals("Actualizada", repo.cambiarPassword("actual", "nueva123").getOrNull()?.mensaje)

        every { storage.leer() } returns "jwt-123" andThen null
        assertTrue(repo.hasActiveSession())
        repo.logout()
        verify { storage.borrar() }
        assertFalse(repo.hasActiveSession())
    }

    @Test
    fun `AdminRepository sincroniza y gestiona CRUD de usuarios y estadisticas`() = runTest {
        val db = mockk<AppDatabase>()
        val userDao = mockk<UserDao>(relaxed = true)
        val examenDao = mockk<ExamenDao>(relaxed = true)
        every { db.userDao() } returns userDao
        every { db.examenDao() } returns examenDao
        val api = mockk<VisionSyncApi>(relaxed = true)
        val repo = AdminRepository(db, api)

        val dto = UsuarioDto(5L, "admin@visionsync.test", "Admin", "ADMINISTRADOR")
        every { userDao.observarTodos() } returns flowOf(listOf(dto.toUserEntity()))
        assertEquals(1, repo.observarUsuarios().first().size)

        coEvery { api.usuarios(any(), any()) } returns listOf(dto)
        assertTrue(repo.sincronizarUsuarios().isSuccess)
        coVerify { userDao.upsert(any()) }

        coEvery { api.crearUsuario(any()) } returns dto
        assertEquals("admin@visionsync.test", repo.crearUsuario("ADMIN@visionsync.test", "123456", "Admin", "ADMINISTRADOR").getOrNull()?.email)

        coEvery { api.actualizarUsuario(5L, any()) } returns dto.copy(nombre = "Admin 2")
        assertEquals("Admin 2", repo.actualizarUsuario(5L, nombre = "Admin 2", email = "admin@visionsync.test").getOrNull()?.nombre)

        assertTrue(repo.eliminarUsuario(5L).isSuccess)
        coVerify { userDao.eliminarPorRemoteId(5L) }

        coEvery { examenDao.obtenerSucursales() } returns listOf("Centro")
        coEvery { examenDao.obtenerProfesionales() } returns listOf("Dr. Soto")
        coEvery { userDao.contarUsuarios() } returns 4
        coEvery { userDao.contarPorRol("MEDICO") } returns 1

        assertEquals(listOf("Centro"), repo.obtenerSucursales())
        assertEquals(listOf("Dr. Soto"), repo.obtenerProfesionales())
        assertEquals(4, repo.contarTotalUsuarios())
        assertEquals(1, repo.contarUsuariosPorRol("MEDICO"))

        val entityConId = UserEntity(id = 9, email = "a@b.cl", passwordHash = "", nombre = "A", rol = "PACIENTE")
        assertEquals(9L, entityConId.toUsuarioDto().id)

        coEvery { api.usuarios(any(), any()) } throws IOException("sin red")
        val fallo = runCatching { repo.sincronizarUsuarios() }
        assertTrue(fallo.isFailure)
    }

    @Test
    fun `FhirRepository ConsultaRepository PacienteRepository y UserRepository funcionan correctamente`() = runTest {
        // FhirRepository
        val fhirApi = mockk<FhirApi>()
        coEvery { fhirApi.pacientes(5) } returns FhirBundle(
            entry = listOf(
                FhirEntry(FhirPatient("p1", listOf(FhirName(listOf("Juan"), "Pérez")), "1985-04-10"))
            )
        )
        val fhirRepo = FhirRepository(fhirApi)
        val pacientesFhir = fhirRepo.obtenerPacientes(5).getOrThrow()
        assertEquals("Juan Pérez", pacientesFhir.first().nombreCompleto)

        coEvery { fhirApi.pacientes(4) } throws IOException("timeout")
        val fhirDemo = FhirRepository(fhirApi, usarRespaldoDemo = true)
        assertEquals(4, fhirDemo.obtenerPacientes(4).getOrThrow().size)

        // ConsultaRepository
        val consultaDao = mockk<ConsultaDao>(relaxed = true)
        val consulta = ConsultaEntity(examenId = 1, usuarioId = 1, accion = "CREADO", estadoAnterior = null, estadoNuevo = "Pendiente", comentario = null, fecha = "2026-11-20", rolUsuario = "TECNOLOGO")
        coEvery { consultaDao.insertar(consulta) } returns 1L
        every { consultaDao.observarPorExamen(1) } returns flowOf(listOf(consulta))
        every { consultaDao.observarPorUsuario(1) } returns flowOf(listOf(consulta))
        every { consultaDao.observarUltimas(10) } returns flowOf(listOf(consulta))
        coEvery { consultaDao.contarTotal() } returns 1
        val consultaRepo = ConsultaRepository(consultaDao)
        assertEquals(1L, consultaRepo.registrar(consulta))
        assertEquals(1, consultaRepo.observarPorExamen(1).first().size)
        assertEquals(1, consultaRepo.observarPorUsuario(1).first().size)
        assertEquals(1, consultaRepo.observarUltimas(10).first().size)
        assertEquals(1, consultaRepo.contarTotal())

        // PacienteRepository
        val pacienteDao = mockk<PacienteDao>(relaxed = true)
        val pac = PacienteEntity("11111111-1", "Paciente Demo")
        every { pacienteDao.observarTodos() } returns flowOf(listOf(pac))
        every { pacienteDao.obtenerPorRut("11111111-1") } returns flowOf(pac)
        val pacienteRepo = PacienteRepository(pacienteDao)
        pacienteRepo.insertar(pac)
        coVerify { pacienteDao.insertar(pac) }
        assertEquals(1, pacienteRepo.observarTodos().first().size)
        assertEquals("Paciente Demo", pacienteRepo.obtenerPorRut("11111111-1").first()?.nombre)

        // Métodos adicionales de UserRepository
        val userDao = mockk<UserDao>(relaxed = true)
        val u = UserEntity(id = 2, email = "u@test.cl", passwordHash = "123", nombre = "U", rol = "PACIENTE")
        coEvery { userDao.obtenerTodos() } returns listOf(u)
        coEvery { userDao.contarUsuarios() } returns 1
        val userRepo = UserRepository(userDao)
        assertEquals(1, userRepo.obtenerTodos().size)
        assertEquals(1, userRepo.contarUsuarios())
        userRepo.actualizar(u)
        userRepo.eliminar(2)
        userRepo.eliminarTodos()
        assertEquals("123", userRepo.hashearContrasena("123"))
        coVerify { userDao.eliminar(2) }
        coVerify { userDao.eliminarTodos() }
    }
}
