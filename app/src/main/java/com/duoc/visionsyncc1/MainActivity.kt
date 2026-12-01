package com.duoc.visionsyncc1

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.duoc.visionsyncc1.model.UserEntity
import com.duoc.visionsyncc1.navigation.Rutas
import com.duoc.visionsyncc1.ui.components.BarraAccesibilidadFuente
import com.duoc.visionsyncc1.ui.components.VisorImagen
import com.duoc.visionsyncc1.ui.components.VisorPdf
import com.duoc.visionsyncc1.ui.screens.*
import com.duoc.visionsyncc1.ui.screens.admin.AdminAuditoriaScreen
import com.duoc.visionsyncc1.ui.screens.admin.AdminCatalogoScreen
import com.duoc.visionsyncc1.ui.screens.admin.AdminDashboardScreen
import com.duoc.visionsyncc1.ui.screens.admin.AdminDatosPruebaScreen
import com.duoc.visionsyncc1.ui.screens.admin.AdminUsuariosScreen
import com.duoc.visionsyncc1.ui.theme.VisionSyncTheme
import com.duoc.visionsyncc1.viewmodel.AccesibilidadViewModel
import com.duoc.visionsyncc1.viewmodel.AppViewModelProvider

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        solicitarPermisoNotificaciones()
        handleIntent(intent)
        setContent {
            val accesibilidadVm: AccesibilidadViewModel = viewModel(factory = AppViewModelProvider.Factory)
            val preferenciaOscuro by accesibilidadVm.modoOscuro.collectAsState()
            val oscuroEfectivo = preferenciaOscuro ?: isSystemInDarkTheme()

            VisionSyncTheme(darkTheme = oscuroEfectivo) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    AppNavigation(
                        navDestination = navDestination,
                        esModoOscuro = oscuroEfectivo,
                        accesibilidadViewModel = accesibilidadVm
                    )
                }
            }
        }
    }

    private fun solicitarPermisoNotificaciones() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val estado = ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
            if (estado != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(
                    this,
                    arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                    1001
                )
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

@Composable
fun AppNavigation(
    modifier: Modifier = Modifier,
    navDestination: String? = null,
    esModoOscuro: Boolean = false,
    accesibilidadViewModel: AccesibilidadViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val navDestinationState = remember { mutableStateOf(navDestination) }
    val escalaFuente by accesibilidadViewModel.escalaFuente.collectAsState()
    val densidadBase = LocalDensity.current

    if (navDestination != null && navDestinationState.value != navDestination) {
        navDestinationState.value = navDestination
    }

    CompositionLocalProvider(
        LocalDensity provides Density(
            density = densidadBase.density,
            fontScale = densidadBase.fontScale * escalaFuente
        )
    ) {
        AppNavigationImpl(
            modifier = modifier,
            navDestinationState = navDestinationState,
            escalaFuente = escalaFuente,
            esModoOscuro = esModoOscuro,
            onDisminuirFuente = accesibilidadViewModel::disminuirFuente,
            onAumentarFuente = accesibilidadViewModel::aumentarFuente,
            onRestablecerFuente = accesibilidadViewModel::restablecerFuente,
            onAlternarTema = { accesibilidadViewModel.alternarModoOscuro(esModoOscuro) }
        )
    }
}

@Composable
private fun AppNavigationImpl(
    modifier: Modifier,
    navDestinationState: MutableState<String?>,
    escalaFuente: Float,
    esModoOscuro: Boolean,
    onDisminuirFuente: () -> Unit,
    onAumentarFuente: () -> Unit,
    onRestablecerFuente: () -> Unit,
    onAlternarTema: () -> Unit
) {
    val navController = rememberNavController()
    var usuarioActual by remember { mutableStateOf<UserEntity?>(null) }
    val entradaActual by navController.currentBackStackEntryAsState()
    val rutaActual = entradaActual?.destination?.route
    val enPantallaPublica = rutaActual in setOf(
        null, Rutas.LOGIN, Rutas.REGISTRO_USUARIO, Rutas.RECUPERAR_CONTRASENA, Rutas.MI_PERFIL
    )

    LaunchedEffect(navDestinationState.value) {
        val destination = navDestinationState.value
        if (destination != null) {
            navDestinationState.value = null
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
                    navController.navigate(destination)
                }
            }
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        BarraAccesibilidadFuente(
            escalaActual = escalaFuente,
            esModoOscuro = esModoOscuro,
            onDisminuir = onDisminuirFuente,
            onAumentar = onAumentarFuente,
            onRestablecer = onRestablecerFuente,
            onAlternarTema = onAlternarTema,
            mostrarMiPerfil = !enPantallaPublica && usuarioActual != null,
            onIrAMiPerfil = { navController.navigate(Rutas.MI_PERFIL) }
        )

        NavHost(
            navController = navController,
            startDestination = Rutas.LOGIN,
            modifier = Modifier.weight(1f),
            enterTransition = { fadeIn(animationSpec = tween(220)) },
            exitTransition = { fadeOut(animationSpec = tween(180)) }
        ) {
            composable(Rutas.LOGIN) {
                LoginScreen(
                    onLoginExitoso = { user: UserEntity ->
                        usuarioActual = user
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
                    onVolver = { },
                    onIrARegistro = { navController.navigate(Rutas.REGISTRO_USUARIO) },
                    onIrARecuperar = { navController.navigate(Rutas.RECUPERAR_CONTRASENA) }
                )
            }

            composable(Rutas.REGISTRO_USUARIO) {
                RegistroUsuarioScreen(onVolver = { navController.popBackStack() })
            }

            composable(Rutas.RECUPERAR_CONTRASENA) {
                RecuperarContrasenaScreen(onVolver = { navController.popBackStack() })
            }

            composable(Rutas.MI_PERFIL) {
                MiPerfilScreen(
                    usuarioActual = usuarioActual,
                    onUsuarioActualizado = { usuarioActual = it },
                    onVolver = { navController.popBackStack() }
                )
            }

            composable(Rutas.DASH_TECNOLOGO) {
                DashTecnologoScreen(
                    onNuevoExamen = { navController.navigate(Rutas.REGISTRO_EXAMEN) },
                    onGestionarPacientes = { navController.navigate(Rutas.PACIENTE) },
                    onCerrarSesion = {
                        usuarioActual = null
                        navController.navigate(Rutas.LOGIN) { popUpTo(Rutas.LOGIN) { inclusive = true } }
                    },
                    onVerFhir = { navController.navigate(Rutas.FHIR_PACIENTES) }
                )
            }

            composable(Rutas.REGISTRO_EXAMEN) {
                RegistroExamenScreen(
                    onVolver = { navController.popBackStack() },
                    onGuardadoExitoso = { navController.navigate(Rutas.CONFIRMACION) }
                )
            }

            composable(Rutas.CONFIRMACION) {
                ConfirmacionScreen(
                    onNuevo = { navController.popBackStack(Rutas.REGISTRO_EXAMEN, inclusive = false) },
                    onInicio = { navController.popBackStack(Rutas.DASH_TECNOLOGO, inclusive = false) }
                )
            }

            composable(Rutas.PACIENTE) {
                PacienteScreen(
                    onVolver = { navController.popBackStack() },
                    onPacienteSeleccionado = { _, _ -> navController.popBackStack() }
                )
            }

            composable(Rutas.DASH_MEDICO) {
                BuscadorScreen(
                    onExamenSeleccionado = { id ->
                        navController.navigate(Rutas.DETALLE.replace("{id}", id.toString()))
                    },
                    onVolver = {
                        usuarioActual = null
                        navController.navigate(Rutas.LOGIN) { popUpTo(Rutas.LOGIN) { inclusive = true } }
                    },
                    navController = navController
                )
            }

            composable(
                route = Rutas.DETALLE,
                arguments = listOf(navArgument("id") { type = NavType.IntType })
            ) { backStackEntry ->
                val id = backStackEntry.arguments?.getInt("id") ?: -1
                DetalleExamenScreen(
                    examenId = id,
                    onVolver = { navController.popBackStack() },
                    onExamenAutorizado = { navController.popBackStack() },
                    navController = navController
                )
            }

            composable(Rutas.DASH_PACIENTE) {
                DashPacienteScreen(
                    onVerResumen = { id ->
                        navController.navigate(Rutas.RESUMEN.replace("{id}", id.toString()))
                    },
                    onCerrarSesion = {
                        usuarioActual = null
                        navController.navigate(Rutas.LOGIN) { popUpTo(Rutas.LOGIN) { inclusive = true } }
                    }
                )
            }

            composable(
                route = Rutas.RESUMEN,
                arguments = listOf(navArgument("id") { type = NavType.IntType })
            ) { backStackEntry ->
                val id = backStackEntry.arguments?.getInt("id") ?: -1
                ResumenExamenScreen(
                    examenId = id,
                    onVolver = { navController.popBackStack() },
                    navController = navController
                )
            }

            composable(Rutas.FHIR_PACIENTES) {
                FhirPacientesScreen(onVolver = { navController.popBackStack() })
            }

            composable(Rutas.DASH_ADMIN) {
                AdminDashboardScreen(
                    onUsuarios = { navController.navigate(Rutas.ADMIN_USUARIOS) },
                    onCatalogo = { navController.navigate(Rutas.ADMIN_CATALOGO) },
                    onDatosPrueba = { navController.navigate(Rutas.ADMIN_DATOS_PRUEBA) },
                    onAuditoria = { navController.navigate(Rutas.ADMIN_AUDITORIA) },
                    onCerrarSesion = {
                        usuarioActual = null
                        navController.navigate(Rutas.LOGIN) { popUpTo(Rutas.LOGIN) { inclusive = true } }
                    }
                )
            }

            composable(Rutas.ADMIN_USUARIOS) {
                AdminUsuariosScreen(onVolver = { navController.popBackStack() })
            }

            composable(Rutas.ADMIN_CATALOGO) {
                AdminCatalogoScreen(onVolver = { navController.popBackStack() })
            }

            composable(Rutas.ADMIN_DATOS_PRUEBA) {
                AdminDatosPruebaScreen(onVolver = { navController.popBackStack() })
            }

            composable(Rutas.ADMIN_AUDITORIA) {
                AdminAuditoriaScreen(onVolver = { navController.popBackStack() })
            }

            composable(
                route = "${Rutas.VISOR_PDF}?archivoUri={archivoUri}&descripcion={descripcion}",
                arguments = listOf(
                    navArgument("archivoUri") { type = NavType.StringType; defaultValue = "" },
                    navArgument("descripcion") { type = NavType.StringType; defaultValue = "Informe médico" }
                )
            ) { backStackEntry ->
                val archivoUri = backStackEntry.arguments?.getString("archivoUri") ?: ""
                val descripcion = backStackEntry.arguments?.getString("descripcion") ?: "Informe médico"
                VisorPdf(
                    archivo = java.io.File(archivoUri),
                    descripcionAccesible = descripcion,
                    onCerrar = { navController.popBackStack() },
                    uriOriginal = archivoUri
                )
            }

            composable(
                route = "${Rutas.VISOR_IMAGEN}?archivoUri={archivoUri}&descripcion={descripcion}",
                arguments = listOf(
                    navArgument("archivoUri") { type = NavType.StringType; defaultValue = "" },
                    navArgument("descripcion") { type = NavType.StringType; defaultValue = "Imagen médica" }
                )
            ) { backStackEntry ->
                val archivoUri = backStackEntry.arguments?.getString("archivoUri") ?: ""
                val descripcion = backStackEntry.arguments?.getString("descripcion") ?: "Imagen médica"
                VisorImagen(
                    archivo = java.io.File(archivoUri),
                    descripcion = descripcion,
                    onCerrar = { navController.popBackStack() },
                    uriOriginal = archivoUri
                )
            }

            composable(Rutas.PACIENTES_PRUEBA) {
                PacientesPruebaScreen(onVolver = { navController.popBackStack() })
            }
        }
    }
}
