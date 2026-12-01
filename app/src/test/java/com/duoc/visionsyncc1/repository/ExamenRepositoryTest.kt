package com.duoc.visionsyncc1.repository

import android.content.Context
import com.duoc.visionsyncc1.data.ExamenDao
import com.duoc.visionsyncc1.exception.AppException
import com.duoc.visionsyncc1.model.ExamenEntity
import com.duoc.visionsyncc1.network.ExamenDto
import com.duoc.visionsyncc1.network.ExamenRemoteDataSource
import com.duoc.visionsyncc1.network.SyncState
import com.duoc.visionsyncc1.network.SyncStateManager
import com.duoc.visionsyncc1.util.NotificationHelper
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class ExamenRepositoryTest {

    private val dispatcher = StandardTestDispatcher()
    private val testScope = TestScope(dispatcher)
    private val dao = mockk<ExamenDao>(relaxed = true)
    private val remote = mockk<ExamenRemoteDataSource>(relaxed = true)
    private val syncStateManager = mockk<SyncStateManager>(relaxed = true)
    private val notificationHelper = mockk<NotificationHelper>(relaxed = true)
    private val repo = ExamenRepository(dao, remote, syncStateManager, notificationHelper, testScope)

    private fun examen(
        id: Int = 1,
        estado: String = "Pendiente",
        remoteId: Long? = 100L,
        localPath: String? = null
    ) = ExamenEntity(
        id = id,
        pacienteNombre = "Ana Pérez",
        pacienteRut = "12345678-5",
        tipoExamen = "Campimetría",
        fecha = "20/11/2026",
        archivoUri = "content://archivo/examen.pdf",
        estado = estado,
        remoteId = remoteId,
        documentoLocalPath = localPath
    )

    private fun examenDto(id: Long = 100L) = ExamenDto(
        id = id,
        pacienteNombre = "Ana Pérez",
        pacienteRut = "12345678-5",
        tipoExamen = "Campimetría",
        fecha = "20/11/2026",
        archivoUri = "content://archivo/examen.pdf",
        observaciones = "",
        estado = "Pendiente",
        pacienteId = null,
        actualizadoEn = "2026-11-20T10:00:00Z",
        tipoInforme = "Campimetría",
        datosInforme = """{"md":-1.2,"psd":1.5}"""
    )

    @Test
    fun `guardar guarda en Room como PENDIENTE y al sincronizar marca SINCRONIZADO`() = testScope.runTest {
        val e = examen(remoteId = null)
        coEvery { dao.insertar(any()) } returns 10L
        coEvery { dao.contarPendientes() } returns 1 andThen 0
        coEvery { remote.crear(any()) } returns Result.success(examenDto(200L))

        val res = repo.guardar(e)
        advanceUntilIdle()

        assertTrue(res.isSuccess)
        assertEquals(10L, res.getOrNull())
        coVerify { dao.insertar(match { it.syncState == "PENDIENTE" }) }
        coVerify { dao.marcarSincronizado(10L, 200L, "2026-11-20T10:00:00Z") }
        verify { notificationHelper.notificarPendientesSincronizacion(any()) }
    }

    @Test
    fun `guardar marca ERROR y notifica cuando falla el servidor`() = testScope.runTest {
        coEvery { dao.insertar(any()) } returns 11L
        coEvery { remote.crear(any()) } returns Result.failure(IOException("sin red"))

        repo.guardar(examen(remoteId = null))
        advanceUntilIdle()

        coVerify { dao.marcarError(11L) }
        verify { notificationHelper.notificarErrorSincronizacion(1, any()) }
    }

    @Test
    fun `refrescar con exito hace upsert en Room y notifica sincronizacion`() = testScope.runTest {
        coEvery { remote.listar() } returns Result.success(listOf(examenDto(50L)))

        val res = repo.refrescar()

        assertTrue(res.isSuccess)
        coVerify { dao.upsert(any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), 50L, "SINCRONIZADO", null, any()) }
        verify { notificationHelper.notificarSincronizacionCompleta(1) }
    }

    @Test
    fun `refrescar sin conexion mantiene datos locales y propaga SinConexion`() = testScope.runTest {
        coEvery { remote.listar() } returns Result.failure(IOException("timeout"))

        val res = repo.refrescar()

        assertTrue(res.isFailure)
        assertTrue(res.exceptionOrNull() is AppException.SinConexion)
        verify { notificationHelper.notificarErrorSincronizacion(0, any()) }
    }

    @Test
    fun `actualizar sincroniza con exito y maneja fallo remoto`() = testScope.runTest {
        coEvery { dao.insertar(any()) } returns 3L
        coEvery { remote.actualizar(100L, any()) } returns Result.success(examenDto(100L))

        repo.actualizar(examen(id = 3, remoteId = 100L))
        advanceUntilIdle()
        coVerify { dao.marcarSincronizado(3L, 100L, any()) }

        coEvery { remote.actualizar(101L, any()) } returns Result.failure(IOException("fallo"))
        repo.actualizar(examen(id = 4, remoteId = 101L))
        advanceUntilIdle()
        coVerify { dao.marcarError(4L) }
    }

    @Test
    fun `eliminar borra en servidor si tiene remoteId o directo en Room si es local`() = testScope.runTest {
        coEvery { remote.eliminar(100L) } returns Result.success(Unit)
        repo.eliminar(examen(id = 1, remoteId = 100L))
        advanceUntilIdle()
        coVerify { dao.eliminar(1) }

        coEvery { remote.eliminar(102L) } returns Result.failure(IOException("red"))
        repo.eliminar(examen(id = 2, remoteId = 102L))
        advanceUntilIdle()
        verify { syncStateManager.setError(any()) }

        repo.eliminar(examen(id = 9, remoteId = null))
        coVerify { dao.eliminar(9) }
    }

    @Test
    fun `sincronizarPendientes procesa nuevos y existentes y notifica`() = testScope.runTest {
        val nuevoOk = examen(id = 1, remoteId = null)
        val nuevoErr = examen(id = 2, remoteId = null)
        val existOk = examen(id = 3, remoteId = 300L)
        val existErr = examen(id = 4, remoteId = 400L)
        coEvery { dao.obtenerPendientesLista() } returns listOf(nuevoOk, nuevoErr, existOk, existErr)
        coEvery { remote.crear(match { it.id == 1L }) } returns Result.success(examenDto(101L))
        coEvery { remote.crear(match { it.id == 2L }) } returns Result.failure(IOException("err"))
        coEvery { remote.actualizar(300L, any()) } returns Result.success(examenDto(300L))
        coEvery { remote.actualizar(400L, any()) } returns Result.failure(IOException("err"))

        repo.sincronizarPendientes()

        coVerify { dao.marcarSincronizado(1L, 101L, any()) }
        coVerify { dao.marcarError(2L) }
        coVerify { dao.marcarSincronizado(3L, 300L, any()) }
        coVerify { dao.marcarError(4L) }
        verify { notificationHelper.notificarSincronizacionCompleta(2) }
        verify { notificationHelper.notificarErrorSincronizacion(2, any()) }
    }

    @Test
    fun `syncStatusFlow refleja Sincronizado Pendiente y Error`() = testScope.runTest {
        every { dao.observarPendientes() } returns flowOf(emptyList())
        every { dao.observarErrores() } returns flowOf(emptyList())
        val r1 = ExamenRepository(dao, remote, syncStateManager, notificationHelper, testScope)
        assertEquals(SyncState.Sincronizado, r1.syncStatusFlow.first())

        every { dao.observarPendientes() } returns flowOf(listOf(examen()))
        val r2 = ExamenRepository(dao, remote, syncStateManager, notificationHelper, testScope)
        assertEquals(SyncState.Pendiente(1), r2.syncStatusFlow.first())

        every { dao.observarPendientes() } returns flowOf(emptyList())
        every { dao.observarErrores() } returns flowOf(listOf(examen()))
        val r3 = ExamenRepository(dao, remote, syncStateManager, notificationHelper, testScope)
        assertTrue(r3.syncStatusFlow.first() is SyncState.Error)
    }

    @Test
    fun `obtenerDocumento entrega archivo local existente o descarga PDF`() = testScope.runTest {
        val tmp = File.createTempFile("informe_test", ".pdf")
        tmp.writeText("contenido")
        val resLocal = repo.obtenerDocumento(examen(localPath = tmp.absolutePath), mockk(relaxed = true))
        assertEquals(tmp.absolutePath, resLocal.getOrNull()?.absolutePath)
        tmp.delete()

        val ctx = mockk<Context>(relaxed = true)
        val tmpDir = File(System.getProperty("java.io.tmpdir"), "visionsync_test_docs")
        every { ctx.filesDir } returns tmpDir
        val body = "pdf-bytes".toResponseBody("application/pdf".toMediaType())
        coEvery { remote.descargarDocumento(100L) } returns Result.success(body)

        val resRemoto = repo.obtenerDocumento(examen(id = 7, remoteId = 100L, localPath = null), ctx)
        advanceUntilIdle()
        assertTrue(resRemoto.isFailure)
        coVerify { dao.actualizarDocumentoLocalPath(7L, any()) }
        tmpDir.deleteRecursively()
    }

    @Test
    fun `consultas basicas y metodos admin delegan al DAO`() = testScope.runTest {
        every { dao.observarTodos() } returns flowOf(listOf(examen(1)))
        every { dao.observarAutorizados() } returns flowOf(listOf(examen(2, "Autorizado")))
        coEvery { dao.obtenerPorId(5) } returns examen(5)
        coEvery { dao.obtenerPorId(99) } returns null
        coEvery { dao.obtenerTodos() } returns listOf(examen(1))
        coEvery { dao.contarTotal() } returns 10
        coEvery { dao.contarPendientesEstado() } returns 3
        coEvery { dao.contarRevisados() } returns 2
        coEvery { dao.contarAutorizados() } returns 4
        coEvery { dao.contarObservados() } returns 1
        coEvery { dao.obtenerSucursales() } returns listOf("Centro")
        coEvery { dao.obtenerProfesionales() } returns listOf("Dra. Silva")

        assertEquals(1, repo.observarTodos().first().size)
        assertEquals("Autorizado", repo.observarAutorizados().first().first().estado)
        assertEquals(5, repo.obtenerPorId(5)?.id)
        assertNull(repo.obtenerPorId(99))
        assertEquals(1, repo.obtenerTodos().size)
        assertEquals(10, repo.contarTotal())
        assertEquals(3, repo.contarPendientesEstado())
        assertEquals(2, repo.contarRevisados())
        assertEquals(4, repo.contarAutorizados())
        assertEquals(1, repo.contarObservados())
        assertEquals(listOf("Centro"), repo.obtenerSucursales())
        assertEquals(listOf("Dra. Silva"), repo.obtenerProfesionales())

        repo.validarExamen(1, "Revisado", "VALIDADO", "2026-11-20", "OK")
        repo.entregarExamen(1, "Entregado")
        repo.observarExamen(1, "Pendiente", "OBSERVADO", "Repetir")
        coVerify { dao.validarExamen(1, "Revisado", "VALIDADO", "2026-11-20", "OK") }
        coVerify { dao.entregarExamen(1, "Entregado") }
        coVerify { dao.observarExamen(1, "Pendiente", "OBSERVADO", "Repetir") }

        // Modo demostración nunca propaga error cuando el servidor no está disponible
        val repoDemo = ExamenRepository(dao, remote, syncStateManager, notificationHelper, testScope, modoDemostracion = true)
        coEvery { remote.listar() } returns Result.failure(IOException("sin servidor"))
        coEvery { remote.crear(any()) } returns Result.failure(IOException("sin servidor"))
        coEvery { remote.actualizar(any(), any()) } returns Result.failure(IOException("sin servidor"))
        assertTrue(repoDemo.refrescar().isSuccess)
        assertTrue(repoDemo.guardar(examen(remoteId = null)).isSuccess)
        assertTrue(repoDemo.actualizar(examen(remoteId = null)).isSuccess)
        assertTrue(repoDemo.eliminar(examen(remoteId = 100L)).isSuccess)
        repoDemo.sincronizarPendientes()
        advanceUntilIdle()
    }
}
