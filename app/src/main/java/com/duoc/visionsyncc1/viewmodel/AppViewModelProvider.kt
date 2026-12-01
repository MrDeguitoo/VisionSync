package com.duoc.visionsyncc1.viewmodel

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.duoc.visionsyncc1.VisionSyncApp

/**
 * Fábrica centralizada de ViewModels que necesitan repositorios.
 * Uso en una pantalla:  viewModel(factory = AppViewModelProvider.Factory)
 */
object AppViewModelProvider {
    val Factory = viewModelFactory {
        initializer {
            PacienteViewModel(
                examenRepository = visionSyncApp().examenRepository,
                pacienteRepository = visionSyncApp().pacienteRepository
            )
        }
        initializer {
            ResumenExamenViewModel(visionSyncApp().examenRepository)
        }
        initializer {
            ExamenesViewModel(visionSyncApp().examenRepository)
        }
        initializer {
            RegistroExamenViewModel(visionSyncApp().examenRepository)
        }
        initializer {
            LoginViewModel(
                authRepository = visionSyncApp().authRepository,
                userRepository = visionSyncApp().userRepository
            )
        }
        initializer {
            CuentaViewModel(
                authRepository = visionSyncApp().authRepository,
                userRepository = visionSyncApp().userRepository
            )
        }
        initializer {
            val prefs = visionSyncApp().getSharedPreferences("visionsync_prefs", android.content.Context.MODE_PRIVATE)
            val inicial = prefs.getFloat("escala_fuente", AccesibilidadViewModel.ESCALA_POR_DEFECTO)
            val modoGuardado = if (prefs.contains("modo_oscuro")) prefs.getBoolean("modo_oscuro", false) else null
            AccesibilidadViewModel(
                escalaInicial = inicial,
                modoOscuroInicial = modoGuardado,
                onGuardarEscala = { prefs.edit().putFloat("escala_fuente", it).apply() },
                onGuardarModoOscuro = { valor ->
                    if (valor == null) prefs.edit().remove("modo_oscuro").apply()
                    else prefs.edit().putBoolean("modo_oscuro", valor).apply()
                }
            )
        }
        initializer {
            FhirViewModel(visionSyncApp().fhirRepository)
        }
        initializer {
            DashTecnologoViewModel(visionSyncApp().examenRepository)
        }
        initializer {
            AdminViewModel(
                visionSyncApp().examenRepository,
                visionSyncApp().userRepository,
                visionSyncApp().consultaRepository
            )
        }
        initializer {
            PacientesPruebaViewModel()
        }
        // Aquí se agregan los ViewModels de A y B cuando usen Room.
    }
}

fun CreationExtras.visionSyncApp(): VisionSyncApp =
    this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as VisionSyncApp