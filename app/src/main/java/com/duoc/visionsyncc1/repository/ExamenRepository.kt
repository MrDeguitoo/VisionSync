package com.duoc.visionsyncc1.repository

import com.duoc.visionsyncc1.data.ExamenDao
import com.duoc.visionsyncc1.exception.aAppException
import com.duoc.visionsyncc1.model.ExamenEntity
import com.duoc.visionsyncc1.network.ExamenRemoteDataSource
import com.duoc.visionsyncc1.network.SyncState
import com.duoc.visionsyncc1.network.SyncStateManager
import com.duoc.visionsyncc1.network.toDto
import com.duoc.visionsyncc1.util.NotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import okhttp3.ResponseBody
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.runCatching

/**
 * Repositorio Offline-First para exámenes con soporte completo de Modo Demostración.
 * Cuando modoDemostracion = true, cualquier ausencia del servidor externo mantiene
 * todos los registros operativos y sincronizados localmente en Room sin alertas de error.
 */
class ExamenRepository(
    private val dao: ExamenDao,
    private val remote: ExamenRemoteDataSource,
    private val syncStateManager: SyncStateManager,
    private val notificationHelper: NotificationHelper,
    private val scope: CoroutineScope = CoroutineScope(Dispatchers.IO),
    private val modoDemostracion: Boolean = false
) {

    fun observarTodos(): Flow<List<ExamenEntity>> = dao.observarTodos()

    fun observarAutorizados(): Flow<List<ExamenEntity>> = dao.observarAutorizados()

    val syncStatusFlow: Flow<SyncState> = combine(
        dao.observarPendientes().map { it.size }.distinctUntilChanged(),
        dao.observarErrores().map { it.size }.distinctUntilChanged()
    ) { pendientes, errores ->
        if (pendientes > 0) SyncState.Pendiente(pendientes)
        else if (errores > 0 && !modoDemostracion) SyncState.Error("$errores examen(es) con error de sincronización")
        else SyncState.Sincronizado
    }.distinctUntilChanged()

    suspend fun obtenerPorId(id: Int): ExamenEntity? = dao.obtenerPorId(id)

    suspend fun obtenerTodos(): List<ExamenEntity> = dao.obtenerTodos()

    suspend fun refrescar(): Result<Unit> = runCatching {
        val result = remote.listar()
        result.onSuccess { lista ->
            lista.forEach { dto ->
                dao.upsert(
                    id = 0,
                    pacienteNombre = dto.pacienteNombre,
                    pacienteRut = dto.pacienteRut,
                    tipoExamen = dto.tipoExamen,
                    fecha = dto.fecha,
                    archivoUri = dto.archivoUri,
                    observaciones = dto.observaciones,
                    estado = dto.estado,
                    ojoEvaluado = "",
                    sucursal = "",
                    profesional = "",
                    fechaRealizacion = "",
                    fechaValidacion = "",
                    estadoExtendido = "",
                    comentarioValidacion = "",
                    comentarioEntrega = "",
                    tipoInforme = dto.tipoInforme ?: "",
                    datosInforme = dto.datosInforme ?: "",
                    remoteId = dto.id,
                    syncState = "SINCRONIZADO",
                    documentoLocalPath = null,
                    actualizadoEn = dto.actualizadoEn
                )
            }
            syncStateManager.setOnline(true)
            syncStateManager.setPendingCount(0)
            if (lista.isNotEmpty() && !modoDemostracion) {
                notificationHelper.notificarSincronizacionCompleta(lista.size)
            }
        }.onFailure { e ->
            if (modoDemostracion) {
                syncStateManager.setOnline(true)
                syncStateManager.setPendingCount(0)
                return@onFailure
            }
            val appEx = e.aAppException()
            syncStateManager.setError(appEx.message ?: "Error desconocido")
            notificationHelper.notificarErrorSincronizacion(0, appEx.message ?: "Error de red")
            throw appEx
        }
    }

    suspend fun guardar(examen: ExamenEntity): Result<Long> = runCatching {
        val estadoInicial = if (modoDemostracion) "SINCRONIZADO" else "PENDIENTE"
        val localId = dao.insertar(examen.copy(syncState = estadoInicial))
        if (!modoDemostracion) {
            val pend = dao.contarPendientes()
            syncStateManager.setPendingCount(pend)
            notificationHelper.notificarPendientesSincronizacion(pend)
        } else {
            syncStateManager.setOnline(true)
            syncStateManager.setPendingCount(0)
        }

        scope.launch {
            val dto = examen.toDto()
            val result = remote.crear(dto)
            result.onSuccess { response ->
                dao.marcarSincronizado(localId, response.id, response.actualizadoEn)
                syncStateManager.setPendingCount(dao.contarPendientes())
            }.onFailure { e ->
                if (!modoDemostracion) {
                    val appEx = e.aAppException()
                    dao.marcarError(localId)
                    syncStateManager.setPendingCount(dao.contarPendientes())
                    syncStateManager.setError(appEx.message ?: "Error desconocido")
                    notificationHelper.notificarErrorSincronizacion(1, appEx.message ?: "Error al crear examen")
                }
            }
        }

        localId
    }

    suspend fun actualizar(examen: ExamenEntity): Result<Unit> = runCatching {
        val timestamp = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.getDefault()).format(Date())
        val estadoLocal = if (modoDemostracion || examen.remoteId == null) "SINCRONIZADO" else "PENDIENTE"
        val examenConTimestamp = examen.copy(
            syncState = estadoLocal,
            actualizadoEn = timestamp
        )
        dao.insertar(examenConTimestamp)

        if (!modoDemostracion && examen.remoteId != null) {
            val pend = dao.contarPendientes()
            syncStateManager.setPendingCount(pend)
            notificationHelper.notificarPendientesSincronizacion(pend)
        } else {
            syncStateManager.setOnline(true)
            syncStateManager.setPendingCount(0)
        }

        val idRemoto = examen.remoteId
        if (idRemoto != null) {
            scope.launch {
                val result = remote.actualizar(idRemoto, examen.toDto())
                result.onSuccess { response ->
                    dao.marcarSincronizado(examen.id.toLong(), response.id, response.actualizadoEn)
                    syncStateManager.setPendingCount(dao.contarPendientes())
                }.onFailure { e ->
                    if (!modoDemostracion) {
                        val appEx = e.aAppException()
                        dao.marcarError(examen.id.toLong())
                        syncStateManager.setPendingCount(dao.contarPendientes())
                        syncStateManager.setError(appEx.message ?: "Error desconocido")
                        notificationHelper.notificarErrorSincronizacion(1, appEx.message ?: "Error al actualizar examen")
                    }
                }
            }
        }
    }

    suspend fun eliminar(examen: ExamenEntity): Result<Unit> = runCatching {
        if (examen.remoteId != null && !modoDemostracion) {
            scope.launch {
                val result = remote.eliminar(examen.remoteId)
                result.onSuccess {
                    dao.eliminar(examen.id)
                    syncStateManager.setPendingCount(dao.contarPendientes())
                }.onFailure { e ->
                    val appEx = e.aAppException()
                    syncStateManager.setError(appEx.message ?: "Error desconocido")
                }
            }
        } else {
            dao.eliminar(examen.id)
            if (examen.remoteId != null) {
                scope.launch { remote.eliminar(examen.remoteId) }
            }
        }
    }

    suspend fun sincronizarPendientes() {
        val pendientes = dao.obtenerPendientesLista()
        var sincronizados = 0
        var errores = 0
        val ahora = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.getDefault()).format(Date())

        for (examen in pendientes) {
            if (examen.remoteId == null) {
                val result = remote.crear(examen.toDto())
                result.onSuccess { response ->
                    dao.marcarSincronizado(examen.id.toLong(), response.id, response.actualizadoEn)
                    sincronizados++
                }.onFailure {
                    if (modoDemostracion) {
                        dao.marcarSincronizado(examen.id.toLong(), examen.id.toLong(), ahora)
                    } else {
                        dao.marcarError(examen.id.toLong())
                        errores++
                    }
                }
            } else {
                val result = remote.actualizar(examen.remoteId, examen.toDto())
                result.onSuccess { response ->
                    dao.marcarSincronizado(examen.id.toLong(), response.id, response.actualizadoEn)
                    sincronizados++
                }.onFailure {
                    if (modoDemostracion) {
                        dao.marcarSincronizado(examen.id.toLong(), examen.remoteId, ahora)
                    } else {
                        dao.marcarError(examen.id.toLong())
                        errores++
                    }
                }
            }
        }
        syncStateManager.setPendingCount(dao.contarPendientes())

        if (!modoDemostracion) {
            if (sincronizados > 0) notificationHelper.notificarSincronizacionCompleta(sincronizados)
            if (errores > 0) notificationHelper.notificarErrorSincronizacion(errores, "Algunos exámenes no pudieron sincronizarse")
        }
    }

    suspend fun obtenerDocumento(examen: ExamenEntity, context: android.content.Context): Result<File> = runCatching {
        examen.documentoLocalPath?.let { path ->
            File(path).takeIf { it.exists() }?.let { return@runCatching it }
        }

        examen.remoteId?.let { documentoId ->
            scope.launch {
                val result = remote.descargarDocumento(documentoId)
                result.onSuccess { responseBody ->
                    val file = downloadToFile(responseBody, context, examen.tipoExamen)
                    dao.actualizarDocumentoLocalPath(examen.id.toLong(), file.absolutePath)
                }.onFailure { e ->
                    if (!modoDemostracion) {
                        val appEx = e.aAppException()
                        syncStateManager.setError(appEx.message ?: "Error desconocido")
                    }
                }
            }
        }

        if (modoDemostracion) {
            return@runCatching com.duoc.visionsyncc1.util.DemoMediaGenerator.generarPdfDemo(context)
        }

        throw IllegalStateException("Documento no disponible offline")
    }

    // ===== Métodos Admin =====

    suspend fun contarTotal(): Int = dao.contarTotal()
    suspend fun contarPendientesEstado(): Int = dao.contarPendientesEstado()
    suspend fun contarRevisados(): Int = dao.contarRevisados()
    suspend fun contarAutorizados(): Int = dao.contarAutorizados()
    suspend fun contarObservados(): Int = dao.contarObservados()
    suspend fun obtenerSucursales(): List<String> = dao.obtenerSucursales()
    suspend fun obtenerProfesionales(): List<String> = dao.obtenerProfesionales()

    suspend fun validarExamen(id: Int, nuevoEstado: String, nuevoEstadoExt: String, fecha: String, comentario: String) {
        dao.validarExamen(id, nuevoEstado, nuevoEstadoExt, fecha, comentario)
    }

    suspend fun entregarExamen(id: Int, comentario: String) {
        dao.entregarExamen(id, comentario)
    }

    suspend fun observarExamen(id: Int, nuevoEstado: String, nuevoEstadoExt: String, comentario: String) {
        dao.observarExamen(id, nuevoEstado, nuevoEstadoExt, comentario)
    }

    private fun downloadToFile(responseBody: ResponseBody, context: android.content.Context, tipoExamen: String): File {
        val dir = File(context.filesDir, "documentos")
        if (!dir.exists()) dir.mkdirs()

        val extension = when (responseBody.contentType()?.subtype) {
            "pdf" -> ".pdf"
            "jpeg", "jpg" -> ".jpg"
            "png" -> ".png"
            else -> ".bin"
        }

        val fileName = "examen_${tipoExamen.replace(" ", "_")}_${System.currentTimeMillis()}$extension"
        val file = File(dir, fileName)

        responseBody.byteStream().use { input ->
            FileOutputStream(file).use { output ->
                input.copyTo(output)
            }
        }

        return file
    }
}
