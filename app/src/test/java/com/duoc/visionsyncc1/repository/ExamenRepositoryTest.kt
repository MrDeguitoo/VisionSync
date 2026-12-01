package com.duoc.visionsyncc1.repository

import com.duoc.visionsyncc1.data.ExamenDao
import com.duoc.visionsyncc1.model.ExamenEntity
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ExamenRepositoryTest {

    private val dao = mockk<ExamenDao>(relaxed = true)
    private val remote = mockk<com.duoc.visionsyncc1.network.ExamenRemoteDataSource>(relaxed = true)
    private val syncStateManager = mockk<com.duoc.visionsyncc1.network.SyncStateManager>(relaxed = true)
    private val notificationHelper = mockk<com.duoc.visionsyncc1.util.NotificationHelper>(relaxed = true)
    private val repo = ExamenRepository(dao, remote, syncStateManager, notificationHelper)

    private fun examen(id: Int = 1, estado: String = "Pendiente", remoteId: Long? = 100L) = ExamenEntity(
        id = id,
        pacienteNombre = "Ana Pérez",
        pacienteRut = "12345678-5",
        tipoExamen = "Campimetría",
        fecha = "20/11/2026",
        archivoUri = "content://archivo/examen.pdf",
        estado = estado,
        remoteId = remoteId
    )

    private fun examenDto(id: Long = 100L): com.duoc.visionsyncc1.network.ExamenDto {
        return com.duoc.visionsyncc1.network.ExamenDto(
            id = id,
            pacienteNombre = "Ana Pérez",
            pacienteRut = "12345678-5",
            tipoExamen = "Campimetría",
            fecha = "20/11/2026",
            archivoUri = "content://archivo/examen.pdf",
            observaciones = "",
            estado = "Pendiente",
            actualizadoEn = "2026-11-20T10:00:00Z",
            tipoInforme = null,
            datosInforme = null
        )
    }

    @Test
    fun `guardar envia el examen al DAO una sola vez`() = runTest {
        // Dado: un DAO simulado que acepta insertar
        val e = examen()
        coEvery { dao.insertar(any()) } returns 1L
        // Mock remote.crear para la corrutina en background
        coEvery { remote.crear(any()) } returns Result.success(examenDto())

        // Cuando: se guarda desde el repositorio
        repo.guardar(e)

        // Entonces: el DAO recibió exactamente ese examen
        coVerify(exactly = 1) { dao.insertar(e) }
    }

    @Test
    fun `observarTodos entrega la lista que emite el DAO`() = runTest {
        // Dado: un DAO que emite dos exámenes
        val lista = listOf(examen(1), examen(2))
        every { dao.observarTodos() } returns flowOf(lista)

        // Cuando / Entonces: el repositorio entrega la misma lista
        assertEquals(lista, repo.observarTodos().first())
    }

    @Test
    fun `observarAutorizados entrega solo lo que emite el DAO`() = runTest {
        // Dado: un DAO que emite un examen autorizado
        val lista = listOf(examen(3, "Autorizado"))
        every { dao.observarAutorizados() } returns flowOf(lista)

        // Cuando / Entonces
        assertEquals(lista, repo.observarAutorizados().first())
    }

    @Test
    fun `obtenerPorId devuelve el examen cuando existe`() = runTest {
        // Dado: un examen con id 5 en el DAO
        val e = examen(5)
        coEvery { dao.obtenerPorId(5) } returns e

        // Cuando / Entonces
        assertEquals(e, repo.obtenerPorId(5))
    }

    @Test
    fun `obtenerPorId devuelve null cuando no existe`() = runTest {
        // Dado: un DAO que no encuentra el id
        coEvery { dao.obtenerPorId(99) } returns null

        // Cuando / Entonces
        assertNull(repo.obtenerPorId(99))
    }

    @Test
    fun `actualizar pasa el examen completo al DAO`() = runTest {
        // Dado: un DAO que acepta actualizar
        coEvery { dao.insertar(any()) } returns 1L
        // Mock remote.actualizar para la corrutina en background
        coEvery { remote.actualizar(any(), any()) } returns Result.success(examenDto())

        // Cuando: se actualiza un examen existente
        val e = examen(3, "Autorizado").copy(observaciones = "Sin hallazgos", estado = "Autorizado")
        repo.actualizar(e)

        // Entonces: el DAO recibió el examen actualizado
        coVerify(exactly = 1) { dao.insertar(any()) }
    }
}