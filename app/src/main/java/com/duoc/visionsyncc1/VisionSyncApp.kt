package com.duoc.visionsyncc1

import android.app.Application
import com.duoc.visionsyncc1.data.AppDatabase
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
import com.duoc.visionsyncc1.util.NotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

/**
 * Application class: crea la base de datos y los repositorios una sola vez
 * (Singleton) y los deja disponibles para AppViewModelProvider.
 */
class VisionSyncApp : Application() {

    // Base de datos
    val database: AppDatabase by lazy { AppDatabase.getInstance(this) }

    // Almacenamiento de token cifrado
    val tokenStorage: TokenStorage by lazy { TokenStorage(this) }

    // Módulo de red (Retrofit + APIs)
    val visionSyncApi: com.duoc.visionsyncc1.network.VisionSyncApi by lazy {
        NetworkModule.provideVisionSyncApi(this, tokenStorage)
    }

    val fhirApi: com.duoc.visionsyncc1.network.FhirApi by lazy {
        NetworkModule.provideFhirApi()
    }

    // Data sources remotos (para testing con MockK)
    val examenRemoteDataSource: ExamenRemoteDataSourceImpl by lazy {
        ExamenRemoteDataSourceImpl(visionSyncApi)
    }

    // Manager de estado de sincronización
    val syncStateManager: SyncStateManager by lazy { SyncStateManager() }

    // Helper de notificaciones
    val notificationHelper: NotificationHelper by lazy { NotificationHelper(this) }

    // Repositorios
    val examenRepository: ExamenRepository by lazy {
        ExamenRepository(
            dao = database.examenDao(),
            remote = examenRemoteDataSource,
            syncStateManager = syncStateManager,
            notificationHelper = notificationHelper
        )
    }

    val authRepository: AuthRepository by lazy {
        AuthRepository(visionSyncApi, tokenStorage)
    }

    val adminRepository: AdminRepository by lazy {
        AdminRepository(database, visionSyncApi)
    }

    val fhirRepository: FhirRepository by lazy {
        FhirRepository(fhirApi)
    }

    val consultaRepository: ConsultaRepository by lazy {
        ConsultaRepository(database.consultaDao())
    }

    val pacienteRepository: PacienteRepository by lazy {
        PacienteRepository(database.pacienteDao())
    }

    // Repositorio local de usuarios (para login offline/seed)
    val userRepository: UserRepository by lazy {
        UserRepository(database.userDao())
    }

    override fun onCreate() {
        super.onCreate()
        // Crear canal de notificaciones
        notificationHelper.crearCanal()
        // Iniciar observación de conexión para sincronización automática
        iniciarObservacionConexion()
        // Poblar base de datos con usuarios de prueba
        CoroutineScope(Dispatchers.IO).launch {
            poblarUsuariosPrueba()
        }
    }

    private fun iniciarObservacionConexion() {
        CoroutineScope(Dispatchers.IO).launch {
            com.duoc.visionsyncc1.util.observarConexion(this@VisionSyncApp)
                .distinctUntilChanged()
                .collect { conectado ->
                    syncStateManager.setOnline(conectado)
                    if (conectado) {
                        // Al reconectar: sincronizar pendientes y refrescar
                        examenRepository.sincronizarPendientes()
                        examenRepository.refrescar()
                    }
                }
        }
    }

    private suspend fun poblarUsuariosPrueba() {
        val count = database.userDao().contarUsuarios()
        if (count == 0) {
            val usuariosPrueba = listOf(
                // Usuarios alineados con el backend Spring Boot (contraseña: demo1234)
                UserEntity(email = "tecnologo@visionsync.test", passwordHash = "demo1234", nombre = "Tecnólogo Médico Demo", rol = "TECNOLOGO"),
                UserEntity(email = "medico@visionsync.test", passwordHash = "demo1234", nombre = "Dr. Médico Oftalmólogo Demo", rol = "MEDICO"),
                UserEntity(email = "paciente@visionsync.test", passwordHash = "demo1234", nombre = "Paciente Ficticio Uno", rol = "PACIENTE"),
                UserEntity(email = "admin@visionsync.test", passwordHash = "demo1234", nombre = "Administrador Demo", rol = "ADMINISTRADOR"),
                // Usuarios locales históricos (contraseña: 123456)
                UserEntity(email = "jduarte@gmail.com", passwordHash = "123456", nombre = "José Duarte", rol = "TECNOLOGO"),
                UserEntity(email = "mgarcia@gmail.com", passwordHash = "123456", nombre = "María García", rol = "MEDICO"),
                UserEntity(email = "pperez@gmail.com", passwordHash = "123456", nombre = "Pedro Pérez", rol = "PACIENTE"),
                UserEntity(email = "admin@visionsync.cl", passwordHash = "123456", nombre = "Administrador", rol = "ADMINISTRADOR")
            )
            usuariosPrueba.forEach { database.userDao().insertar(it) }
        }

        if (database.examenDao().contarTotal() == 0) {
            val examenesDemo = listOf(
                com.duoc.visionsyncc1.model.ExamenEntity(
                    pacienteNombre = "Paciente Ficticio Uno",
                    pacienteRut = "11111111-1",
                    tipoExamen = "Agudeza visual",
                    ojo = "Ambos",
                    profesional = "Dr. Médico Oftalmólogo Demo",
                    sucursal = "Sede Central",
                    fecha = "2026-11-28 10:30",
                    archivoUri = null,
                    descripcionAccesible = "Informe sintético de agudeza visual",
                    observaciones = "Agudeza visual conservada con corrección óptica.",
                    estado = "Autorizado",
                    ojoEvaluado = "AMBOS",
                    estadoExtendido = "ENTREGADO",
                    tipoInforme = "Agudeza visual",
                    datosInforme = """{"od":"20/20","oi":"20/25"}""",
                    syncState = "SINCRONIZADO"
                ),
                com.duoc.visionsyncc1.model.ExamenEntity(
                    pacienteNombre = "Paciente Ficticio Uno",
                    pacienteRut = "11111111-1",
                    tipoExamen = "Tonometría",
                    ojo = "Ambos",
                    profesional = "Tecnólogo Médico Demo",
                    sucursal = "Sede Central",
                    fecha = "2026-11-29 14:15",
                    archivoUri = null,
                    descripcionAccesible = "Medición simulada de presión intraocular",
                    observaciones = "Presión intraocular dentro de rangos normales.",
                    estado = "Autorizado",
                    ojoEvaluado = "AMBOS",
                    estadoExtendido = "VALIDADO",
                    tipoInforme = "Tonometría",
                    datosInforme = """{"pioOd":14,"pioOi":15}""",
                    syncState = "SINCRONIZADO"
                ),
                com.duoc.visionsyncc1.model.ExamenEntity(
                    pacienteNombre = "Paciente Ficticio Dos",
                    pacienteRut = "22222222-2",
                    tipoExamen = "Campimetría",
                    ojo = "Derecho",
                    profesional = "Tecnólogo Médico Demo",
                    sucursal = "Sucursal Providencia",
                    fecha = "2026-11-30 09:00",
                    archivoUri = null,
                    descripcionAccesible = "Campo visual automatizado ojo derecho",
                    observaciones = "Pendiente de validación médica.",
                    estado = "Pendiente",
                    ojoEvaluado = "OD",
                    estadoExtendido = "PENDIENTE_VALIDACION",
                    tipoInforme = "Campimetría",
                    datosInforme = """{"md":-1.4,"psd":1.8}""",
                    syncState = "SINCRONIZADO"
                )
            )
            database.examenDao().insertarTodos(examenesDemo)
        }
    }
}