package com.duoc.visionsyncc1.viewmodel

import com.duoc.visionsyncc1.model.ConsultaEntity
import com.duoc.visionsyncc1.model.ExamenEntity
import com.duoc.visionsyncc1.model.PacienteEntity
import com.duoc.visionsyncc1.model.UserEntity
import com.duoc.visionsyncc1.repository.ConsultaRepository
import com.duoc.visionsyncc1.repository.ExamenRepository
import com.duoc.visionsyncc1.repository.FhirPacienteUi
import com.duoc.visionsyncc1.repository.FhirRepository
import com.duoc.visionsyncc1.repository.PacienteRepository
import com.duoc.visionsyncc1.repository.UserRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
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

@OptIn(ExperimentalCoroutinesApi::class)
class ModulosViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    private fun examen(id: Int = 1, estado: String = "Autorizado") = ExamenEntity(
        id = id,
        pacienteNombre = "Paciente Demo",
        pacienteRut = "11111111-1",
        tipoExamen = "Tonometría",
        fecha = "2026-11-29",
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
    fun `PacienteViewModel filtra pacientes valida RUT y expone autorizados`() = runTest(dispatcher) {
        val examenRepo = mockk<ExamenRepository>()
        val pacienteRepo = mockk<PacienteRepository>(relaxed = true)
        every { examenRepo.observarAutorizados() } returns flowOf(listOf(examen(1, "Autorizado")))
        every { pacienteRepo.observarTodos() } returns flowOf(
            listOf(
                PacienteEntity("11111111-1", "Ana Soto"),
                PacienteEntity("22222222-2", "Pedro Mora")
            )
        )

        val vm = PacienteViewModel(examenRepo, pacienteRepo)
        assertEquals(1, vm.examenesAutorizados.first { it.isNotEmpty() }.size)

        vm.onBusquedaChange("pedro")
        advanceUntilIdle()
        assertEquals(1, vm.pacientes.first { it.size == 1 }.size)

        // Validación fallida
        vm.onNombreChange("AB")
        vm.onRutChange("rut-malo")
        vm.registrarPaciente()
        assertNotNull(vm.uiState.value.nombreError)
        assertNotNull(vm.uiState.value.rutError)

        // Registro válido (11111111-1 tiene dígito verificador válido)
        vm.onNombreChange("Carlos Díaz")
        vm.onRutChange("11111111-1")
        vm.registrarPaciente()
        advanceUntilIdle()
        coVerify { pacienteRepo.insertar(PacienteEntity("11111111-1", "Carlos Díaz")) }
        assertEquals("", vm.uiState.value.nombre)
    }

    @Test
    fun `ResumenExamenViewModel oculta examenes no autorizados y entrega autorizados`() = runTest(dispatcher) {
        val repo = mockk<ExamenRepository>()
        coEvery { repo.obtenerPorId(1) } returns examen(1, "Autorizado")
        coEvery { repo.obtenerPorId(2) } returns examen(2, "Pendiente")

        val vm = ResumenExamenViewModel(repo)
        vm.cargar(1)
        advanceUntilIdle()
        assertEquals(1, vm.examen.value?.id)
        assertFalse(vm.cargando.value)

        vm.cargar(2)
        advanceUntilIdle()
        assertNull(vm.examen.value)
    }

    @Test
    fun `AdminViewModel carga estadisticas usuarios auditoria y CRUD`() = runTest(dispatcher) {
        val examenRepo = mockk<ExamenRepository>(relaxed = true)
        val userRepo = mockk<UserRepository>(relaxed = true)
        val consultaRepo = mockk<ConsultaRepository>(relaxed = true)

        val u = UserEntity(1, "admin@visionsync.test", "demo1234", "Admin", "ADMINISTRADOR")
        coEvery { examenRepo.contarTotal() } returns 5
        coEvery { examenRepo.contarPendientesEstado() } returns 1
        coEvery { examenRepo.contarRevisados() } returns 2
        coEvery { examenRepo.contarAutorizados() } returns 2
        coEvery { examenRepo.contarObservados() } returns 0
        coEvery { examenRepo.obtenerSucursales() } returns listOf("Centro")
        coEvery { examenRepo.obtenerProfesionales() } returns listOf("Dra. Rojas")
        coEvery { userRepo.contarUsuarios() } returns 4
        coEvery { userRepo.obtenerTodos() } returns listOf(u)
        coEvery { consultaRepo.contarTotal() } returns 3
        every { consultaRepo.observarUltimas(any()) } returns flowOf(
            listOf(ConsultaEntity(1, 1, 1, "CREADO", null, "Pendiente", null, "2026-11-29", "TECNOLOGO"))
        )

        val vm = AdminViewModel(examenRepo, userRepo, consultaRepo)
        advanceUntilIdle()

        val stats = vm.stats.first()
        assertEquals(5, stats.totalExamenes)
        assertEquals(4, stats.totalUsuarios)
        assertEquals(1, vm.usuarios.first().size)
        assertEquals(1, vm.auditoria.first().size)

        vm.crearUsuario(u)
        vm.actualizarUsuario(u)
        vm.eliminarUsuario(1)
        coVerify { userRepo.guardar(u) }
        coVerify { userRepo.actualizar(u) }
        coVerify { userRepo.eliminar(1) }

        vm.guardarSucursal(null, "Sucursal Sur")
        vm.guardarSucursal("Sucursal Sur", "Sucursal Sur Editada")
        assertTrue(vm.sucursales.first().contains("Sucursal Sur Editada"))
        vm.eliminarSucursal("Sucursal Sur Editada")
        assertFalse(vm.sucursales.first().contains("Sucursal Sur Editada"))

        vm.guardarProfesional(null, "Dr. Nuevo")
        vm.guardarProfesional("Dr. Nuevo", "Dr. Editado")
        assertTrue(vm.profesionales.first().contains("Dr. Editado"))
        vm.eliminarProfesional("Dr. Editado")
        assertFalse(vm.profesionales.first().contains("Dr. Editado"))
    }

    @Test
    fun `FhirViewModel DashTecnologoViewModel y PacientesPruebaViewModel cargan datos`() = runTest(dispatcher) {
        // FhirViewModel éxito y error
        val fhirRepo = mockk<FhirRepository>()
        coEvery { fhirRepo.obtenerPacientes(10) } returns Result.success(
            listOf(FhirPacienteUi("1", "María", "López", "1990-01-01"))
        )
        val fhirVm = FhirViewModel(fhirRepo)
        fhirVm.cargarPacientes(10)
        advanceUntilIdle()
        assertEquals(1, fhirVm.pacientes.value.size)
        assertNull(fhirVm.error.value)

        coEvery { fhirRepo.obtenerPacientes(5) } returns Result.failure(RuntimeException("timeout"))
        fhirVm.cargarPacientes(5)
        advanceUntilIdle()
        assertNotNull(fhirVm.error.value)

        // DashTecnologoViewModel
        val examenRepo = mockk<ExamenRepository>()
        every { examenRepo.observarTodos() } returns flowOf(listOf(examen(1)))
        val techVm = DashTecnologoViewModel(examenRepo)
        assertEquals(1, techVm.examenesRecientes.first { it.isNotEmpty() }.size)

        // PacientesPruebaViewModel
        val pruebaVm = PacientesPruebaViewModel()
        pruebaVm.cargarPacientes()
        advanceTimeBy(1000)
        advanceUntilIdle()
        assertEquals(10, pruebaVm.uiState.value.pacientes.size)
        assertFalse(pruebaVm.uiState.value.cargando)
    }
}
