package com.duoc.visionsyncc1.ui.screens

import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.duoc.visionsyncc1.model.Informe
import com.duoc.visionsyncc1.navigation.Rutas
import com.duoc.visionsyncc1.ui.components.EstadoConexion
import com.duoc.visionsyncc1.util.NotificationHelper
import com.duoc.visionsyncc1.viewmodel.AppViewModelProvider
import com.duoc.visionsyncc1.viewmodel.ExamenesViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetalleExamenScreen(
    examenId: Int,
    onVolver: () -> Unit,
    onExamenAutorizado: () -> Unit,
    navController: NavController? = null,
    viewModel: ExamenesViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val examenes by viewModel.examenesFiltrados.collectAsState()
    val examen = examenes.find { it.id == examenId }
    val context = LocalContext.current

    var observaciones by remember { mutableStateOf("") }
    var mostrarError by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Detalle del Examen", modifier = Modifier.semantics { heading() }) },
                navigationIcon = {
                    IconButton(onClick = onVolver) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                },
                actions = { EstadoConexion() }
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
        ) {
            if (examen == null) {
                Text(
                    text = "Examen no encontrado.",
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(24.dp),
                    style = MaterialTheme.typography.bodyLarge
                )
            } else {
                val e = examen
                val informePolimorfico = remember(e.tipoInforme, e.datosInforme) {
                    if (e.tipoInforme.isNotBlank() || e.datosInforme.isNotBlank()) {
                        runCatching {
                            Informe.parsear(e.tipoInforme.ifBlank { e.tipoExamen }, e.datosInforme)
                        }.getOrNull()
                    } else null
                }

                Column(
                    modifier = Modifier
                        .padding(20.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Tarjeta celeste con texto blanco puro de alto contraste
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = e.tipoExamen,
                                modifier = Modifier.semantics { heading() },
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            HorizontalDivider(color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.3f))
                            InfoRowCeleste("Paciente", e.pacienteNombre)
                            InfoRowCeleste("RUT", e.pacienteRut)
                            InfoRowCeleste("Fecha", e.fecha)
                            if (e.profesional.isNotBlank()) InfoRowCeleste("Profesional", e.profesional)
                            if (e.sucursal.isNotBlank()) InfoRowCeleste("Sucursal", e.sucursal)
                            e.archivoUri?.let { uri ->
                                val esPdf = uri.lowercase().endsWith(".pdf")
                                val descripcion = e.descripcionAccesible.ifBlank {
                                    "${e.tipoExamen}, ${if (esPdf) "informe PDF" else "imagen médica"}"
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Archivo adjunto:",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = if (esPdf) "PDF disponible" else "Imagen disponible",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                        IconButton(
                                            onClick = {
                                                val ruta = if (esPdf) Rutas.VISOR_PDF else Rutas.VISOR_IMAGEN
                                                navController?.navigate(
                                                    "$ruta?archivoUri=${Uri.encode(uri)}&descripcion=${Uri.encode(descripcion)}"
                                                )
                                            },
                                            modifier = Modifier.semantics {
                                                contentDescription = if (esPdf) "Ver informe PDF" else "Ver imagen médica con zoom"
                                            }
                                        ) {
                                            Icon(
                                                imageVector = if (esPdf) Icons.Default.PictureAsPdf else Icons.Default.Image,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                                            )
                                        }
                                    }
                                }
                            } ?: InfoRowCeleste("Archivo adjunto", "Sin archivo")
                            InfoRowCeleste("Estado actual", e.estado)
                        }
                    }

                    // Informe estructurado polimórfico (POO)
                    if (informePolimorfico != null) {
                        OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "Informe Clínico (${informePolimorfico.tipo})",
                                    modifier = Modifier.semantics { heading() },
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = informePolimorfico.resumenAccesible(),
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.testTag("txt_resumen_informe")
                                )
                            }
                        }
                    }

                    // Observaciones médicas
                    OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "Observaciones Médicas",
                                modifier = Modifier.semantics { heading() },
                                style = MaterialTheme.typography.titleMedium
                            )

                            OutlinedTextField(
                                value = observaciones,
                                onValueChange = {
                                    observaciones = it
                                    if (mostrarError && it.trim().isNotBlank()) {
                                        mostrarError = false
                                    }
                                },
                                label = { Text("Escribe tus observaciones...") },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("input_observaciones_detalle")
                                    .semantics {
                                        if (mostrarError) error("Las observaciones no pueden estar vacías.")
                                    },
                                minLines = 3,
                                maxLines = 6,
                                singleLine = false,
                                isError = mostrarError
                            )

                            AnimatedVisibility(visible = mostrarError) {
                                Text(
                                    text = "Las observaciones no pueden estar vacías.",
                                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Assertive },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }

                    if (e.estado != "Autorizado") {
                        Button(
                            onClick = {
                                if (observaciones.trim().isEmpty()) {
                                    mostrarError = true
                                } else {
                                    runCatching {
                                        NotificationHelper(context).notificarCambioEstadoExamen(
                                            examenId = e.id,
                                            nuevoEstado = "Autorizado (${e.tipoExamen})",
                                            titulo = "Resultado disponible · ${e.pacienteNombre}"
                                        )
                                    }
                                    viewModel.autorizarExamen(e, observaciones, onExamenAutorizado)
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 50.dp)
                                .testTag("btn_autorizar_examen"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary
                            )
                        ) {
                            Text("Autorizar y Notificar Resultado", style = MaterialTheme.typography.titleMedium)
                        }
                    } else {
                        OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier
                                    .padding(16.dp)
                                    .fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Examen ya autorizado",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.tertiary
                                )
                                Text(
                                    text = "Observaciones registradas: ${e.observaciones}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                OutlinedButton(
                                    onClick = {
                                        runCatching {
                                            NotificationHelper(context).notificarCambioEstadoExamen(
                                                examenId = e.id,
                                                nuevoEstado = "Autorizado (${e.tipoExamen})",
                                                titulo = "Resultado disponible · ${e.pacienteNombre}"
                                            )
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Default.NotificationsActive, contentDescription = null)
                                    Text(" Reenviar alerta al paciente", modifier = Modifier.padding(start = 6.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InfoRowCeleste(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) { },
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "$label:",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.92f)
        )
        Text(
            text = value,
            modifier = Modifier.weight(1f),
            textAlign = TextAlign.End,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onPrimaryContainer
        )
    }
}
