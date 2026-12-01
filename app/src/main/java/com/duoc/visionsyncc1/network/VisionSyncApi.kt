package com.duoc.visionsyncc1.network

import com.google.gson.annotations.SerializedName
import okhttp3.MultipartBody
import okhttp3.ResponseBody
import retrofit2.http.*

interface VisionSyncApi {

    // ==================== Auth ====================
    @POST("auth/login")
    suspend fun login(@Body body: LoginRequest): LoginResponse

    @POST("auth/registro")
    suspend fun registrar(@Body body: RegistroRequest): RegistroResponse

    @POST("auth/recuperar")
    suspend fun recuperar(@Body body: RecuperarRequest): RecuperarResponse

    @POST("auth/restablecer")
    suspend fun restablecer(@Body body: RestablecerRequest): RestablecerResponse

    @GET("usuarios/me")
    suspend fun obtenerPerfil(): UsuarioDto

    @PUT("usuarios/me")
    suspend fun actualizarPerfil(@Body body: ActualizarPerfilRequest): UsuarioDto

    @PUT("usuarios/me/password")
    suspend fun cambiarPassword(@Body body: CambiarPasswordRequest): CambiarPasswordResponse

    // ==================== Examenes ====================
    @GET("examenes")
    suspend fun examenes(
        @Query("texto") texto: String? = null,
        @Query("tipo") tipo: String? = null,
        @Query("estado") estado: String? = null
    ): List<ExamenDto>

    @GET("examenes/{id}")
    suspend fun examen(@Path("id") id: Long): ExamenDto

    @POST("examenes")
    suspend fun crearExamen(@Body e: ExamenDto): ExamenDto

    @PUT("examenes/{id}")
    suspend fun actualizarExamen(@Path("id") id: Long, @Body e: ExamenDto): ExamenDto

    @DELETE("examenes/{id}")
    suspend fun eliminarExamen(@Path("id") id: Long)

    @Multipart
    @POST("examenes/{id}/documento")
    suspend fun subirDocumento(
        @Path("id") id: Long,
        @Part archivo: MultipartBody.Part
    ): DocumentoDto

    @Streaming
    @GET("documentos/{id}/archivo")
    suspend fun descargarDocumento(@Path("id") id: Long): ResponseBody

    // ==================== Historial & Tipos Informe ====================
    @GET("examenes/historial")
    suspend fun historial(
        @Query("pacienteId") pacienteId: Long? = null,
        @Query("desde") desde: String? = null,
        @Query("hasta") hasta: String? = null
    ): List<ExamenDto>

    @GET("tipos-informe")
    suspend fun tiposInforme(): List<TipoInformeDto>

    // ==================== Admin Usuarios ====================
    @GET("usuarios")
    suspend fun usuarios(
        @Query("rol") rol: String? = null,
        @Query("texto") texto: String? = null
    ): List<UsuarioDto>

    @GET("usuarios/{id}")
    suspend fun usuario(@Path("id") id: Long): UsuarioDto

    @POST("usuarios")
    suspend fun crearUsuario(@Body body: CrearUsuarioRequest): UsuarioDto

    @PUT("usuarios/{id}")
    suspend fun actualizarUsuario(@Path("id") id: Long, @Body body: ActualizarUsuarioRequest): UsuarioDto

    @DELETE("usuarios/{id}")
    suspend fun eliminarUsuario(@Path("id") id: Long)

    // ==================== Pacientes ====================
    @GET("pacientes")
    suspend fun pacientes(): List<PacienteDto>

    @GET("pacientes/{id}")
    suspend fun paciente(@Path("id") id: Long): PacienteDto
}

// ==================== Auth DTOs ====================

data class LoginRequest(
    @SerializedName("email") val email: String,
    @SerializedName("password") val password: String
)

data class LoginResponse(
    @SerializedName("token") val token: String,
    @SerializedName("rol") val rol: String,
    @SerializedName("nombre") val nombre: String,
    @SerializedName("pacienteId") val pacienteId: Long?
)

data class RegistroRequest(
    @SerializedName("email") val email: String,
    @SerializedName("password") val password: String,
    @SerializedName("nombre") val nombre: String,
    @SerializedName("rol") val rol: String = "PACIENTE"
)

data class RegistroResponse(
    @SerializedName("id") val id: Long,
    @SerializedName("email") val email: String,
    @SerializedName("nombre") val nombre: String,
    @SerializedName("rol") val rol: String
)

data class RecuperarRequest(
    @SerializedName("email") val email: String
)

data class RecuperarResponse(
    @SerializedName("mensaje") val mensaje: String
)

data class RestablecerRequest(
    @SerializedName("token") val token: String,
    @SerializedName("password") val password: String
)

data class RestablecerResponse(
    @SerializedName("mensaje") val mensaje: String
)

data class ActualizarPerfilRequest(
    @SerializedName("nombre") val nombre: String? = null,
    @SerializedName("email") val email: String? = null
)

data class CambiarPasswordRequest(
    @SerializedName("passwordActual") val passwordActual: String,
    @SerializedName("passwordNuevo") val passwordNuevo: String
)

data class CambiarPasswordResponse(
    @SerializedName("mensaje") val mensaje: String
)

// ==================== Usuario DTOs ====================

data class UsuarioDto(
    @SerializedName("id") val id: Long,
    @SerializedName("email") val email: String,
    @SerializedName("nombre") val nombre: String,
    @SerializedName("rol") val rol: String,
    @SerializedName("pacienteId") val pacienteId: Long? = null,
    @SerializedName("activo") val activo: Boolean = true,
    @SerializedName("fechaCreacion") val fechaCreacion: String? = null
)

data class CrearUsuarioRequest(
    @SerializedName("email") val email: String,
    @SerializedName("password") val password: String,
    @SerializedName("nombre") val nombre: String,
    @SerializedName("rol") val rol: String,
    @SerializedName("pacienteId") val pacienteId: Long? = null
)

data class ActualizarUsuarioRequest(
    @SerializedName("nombre") val nombre: String? = null,
    @SerializedName("email") val email: String? = null,
    @SerializedName("rol") val rol: String? = null,
    @SerializedName("activo") val activo: Boolean? = null
)

// ==================== Tipo Informe DTOs ====================

data class TipoInformeDto(
    @SerializedName("id") val id: String,
    @SerializedName("nombre") val nombre: String,
    @SerializedName("campos") val campos: List<CampoInformeDto>
)

data class CampoInformeDto(
    @SerializedName("nombre") val nombre: String,
    @SerializedName("tipo") val tipo: String, // "text", "number", "select"
    @SerializedName("requerido") val requerido: Boolean,
    @SerializedName("opciones") val opciones: List<String>? = null
)

// ==================== Examen DTOs ====================

data class ExamenDto(
    @SerializedName("id") val id: Long,
    @SerializedName("pacienteNombre") val pacienteNombre: String,
    @SerializedName("pacienteRut") val pacienteRut: String,
    @SerializedName("tipoExamen") val tipoExamen: String,
    @SerializedName("fecha") val fecha: String,
    @SerializedName("archivoUri") val archivoUri: String?,
    @SerializedName("observaciones") val observaciones: String,
    @SerializedName("estado") val estado: String,
    @SerializedName("pacienteId") val pacienteId: Long?,
    @SerializedName("actualizadoEn") val actualizadoEn: String,
    @SerializedName("tipoInforme") val tipoInforme: String? = null,
    @SerializedName("datosInforme") val datosInforme: String? = null
)

data class DocumentoDto(
    @SerializedName("id") val id: Long,
    @SerializedName("examenId") val examenId: Long,
    @SerializedName("nombreArchivo") val nombreArchivo: String,
    @SerializedName("tipoMime") val tipoMime: String,
    @SerializedName("urlDescarga") val urlDescarga: String
)

// ==================== Paciente DTOs ====================

data class PacienteDto(
    @SerializedName("id") val id: Long,
    @SerializedName("nombre") val nombre: String,
    @SerializedName("rut") val rut: String,
    @SerializedName("email") val email: String,
    @SerializedName("fechaNacimiento") val fechaNacimiento: String?
)