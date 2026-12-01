package com.duoc.visionsyncc1

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.navigation.NavType
import androidx.navigation.navArgument
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.duoc.visionsyncc1.navigation.Rutas
import com.duoc.visionsyncc1.ui.components.VisorImagen
import com.duoc.visionsyncc1.ui.components.VisorPdf
import com.duoc.visionsyncc1.ui.screens.*
import com.duoc.visionsyncc1.ui.screens.admin.AdminAuditoriaScreen
import com.duoc.visionsyncc1.ui.screens.admin.AdminCatalogoScreen
import com.duoc.visionsyncc1.ui.screens.admin.AdminDashboardScreen
import com.duoc.visionsyncc1.ui.screens.admin.AdminDatosPruebaScreen
import com.duoc.visionsyncc1.ui.screens.admin.AdminUsuariosScreen
import com.duoc.visionsyncc1.ui.theme.VisionSyncTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIntent(intent)
        setContent {
            VisionSyncTheme {
                // Surface fija el color de texto por defecto (onBackground) en
                // todas las pantallas, también en modo oscuro.
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    AppNavigation(navDestination = navDestination)
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    private var navDestination: String? = null
        private set

    private fun handleIntent(intent: Intent) {
        val action = intent.action
        val destination = intent.getStringExtra("nav_destination")
        if (action == Intent.ACTION_VIEW && destination != null) {
            navDestination = destination
        }
    }
}

/**
 * Composable para observar cambios en navDestination y navegar
 */
@Composable
fun AppNavigation(
    modifier: Modifier = Modifier,
    navDestination: String? = null
) {
    val navDestinationState = remember { mutableStateOf(navDestination) }

    // Actualizar estado si viene del intent
    if (navDestination != null && navDestinationState.value != navDestination) {
        navDestinationState.value = navDestination
    }

    // La navegación real se maneja en AppNavigationImpl
    AppNavigationImpl(modifier, navDestinationState)
}

@Composable
private fun AppNavigationImpl(
    modifier: Modifier,
    navDestinationState: MutableState<String?>
) {
    val navController = rememberNavController()

    // Manejar deep link desde notificación
    LaunchedEffect(navDestinationState.value) {
        val destination = navDestinationState.value
        if (destination != null) {
            navDestinationState.value = null // Consumir el destino
            when {
                destination == Rutas.DASH_TECNOLOGO -> {
                    navController.navigate(Rutas.DASH_TECNOLOGO) {
                        popUpTo(Rutas.LOGIN) { inclusive = true }
                    }
                }
                destination.startsWith("detalle/") -> {
                    navController.navigate(destination)
                }
                else -> {
                    // Para otros destinos, navegar directamente
                    navController.navigate(destination)
                }
            }
        }
    }

    androidx.navigation.compose.NavHost(
        navController = navController,
        startDestination = Rutas.LOGIN,
        modifier = modifier
    ) {
        // Login - Pantalla inicial
        composable(Rutas.LOGIN) {
            LoginScreen(
                onLoginExitoso = { user: com.duoc.visionsyncc1.model.UserEntity ->
                    when (user.rol) {
                        "TECNOLOGO" -> navController.navigate(Rutas.DASH_TECNOLOGO) {
                            popUpTo(Rutas.LOGIN) { inclusive = true }
                        }
                        "MEDICO" -> navController.navigate(Rutas.DASH_MEDICO) {
                            popUpTo(Rutas.LOGIN) { inclusive = true }
                        }
                        "PACIENTE" -> navController.navigate(Rutas.DASH_PACIENTE) {
                            popUpTo(Rutas.LOGIN) { inclusive = true }
                        }
                        "ADMINISTRADOR" -> navController.navigate(Rutas.DASH_ADMIN) {
                            popUpTo(Rutas.LOGIN) { inclusive = true }
                        }
                        else -> navController.navigate(Rutas.LOGIN)
                    }
                },
                onVolver = { /* No hay vuelta atrás desde login inicial */ }
            )
        }

        // RF1: Flujo Tecnólogo - Dashboard
        composable(Rutas.DASH_TECNOLOGO) {
            DashTecnologoScreen(
                onNuevoExamen = { navController.navigate(Rutas.REGISTRO_EXAMEN) },
                onGestionarPacientes = { navController.navigate(Rutas.PACIENTE) },
                onCerrarSesion = { navController.navigate(Rutas.LOGIN) { popUpTo(Rutas.LOGIN) { inclusive = true } } },
                onVerFhir = { navController.navigate(Rutas.FHIR_PACIENTES) }
            )
        }

        // RF2 y RF3: Formulario y selector de archivos
        composable(Rutas.REGISTRO_EXAMEN) {
            RegistroExamenScreen(
                onVolver = { navController.popBackStack() },
                onGuardadoExitoso = { navController.navigate(Rutas.CONFIRMACION) }
            )
        }

        // Confirmación de registro exitoso
        composable(Rutas.CONFIRMACION) {
            ConfirmacionScreen(
                onNuevo = { navController.popBackStack(Rutas.REGISTRO_EXAMEN, inclusive = false) },
                onInicio = { navController.popBackStack(Rutas.DASH_TECNOLOGO, inclusive = false) }
            )
        }

        // Pantalla de Pacientes (Tecnólogo)
        composable(Rutas.PACIENTE) {
            PacienteScreen(
                onVolver = { navController.popBackStack() },
                onPacienteSeleccionado = { nombre, rut ->
                    navController.popBackStack()
                    // Pasar los datos al formulario de examen vía ViewModel
                }
            )
        }

        // Flujo Médico - Dashboard (Buscador)
        composable(Rutas.DASH_MEDICO) {
            BuscadorScreen(
                onExamenSeleccionado = { id ->
                    navController.navigate(Rutas.DETALLE.replace("{id}", id.toString()))
                },
                onVolver = { navController.navigate(Rutas.LOGIN) { popUpTo(Rutas.LOGIN) { inclusive = true } } },
                navController = navController
            )
        }

        // Flujo Médico - Detalle de examen
        composable(
            route = Rutas.DETALLE,
            arguments = listOf(navArgument("id") { type = NavType.IntType })
        ) { backStackEntry ->
            val id = backStackEntry.arguments?.getInt("id") ?: -1
            DetalleExamenScreen(
                examenId = id,
                onVolver = { navController.popBackStack() },
                onExamenAutorizado = { navController.popBackStack() }
            )
        }

        // RF6: Portal del Paciente (Integrante C)
        composable(Rutas.DASH_PACIENTE) {
            DashPacienteScreen(
                onVerResumen = { id ->
                    navController.navigate(Rutas.RESUMEN.replace("{id}", id.toString()))
                },
                onCerrarSesion = { navController.navigate(Rutas.LOGIN) { popUpTo(Rutas.LOGIN) { inclusive = true } } }
            )
        }

        // RF6: Resumen de un examen autorizado
        composable(
            route = Rutas.RESUMEN,
            arguments = listOf(navArgument("id") { type = NavType.IntType })
        ) { backStackEntry ->
            val id = backStackEntry.arguments?.getInt("id") ?: -1
            ResumenExamenScreen(
                examenId = id,
                onVolver = { navController.popBackStack() }
            )
        }

        // API Externa: Pacientes FHIR
        composable(Rutas.FHIR_PACIENTES) {
            FhirPacientesScreen(
                onVolver = { navController.popBackStack() }
            )
        }

        // ===== ADMIN ROUTES =====
        // Dashboard Admin
        composable(Rutas.DASH_ADMIN) {
            AdminDashboardScreen(
                onUsuarios = { navController.navigate(Rutas.ADMIN_USUARIOS) },
                onCatalogo = { navController.navigate(Rutas.ADMIN_CATALOGO) },
                onDatosPrueba = { navController.navigate(Rutas.ADMIN_DATOS_PRUEBA) },
                onAuditoria = { navController.navigate(Rutas.ADMIN_AUDITORIA) },
                onCerrarSesion = { navController.navigate(Rutas.LOGIN) { popUpTo(Rutas.LOGIN) { inclusive = true } } }
            )
        }

        // Admin Usuarios
        composable(Rutas.ADMIN_USUARIOS) {
            AdminUsuariosScreen(
                onVolver = { navController.popBackStack() }
            )
        }

        // Admin Catálogo
        composable(Rutas.ADMIN_CATALOGO) {
            AdminCatalogoScreen(
                onVolver = { navController.popBackStack() }
            )
        }

        // Admin Datos de Prueba
        composable(Rutas.ADMIN_DATOS_PRUEBA) {
            AdminDatosPruebaScreen(
                onVolver = { navController.popBackStack() }
            )
        }

        // Admin Auditoría
        composable(Rutas.ADMIN_AUDITORIA) {
            AdminAuditoriaScreen(
                onVolver = { navController.popBackStack() }
            )
        }

        // Visor de PDF
        composable(
            route = "${Rutas.VISOR_PDF}?archivoUri={archivoUri}&descripcion={descripcion}",
            arguments = listOf(
                navArgument("archivoUri") { type = NavType.StringType; defaultValue = "" },
                navArgument("descripcion") { type = NavType.StringType; defaultValue = "Informe médico" }
            )
        ) { backStackEntry ->
            val archivoUri = backStackEntry.arguments?.getString("archivoUri") ?: ""
            val descripcion = backStackEntry.arguments?.getString("descripcion") ?: "Informe médico"
            val archivo = java.io.File(archivoUri)
            VisorPdf(
                archivo = archivo,
                descripcionAccesible = descripcion,
                onCerrar = { navController.popBackStack() }
            )
        }

        // Visor de Imagen
        composable(
            route = "${Rutas.VISOR_IMAGEN}?archivoUri={archivoUri}&descripcion={descripcion}",
            arguments = listOf(
                navArgument("archivoUri") { type = NavType.StringType; defaultValue = "" },
                navArgument("descripcion") { type = NavType.StringType; defaultValue = "Imagen médica" }
            )
        ) { backStackEntry ->
            val archivoUri = backStackEntry.arguments?.getString("archivoUri") ?: ""
            val descripcion = backStackEntry.arguments?.getString("descripcion") ?: "Imagen médica"
            val archivo = java.io.File(archivoUri)
            VisorImagen(
                archivo = archivo,
                descripcion = descripcion,
                onCerrar = { navController.popBackStack() }
            )
        }

        // Pantalla de Pacientes de Prueba (API Externa) - Rol Médico
        composable(Rutas.PACIENTES_PRUEBA) {
            PacientesPruebaScreen(
                onVolver = { navController.popBackStack() }
            )
        }
    }
}