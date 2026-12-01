package com.duoc.visionsyncc1.ui.screens

import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.duoc.visionsyncc1.model.Informe
import com.duoc.visionsyncc1.navigation.Rutas
import com.duoc.visionsyncc1.ui.components.EstadoConexion
import com.duoc.visionsyncc1.viewmodel.AppViewModelProvider
import com.duoc.visionsyncc1.viewmodel.ResumenExamenViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ResumenExamenScreen(
    examenId: Int,
    onVolver: () -> Unit,
    navController: NavController? = null,
    viewModel: ResumenExamenViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    LaunchedEffect(examenId) { viewModel.cargar(examenId) }

    val examen by viewModel.examen.collectAsState()
    val cargando by viewModel.cargando.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Resumen del examen", modifier = Modifier.semantics { heading() }) },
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
            when {
                cargando -> CircularProgressIndicator(
                    Modifier
                        .align(Alignment.Center)
                        .semantics { contentDescription = "Cargando examen" }
                )

                examen == null -> Text(
                    text = "Este examen no está disponible.",
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(24.dp)
                        .semantics { liveRegion = LiveRegionMode.Polite },
                    style = MaterialTheme.typography.bodyLarge
                )

                else -> {
                    val e = examen!!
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
                                    e.tipoExamen,
                                    modifier = Modifier.semantics { heading() },
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                HorizontalDivider(color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.3f))
                                Text("Paciente: ${e.pacienteNombre}", color = MaterialTheme.colorScheme.onPrimaryContainer)
                                Text("RUT: ${e.pacienteRut}", color = MaterialTheme.colorScheme.onPrimaryContainer)
                                Text("Fecha: ${e.fecha}", color = MaterialTheme.colorScheme.onPrimaryContainer)
                                Text("Estado: ${e.estado}", color = MaterialTheme.colorScheme.onPrimaryContainer)
                                e.archivoUri?.let { uri ->
                                    val esPdf = uri.lowercase().endsWith(".pdf")
                                    val descripcion = e.descripcionAccesible.ifBlank {
                                        "${e.tipoExamen}, ${if (esPdf) "informe PDF" else "imagen médica"}"
                                    }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Archivo adjunto:",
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
                            }
                        }

                        if (informePolimorfico != null) {
                            OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "Detalle del Informe (${informePolimorfico.tipo})",
                                        modifier = Modifier.semantics { heading() },
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = informePolimorfico.resumenAccesible(),
                                        style = MaterialTheme.typography.bodyMedium,
                                        modifier = Modifier.testTag("txt_resumen_paciente_informe")
                                    )
                                }
                            }
                        }

                        OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    "Observaciones del médico",
                                    modifier = Modifier.semantics { heading() },
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = e.observaciones.ifBlank { "Sin observaciones registradas." },
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
