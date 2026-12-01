package com.duoc.visionsyncc1.viewmodel

import com.duoc.visionsyncc1.model.ExamenEntity
import com.duoc.visionsyncc1.repository.ExamenRepository
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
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
class PacienteResumenViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    private fun examen(estado: String) = ExamenEntity(
        id = 5,
        pacienteNombre = "Paciente Ficticio",
        pacienteRut = "1-9",
        tipoExamen = "Fondo de ojo",
        fecha = "2026-01-01",
        archivoUri = null,
        estado = estado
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
    fun `paciente expone los examenes autorizados del repositorio`() = runTest(dispatcher) {
        val lista = listOf(examen("Autorizado"))
        val repo = mockk<ExamenRepository>()
        every { repo.observarAutorizados() } returns flowOf(lista)
        val vm = PacienteViewModel(repo)

        assertTrue(vm.examenesAutorizados.value.isEmpty())
        assertEquals(lista, vm.examenesAutorizados.first { it.isNotEmpty() })
    }

    @Test
    fun `resumen carga un examen autorizado`() = runTest(dispatcher) {
        val repo = mockk<ExamenRepository>()
        coEvery { repo.obtenerPorId(5) } returns examen("Autorizado")
        val vm = ResumenExamenViewModel(repo)
        assertTrue(vm.cargando.value)

        vm.cargar(5)
        advanceUntilIdle()

        assertEquals("Autorizado", vm.examen.value?.estado)
        assertFalse(vm.cargando.value)
    }

    @Test
    fun `resumen oculta un examen no autorizado`() = runTest(dispatcher) {
        val repo = mockk<ExamenRepository>()
        coEvery { repo.obtenerPorId(5) } returns examen("Pendiente")
        val vm = ResumenExamenViewModel(repo)

        vm.cargar(5)
        advanceUntilIdle()

        assertNull(vm.examen.value)
        assertFalse(vm.cargando.value)
    }
}
