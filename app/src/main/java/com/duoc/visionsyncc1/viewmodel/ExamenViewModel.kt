package com.duoc.visionsyncc1.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.duoc.visionsyncc1.model.ExamenEntity
import com.duoc.visionsyncc1.repository.ExamenRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

// Estado combinado de filtros
data class FiltrosState(
    val busqueda: String = "",
    val tipo: String? = null,
    val sucursal: String? = null,
    val estado: String? = null,
    val fechaInicio: String = "",
    val fechaFin: String = ""
)

class ExamenesViewModel(
    private val repository: ExamenRepository
) : ViewModel() {

    private val _filtros = MutableStateFlow(FiltrosState())
    val filtros: StateFlow<FiltrosState> = _filtros

    // Propiedades derivadas para compatibilidad con UI existente
    val busqueda: StateFlow<String> = filtros.map { it.busqueda }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ""
    )
    val tipoFiltro: StateFlow<String?> = filtros.map { it.tipo }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = null
    )
    val sucursalFiltro: StateFlow<String?> = filtros.map { it.sucursal }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = null
    )
    val estadoFiltro: StateFlow<String?> = filtros.map { it.estado }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = null
    )
    val fechaInicio: StateFlow<String> = filtros.map { it.fechaInicio }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ""
    )
    val fechaFin: StateFlow<String> = filtros.map { it.fechaFin }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ""
    )

    val examenesFiltrados: StateFlow<List<ExamenEntity>> =
        combine(
            repository.observarTodos(),
            filtros
        ) { lista: List<ExamenEntity>, f: FiltrosState ->
            lista.filter { examen ->
                val coincideTexto = f.busqueda.isEmpty() ||
                    examen.pacienteNombre.contains(f.busqueda, ignoreCase = true) ||
                    examen.pacienteRut.contains(f.busqueda, ignoreCase = true)

                val coincideTipo = f.tipo == null || examen.tipoExamen.equals(f.tipo!!, ignoreCase = true)

                val coincideSucursal = f.sucursal == null || examen.sucursal.equals(f.sucursal!!, ignoreCase = true)

                val coincideEstado = f.estado == null || examen.estado.equals(f.estado!!, ignoreCase = true)

                val coincideFecha = if (f.fechaInicio.isNotEmpty() && f.fechaFin.isNotEmpty()) {
                    val fechaExamen = examen.fecha
                    fechaExamen >= f.fechaInicio && fechaExamen <= f.fechaFin
                } else true

                coincideTexto && coincideTipo && coincideSucursal && coincideEstado && coincideFecha
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    fun onBusquedaCambiada(nuevaBusqueda: String) {
        _filtros.update { it.copy(busqueda = nuevaBusqueda) }
    }

    fun onTipoFiltroSeleccionado(tipo: String?) {
        _filtros.update { it.copy(tipo = if (_filtros.value.tipo == tipo) null else tipo) }
    }

    fun onSucursalFiltroSeleccionado(sucursal: String?) {
        _filtros.update { it.copy(sucursal = if (_filtros.value.sucursal == sucursal) null else sucursal) }
    }

    fun onEstadoFiltroSeleccionado(estado: String?) {
        _filtros.update { it.copy(estado = if (_filtros.value.estado == estado) null else estado) }
    }

    fun onFechaRangoCambiado(inicio: String, fin: String) {
        _filtros.update { it.copy(fechaInicio = inicio, fechaFin = fin) }
    }

    fun autorizarExamen(examen: ExamenEntity, observaciones: String, onExito: () -> Unit) {
        viewModelScope.launch {
            val examenActualizado = examen.copy(
                estado = "Autorizado",
                observaciones = observaciones.trim()
            )
            val result = repository.actualizar(examenActualizado)
            result.onSuccess { onExito() }
                .onFailure { e ->
                    // Error handled by repository (sync state updated)
                }
        }
    }

    // Validar: Pendiente → Validado (Tecnólogo)
    fun validarExamen(examen: ExamenEntity, profesionalId: Int, profesionalNombre: String, onExito: () -> Unit) {
        viewModelScope.launch {
            val fecha = java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", java.util.Locale.getDefault()).format(java.util.Date())
            val comentario = "Validado por $profesionalNombre (ID: $profesionalId)"
            repository.validarExamen(examen.id, "Validado", "VALIDADO", fecha, comentario)
            onExito()
        }
    }

    // Entregar: Validado → Entregado (Médico)
    fun entregarExamen(examen: ExamenEntity, observaciones: String, onExito: () -> Unit) {
        viewModelScope.launch {
            repository.entregarExamen(examen.id, observaciones.trim())
            onExito()
        }
    }

    // Observar: Cualquier → Observado (Médico/Tecnólogo)
    fun observarExamen(examen: ExamenEntity, observaciones: String, onExito: () -> Unit) {
        viewModelScope.launch {
            repository.observarExamen(examen.id, "Observado", "OBSERVADO", observaciones.trim())
            onExito()
        }
    }

    // Actualizar: Observado → Actualizado (Tecnólogo)
    fun actualizarExamen(examen: ExamenEntity, observaciones: String, onExito: () -> Unit) {
        viewModelScope.launch {
            val examenActualizado = examen.copy(
                estado = "Actualizado",
                observaciones = observaciones.trim()
            )
            val result = repository.actualizar(examenActualizado)
            result.onSuccess { onExito() }
                .onFailure { e ->
                    // Error handled by repository (sync state updated)
                }
        }
    }
}
