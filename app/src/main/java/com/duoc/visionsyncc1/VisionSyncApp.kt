package com.duoc.visionsyncc1

import android.app.Application
import com.duoc.visionsyncc1.data.AppDatabase
import com.duoc.visionsyncc1.model.ConsultaEntity
import com.duoc.visionsyncc1.model.ExamenEntity
import com.duoc.visionsyncc1.model.PacienteEntity
import com.duoc.visionsyncc1.model.UserEntity
import com.duoc.visionsyncc1.network.ExamenRemoteDataSourceImpl
import com.duoc.visionsyncc1.network.NetworkModule
import com.duoc.visionsyncc1.network.SyncStateManager
import com.duoc.visionsyncc1.network.TokenStorage
import com.duoc.visionsyncc1.repository.AdminRepository
import com.duoc.visionsyncc1.repository.AuthRepository
import com.duoc.visionsyncc1.repository.ConsultaRepository
import com.duoc.visionsyncc1.repository.ExamenRepository
import com.duoc.visionsyncc1.repository.FhirRepository
import com.duoc.visionsyncc1.repository.PacienteRepository
import com.duoc.visionsyncc1.repository.UserRepository
import com.duoc.visionsyncc1.util.DemoMediaGenerator
import com.duoc.visionsyncc1.util.NotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Application class en Modo Demostración completo:
 * inicializa Room, archivos clínicos sintéticos (PDF e imagen) y repositorios con respaldo local continuo
 * para que todas las interfaces y roles funcionen siempre sin depender de conexión a un servidor externo.
 */
class VisionSyncApp : Application() {

    val database: AppDatabase by lazy { AppDatabase.getInstance(this) }

    val tokenStorage: TokenStorage by lazy { TokenStorage(this) }

    val visionSyncApi: com.duoc.visionsyncc1.network.VisionSyncApi by lazy {
        NetworkModule.provideVisionSyncApi(this, tokenStorage)
    }

    val fhirApi: com.duoc.visionsyncc1.network.FhirApi by lazy {
        NetworkModule.provideFhirApi()
    }

    val examenRemoteDataSource: ExamenRemoteDataSourceImpl by lazy {
        ExamenRemoteDataSourceImpl(visionSyncApi)
    }

    val syncStateManager: SyncStateManager by lazy {
        SyncStateManager().apply {
            setOnline(true)
            setPendingCount(0)
        }
    }

    val notificationHelper: NotificationHelper by lazy { NotificationHelper(this) }

    val examenRepository: ExamenRepository by lazy {
        ExamenRepository(
            dao = database.examenDao(),
            remote = examenRemoteDataSource,
            syncStateManager = syncStateManager,
            notificationHelper = notificationHelper,
            modoDemostracion = true
        )
    }

    val authRepository: AuthRepository by lazy {
        AuthRepository(visionSyncApi, tokenStorage)
    }

    val adminRepository: AdminRepository by lazy {
        AdminRepository(database, visionSyncApi)
    }

    val fhirRepository: FhirRepository by lazy {
        FhirRepository(fhirApi, usarRespaldoDemo = true)
    }

    val consultaRepository: ConsultaRepository by lazy {
        ConsultaRepository(database.consultaDao())
    }

    val pacienteRepository: PacienteRepository by lazy {
        PacienteRepository(database.pacienteDao())
    }

    val userRepository: UserRepository by lazy {
        UserRepository(database.userDao())
    }

    override fun onCreate() {
        super.onCreate()
        notificationHelper.crearCanal()
        CoroutineScope(Dispatchers.IO).launch {
            poblarDatosDemostracion()
            iniciarObservacionConexion()
        }
    }

    private fun iniciarObservacionConexion() {
        CoroutineScope(Dispatchers.IO).launch {
            com.duoc.visionsyncc1.util.observarConexion(this@VisionSyncApp)
                .distinctUntilChanged()
                .collect { conectado ->
                    syncStateManager.setOnline(true)
                    if (conectado) {
                        examenRepository.sincronizarPendientes()
                        examenRepository.refrescar()
                    }
                }
        }
    }

    private suspend fun poblarDatosDemostracion() {
        val (pdfDemo, imgDemo) = DemoMediaGenerator.asegurarArchivosDemo(this)

        // 1. Usuarios de los 4 roles
        val usuariosPrueba = listOf(
            UserEntity(email = "tecnologo@visionsync.test", passwordHash = "demo1234", nombre = "Tecnólogo Médico Demo", rol = "TECNOLOGO"),
            UserEntity(email = "medico@visionsync.test", passwordHash = "demo1234", nombre = "Dr. Médico Oftalmólogo Demo", rol = "MEDICO"),
            UserEntity(email = "paciente@visionsync.test", passwordHash = "demo1234", nombre = "Paciente Ficticio Uno", rol = "PACIENTE"),
            UserEntity(email = "admin@visionsync.test", passwordHash = "demo1234", nombre = "Administrador Demo", rol = "ADMINISTRADOR"),
            UserEntity(email = "jduarte@gmail.com", passwordHash = "123456", nombre = "José Duarte", rol = "TECNOLOGO"),
            UserEntity(email = "mgarcia@gmail.com", passwordHash = "123456", nombre = "María García", rol = "MEDICO"),
            UserEntity(email = "pperez@gmail.com", passwordHash = "123456", nombre = "Pedro Pérez", rol = "PACIENTE"),
            UserEntity(email = "admin@visionsync.cl", passwordHash = "123456", nombre = "Administrador", rol = "ADMINISTRADOR")
        )
        if (database.userDao().contarUsuarios() == 0) {
            usuariosPrueba.forEach { database.userDao().insertar(it) }
        } else {
            usuariosPrueba.forEach { u ->
                if (database.userDao().obtenerPorEmail(u.email) == null) {
                    database.userDao().insertar(u)
                }
            }
        }

        // 2. Pacientes ficticios locales para gestión del tecnólogo
        val pacientesActuales = database.pacienteDao().observarTodos().first()
        if (pacientesActuales.isEmpty()) {
            listOf(
                PacienteEntity("11111111-1", "Paciente Ficticio Uno"),
                PacienteEntity("22222222-2", "Paciente Ficticio Dos"),
                PacienteEntity("12345678-5", "Camila Valdés Rojas"),
                PacienteEntity("15234567-4", "Roberto Mendoza Silva"),
                PacienteEntity("18765432-1", "Elena Fuentes Castro")
            ).forEach { database.pacienteDao().insertar(it) }
        }

        // 3. Exámenes sintéticos con PDF e Imagen reales y los 6 tipos de informe
        if (database.examenDao().contarTotal() == 0) {
            val examenesDemo = listOf(
                ExamenEntity(
                    pacienteNombre = "Paciente Ficticio Uno",
                    pacienteRut = "11111111-1",
                    tipoExamen = "Agudeza visual",
                    ojo = "Ambos",
                    profesional = "Dr. Médico Oftalmólogo Demo",
                    sucursal = "Sede Central",
                    fecha = "2026-11-28 10:30",
                    archivoUri = pdfDemo.absolutePath,
                    descripcionAccesible = "Informe PDF sintético de agudeza visual 20/20 y 20/25",
                    observaciones = "Agudeza visual conservada con corrección óptica. Control anual.",
                    estado = "Autorizado",
                    ojoEvaluado = "AMBOS",
                    fechaRealizacion = "2026-11-28",
                    fechaValidacion = "2026-11-28",
                    estadoExtendido = "ENTREGADO",
                    tipoInforme = "Agudeza visual",
                    datosInforme = """{"od":"20/20","oi":"20/25"}""",
                    syncState = "SINCRONIZADO"
                ),
                ExamenEntity(
                    pacienteNombre = "Paciente Ficticio Uno",
                    pacienteRut = "11111111-1",
                    tipoExamen = "Retinografía",
                    ojo = "Ambos",
                    profesional = "Dr. Médico Oftalmólogo Demo",
                    sucursal = "Sede Central",
                    fecha = "2026-11-29 11:20",
                    archivoUri = imgDemo.absolutePath,
                    descripcionAccesible = "Imagen sintética de fondo de ojo con papila y mácula conservadas",
                    observaciones = "Fondo de ojo sin signos de retinopatía. Mácula y papila de aspecto sano.",
                    estado = "Autorizado",
                    ojoEvaluado = "AMBOS",
                    fechaRealizacion = "2026-11-29",
                    fechaValidacion = "2026-11-29",
                    estadoExtendido = "ENTREGADO",
                    tipoInforme = "Retinografía",
                    datosInforme = """{"descripcion":"Papila de bordes nítidos y mácula conservada sin exudados"}""",
                    syncState = "SINCRONIZADO"
                ),
                ExamenEntity(
                    pacienteNombre = "Paciente Ficticio Uno",
                    pacienteRut = "11111111-1",
                    tipoExamen = "Tonometría",
                    ojo = "Ambos",
                    profesional = "Tecnólogo Médico Demo",
                    sucursal = "Sede Central",
                    fecha = "2026-11-29 14:15",
                    archivoUri = pdfDemo.absolutePath,
                    descripcionAccesible = "Informe PDF de presión intraocular 14 y 15 mmHg",
                    observaciones = "Presión intraocular dentro de rangos fisiológicos normales.",
                    estado = "Autorizado",
                    ojoEvaluado = "AMBOS",
                    fechaRealizacion = "2026-11-29",
                    fechaValidacion = "2026-11-29",
                    estadoExtendido = "VALIDADO",
                    tipoInforme = "Tonometría",
                    datosInforme = """{"pioOd":14,"pioOi":15}""",
                    syncState = "SINCRONIZADO"
                ),
                ExamenEntity(
                    pacienteNombre = "Paciente Ficticio Dos",
                    pacienteRut = "22222222-2",
                    tipoExamen = "Campimetría",
                    ojo = "Derecho",
                    profesional = "Tecnólogo Médico Demo",
                    sucursal = "Sucursal Providencia",
                    fecha = "2026-11-30 09:00",
                    archivoUri = pdfDemo.absolutePath,
                    descripcionAccesible = "Campo visual automatizado ojo derecho",
                    observaciones = "Pendiente de validación y firma médica.",
                    estado = "Pendiente",
                    ojoEvaluado = "OD",
                    fechaRealizacion = "2026-11-30",
                    estadoExtendido = "PENDIENTE_VALIDACION",
                    tipoInforme = "Campimetría",
                    datosInforme = """{"md":-1.4,"psd":1.8}""",
                    syncState = "SINCRONIZADO"
                ),
                ExamenEntity(
                    pacienteNombre = "Camila Valdés Rojas",
                    pacienteRut = "12345678-5",
                    tipoExamen = "Topografía corneal",
                    ojo = "Izquierdo",
                    profesional = "Tecnólogo Médico Demo",
                    sucursal = "Sucursal Norte",
                    fecha = "2026-11-30 16:40",
                    archivoUri = imgDemo.absolutePath,
                    descripcionAccesible = "Mapa topográfico corneal sintético K1 43.2 y K2 44.1 dioptrías",
                    observaciones = "Astigmatismo regular leve, pendiente de autorización final.",
                    estado = "Revisado",
                    ojoEvaluado = "OI",
                    fechaRealizacion = "2026-11-30",
                    fechaValidacion = "2026-11-30",
                    estadoExtendido = "VALIDADO",
                    tipoInforme = "Topografía corneal",
                    datosInforme = """{"k1":43.2,"k2":44.1}""",
                    syncState = "SINCRONIZADO"
                )
            )
            database.examenDao().insertarTodos(examenesDemo)
        } else {
            // Limpiar cualquier estado ERROR previo y asociar PDF/imagen demo si algún registro previo no tenía adjunto
            val existentes = database.examenDao().obtenerTodos()
            existentes.forEach { ex ->
                if (ex.syncState == "ERROR" || ex.archivoUri == null) {
                    val nuevoAdjunto = ex.archivoUri ?: if (ex.tipoExamen.contains("Retino", true) || ex.tipoExamen.contains("Topo", true)) {
                        imgDemo.absolutePath
                    } else {
                        pdfDemo.absolutePath
                    }
                    database.examenDao().insertar(
                        ex.copy(syncState = "SINCRONIZADO", archivoUri = nuevoAdjunto)
                    )
                }
            }
        }

        // 4. Historial de auditoría demostrativo para el panel Administrador
        if (database.consultaDao().contarTotal() == 0) {
            val todosExamenes = database.examenDao().obtenerTodos()
            val todosUsuarios = database.userDao().obtenerTodos()
            val primerExamenId = todosExamenes.firstOrNull()?.id
            val primerUsuarioId = todosUsuarios.firstOrNull()?.id
            if (primerExamenId != null) {
                listOf(
                    ConsultaEntity(
                        examenId = primerExamenId,
                        usuarioId = primerUsuarioId,
                        accion = ConsultaEntity.ACCION_CREADO,
                        estadoAnterior = null,
                        estadoNuevo = "Pendiente",
                        comentario = "Registro inicial del examen oftalmológico en sucursal",
                        fecha = "2026-11-28T10:30:00Z",
                        rolUsuario = "TECNOLOGO"
                    ),
                    ConsultaEntity(
                        examenId = primerExamenId,
                        usuarioId = primerUsuarioId,
                        accion = ConsultaEntity.ACCION_ENTREGADO,
                        estadoAnterior = "Pendiente",
                        estadoNuevo = "Autorizado",
                        comentario = "Validado y autorizado para visualización del paciente",
                        fecha = "2026-11-28T12:15:00Z",
                        rolUsuario = "MEDICO"
                    )
                ).forEach { database.consultaDao().insertar(it) }
            }
        }
    }
}
