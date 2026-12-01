package com.duoc.visionsyncc1.repository

import com.duoc.visionsyncc1.data.AppDatabase
import com.duoc.visionsyncc1.exception.aAppException
import com.duoc.visionsyncc1.model.UserEntity
import com.duoc.visionsyncc1.network.UsuarioDto
import com.duoc.visionsyncc1.network.VisionSyncApi
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import kotlin.runCatching

/**
 * Repositorio Admin conectado al backend con Room como caché local.
 *
 * Reglas:
 * 1. La UI observa Room (Flow) - nunca bloquea por red
 * 2. Al iniciar/refrescar: trae datos del backend y hace upsert en Room
 * 3. Escrituras (crear/actualizar/eliminar): primero en backend, luego actualiza Room
 * 4. Si falla la red: mantiene datos locales y muestra estado "Modo offline"
 */
class AdminRepository(
    private val database: AppDatabase,
    private val api: VisionSyncApi,
    private val scope: CoroutineScope = CoroutineScope(Dispatchers.IO)
) {

    // UI observa solo Room
    fun observarUsuarios(): Flow<List<UserEntity>> = database.userDao().observarTodos()

    // Sincronizar usuarios desde backend a Room
    suspend fun sincronizarUsuarios(): Result<Unit> = runCatching {
        val lista = api.usuarios()
        lista.forEach { dto ->
            database.userDao().upsert(dto.toUserEntity())
        }
    }.onFailure { e ->
        throw e.aAppException()
    }

    // Crear usuario en backend y actualizar Room
    suspend fun crearUsuario(
        email: String,
        password: String,
        nombre: String,
        rol: String,
        pacienteId: Long? = null
    ): Result<UserEntity> = runCatching {
        val request = com.duoc.visionsyncc1.network.CrearUsuarioRequest(
            email = email.trim().lowercase(),
            password = password,
            nombre = nombre,
            rol = rol,
            pacienteId = pacienteId
        )
        val response = api.crearUsuario(request)
        val userEntity = response.toUserEntity()
        database.userDao().insertar(userEntity)
        userEntity
    }

    // Actualizar usuario en backend y actualizar Room
    suspend fun actualizarUsuario(
        id: Long,
        nombre: String? = null,
        email: String? = null,
        rol: String? = null,
        activo: Boolean? = null
    ): Result<UserEntity> = runCatching {
        val request = com.duoc.visionsyncc1.network.ActualizarUsuarioRequest(
            nombre = nombre,
            email = email?.trim()?.lowercase(),
            rol = rol,
            activo = activo
        )
        val response = api.actualizarUsuario(id, request)
        val userEntity = response.toUserEntity()
        database.userDao().upsert(userEntity)
        userEntity
    }

    // Eliminar usuario en backend y en Room
    suspend fun eliminarUsuario(id: Long): Result<Unit> = runCatching {
        api.eliminarUsuario(id)
        database.userDao().eliminarPorRemoteId(id)
    }

    // Obtener sucursales y profesionales (desde Room, que se llena al sincronizar exámenes)
    suspend fun obtenerSucursales(): List<String> = database.examenDao().obtenerSucursales()

    suspend fun obtenerProfesionales(): List<String> = database.examenDao().obtenerProfesionales()

    // Stats para dashboard (desde Room)
    suspend fun contarTotalUsuarios(): Int = database.userDao().contarUsuarios()

    suspend fun contarUsuariosPorRol(rol: String): Int = database.userDao().contarPorRol(rol)
}

// Extensiones para mapear DTOs a Entidades
fun UsuarioDto.toUserEntity(): UserEntity = UserEntity(
    id = 0, // Room auto-genera ID local
    email = email,
    passwordHash = "", // No se guarda password en Room
    nombre = nombre,
    rol = rol
)

fun UserEntity.toUsuarioDto(): com.duoc.visionsyncc1.network.UsuarioDto = com.duoc.visionsyncc1.network.UsuarioDto(
    id = if (id > 0) id.toLong() else 0,
    email = email,
    nombre = nombre,
    rol = rol,
    pacienteId = null,
    activo = true,
    fechaCreacion = null
)