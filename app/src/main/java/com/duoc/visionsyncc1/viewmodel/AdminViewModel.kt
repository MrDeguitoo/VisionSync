package com.duoc.visionsyncc1.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.duoc.visionsyncc1.model.ExamenEntity
import com.duoc.visionsyncc1.model.UserEntity
import com.duoc.visionsyncc1.repository.ConsultaRepository
import com.duoc.visionsyncc1.repository.ExamenRepository
import com.duoc.visionsyncc1.repository.UserRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.Random

data class AdminDashboardStats(
    val totalExamenes: Int = 0,
    val pendientes: Int = 0,
    val revisados: Int = 0,
    val autorizados: Int = 0,
    val observados: Int = 0,
    val totalUsuarios: Int = 0,
    val totalConsultas: Int = 0
)

class AdminViewModel(
    private val examenRepository: ExamenRepository,
    private val userRepository: UserRepository,
    private val consultaRepository: ConsultaRepository
) : ViewModel() {

    // Dashboard stats
    private val _stats = MutableStateFlow(AdminDashboardStats())
    val stats: Flow<AdminDashboardStats> = _stats.asStateFlow()

    // Usuarios
    private val _usuarios = MutableStateFlow<List<UserEntity>>(emptyList())
    val usuarios: Flow<List<UserEntity>> = _usuarios.asStateFlow()

    // Auditoría
    private val _auditoria = MutableStateFlow<List<com.duoc.visionsyncc1.model.ConsultaEntity>>(emptyList())
    val auditoria: Flow<List<com.duoc.visionsyncc1.model.ConsultaEntity>> = _auditoria.asStateFlow()

    // Cargando
    private val _cargando = MutableStateFlow(false)
    val cargando: Flow<Boolean> = _cargando.asStateFlow()

    init {
        cargarDashboardStats()
        cargarUsuarios()
        cargarAuditoria()
        cargarSucursalesYProfesionales()
    }

    fun cargarDashboardStats() {
        viewModelScope.launch {
            _cargando.value = true
            try {
                val totalExamenes = examenRepository.contarTotal()
                val pendientes = examenRepository.contarPendientesEstado()
                val revisados = examenRepository.contarRevisados()
                val autorizados = examenRepository.contarAutorizados()
                val observados = examenRepository.contarObservados()
                val totalUsuarios = userRepository.contarUsuarios()
                val totalConsultas = consultaRepository.contarTotal()

                _stats.value = AdminDashboardStats(
                    totalExamenes = totalExamenes,
                    pendientes = pendientes,
                    revisados = revisados,
                    autorizados = autorizados,
                    observados = observados,
                    totalUsuarios = totalUsuarios,
                    totalConsultas = totalConsultas
                )
            } catch (e: Exception) {
                // Manejar error silenciosamente
            } finally {
                _cargando.value = false
            }
        }
    }

    fun cargarUsuarios() {
        viewModelScope.launch {
            val lista = userRepository.obtenerTodos()
            _usuarios.value = lista
        }
    }

    fun cargarAuditoria(limit: Int = 100) {
        viewModelScope.launch {
            val lista = consultaRepository.observarUltimas(limit).first()
            _auditoria.value = lista
        }
    }

    suspend fun crearUsuario(usuario: UserEntity) {
        userRepository.guardar(usuario)
        cargarUsuarios()
        cargarDashboardStats()
    }

    suspend fun actualizarUsuario(usuario: UserEntity) {
        userRepository.actualizar(usuario)
        cargarUsuarios()
        cargarDashboardStats()
    }

    suspend fun eliminarUsuario(id: Int) {
        userRepository.eliminar(id)
        cargarUsuarios()
        cargarDashboardStats()
    }

    // Sucursales y profesionales para catálogo
    private val _sucursales = MutableStateFlow<List<String>>(emptyList())
    val sucursales: Flow<List<String>> = _sucursales.asStateFlow()

    private val _profesionales = MutableStateFlow<List<String>>(emptyList())
    val profesionales: Flow<List<String>> = _profesionales.asStateFlow()

    private fun cargarSucursalesYProfesionales() {
        viewModelScope.launch {
            _sucursales.value = examenRepository.obtenerSucursales()
            _profesionales.value = examenRepository.obtenerProfesionales()
        }
    }

    fun guardarSucursal(actual: String?, nueva: String) {
        val limpia = nueva.trim()
        if (limpia.isBlank()) return
        val lista = _sucursales.value.toMutableList()
        if (actual != null) {
            val idx = lista.indexOf(actual)
            if (idx >= 0) lista[idx] = limpia else lista.add(limpia)
        } else if (!lista.contains(limpia)) {
            lista.add(limpia)
        }
        _sucursales.value = lista
    }

    fun eliminarSucursal(nombre: String) {
        _sucursales.value = _sucursales.value.filterNot { it == nombre }
    }

    fun guardarProfesional(actual: String?, nuevo: String) {
        val limpio = nuevo.trim()
        if (limpio.isBlank()) return
        val lista = _profesionales.value.toMutableList()
        if (actual != null) {
            val idx = lista.indexOf(actual)
            if (idx >= 0) lista[idx] = limpio else lista.add(limpio)
        } else if (!lista.contains(limpio)) {
            lista.add(limpio)
        }
        _profesionales.value = lista
    }

    fun eliminarProfesional(nombre: String) {
        _profesionales.value = _profesionales.value.filterNot { it == nombre }
    }

    // Datos de prueba
    fun generarDatosPrueba(cantidad: Int, onResult: (String, Boolean) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val usuarios = userRepository.obtenerTodos()
                if (usuarios.isEmpty()) {
                    throw IllegalStateException("No hay usuarios en el sistema. Crea usuarios primero.")
                }

                val random = Random()
                val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                val sdfFull = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())

                val tiposExamen = listOf(
                    "Campimetría", "OCT", "Retinografía", "Topografía Corneal",
                    "Biometría", "Paquimetría", "Aberrometría", "Tomografía de Coherencia Óptica"
                )
                val estados = listOf("Pendiente", "Revisado", "Autorizado")
                val sucursales = listOf("Sucursal Centro", "Sucursal Norte", "Sucursal Sur", "Sucursal Oriente")
                val profesionales = listOf("Dr. José Duarte", "Dra. María García", "Téc. Pedro Pérez", "Dr. Carlos Ruiz")
                val ruts = listOf(
                    "12345678-9", "98765432-1", "11223344-5", "55667788-0",
                    "99887766-4", "44332211-7", "66778899-3", "33445566-8"
                )
                val nombres = listOf(
                    "Juan Pérez", "María González", "Carlos Rodríguez", "Ana Martínez",
                    "Luis Sánchez", "Laura Fernández", "Jorge López", "Patricia Torres"
                )

                repeat(cantidad) {
                    val usuario = usuarios.random()
                    val tipoExamen = tiposExamen.random()
                    val estado = estados.random()
                    val sucursal = sucursales.random()
                    val profesional = profesionales.random()
                    val rut = ruts.random()
                    val nombre = nombres.random()
                    val fecha = Date(System.currentTimeMillis() - random.nextLong(30L * 24 * 60 * 60 * 1000))

                    val examen = ExamenEntity(
                        pacienteNombre = nombre,
                        pacienteRut = rut,
                        tipoExamen = tipoExamen,
                        fecha = sdfFull.format(fecha),
                        archivoUri = null,
                        observaciones = "Examen de prueba generado automáticamente",
                        estado = estado,
                        ojoEvaluado = listOf("OD", "OI", "AMBOS").random(),
                        sucursal = sucursal,
                        profesional = profesional,
                        fechaRealizacion = sdf.format(fecha),
                        fechaValidacion = if (estado != "Pendiente") sdf.format(fecha) else "",
                        estadoExtendido = when (estado) {
                            "Pendiente" -> "PENDIENTE_VALIDACION"
                            "Revisado" -> "VALIDADO"
                            "Autorizado" -> "ENTREGADO"
                            else -> ""
                        },
                        comentarioValidacion = if (estado != "Pendiente") "Validado correctamente" else "",
                        comentarioEntrega = if (estado == "Autorizado") "Entregado al paciente" else ""
                    )

                    examenRepository.guardar(examen)
                }

                cargarDashboardStats()
                cargarSucursalesYProfesionales()
                withContext(Dispatchers.Main) {
                    onResult("Se generaron $cantidad exámenes de prueba exitosamente", false)
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    onResult("Error: ${e.message}", true)
                }
            }
        }
    }

    fun limpiarDatosPrueba(onResult: (String, Boolean) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val examenes = examenRepository.obtenerTodos()
                examenes.forEach { examenRepository.eliminar(it) }
                cargarDashboardStats()
                cargarSucursalesYProfesionales()
                withContext(Dispatchers.Main) {
                    onResult("Todos los datos de prueba han sido eliminados", false)
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    onResult("Error al limpiar: ${e.message}", true)
                }
            }
        }
    }
}