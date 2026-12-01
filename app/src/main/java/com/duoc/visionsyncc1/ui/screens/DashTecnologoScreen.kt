package com.duoc.visionsyncc1.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.duoc.visionsyncc1.model.ExamenEntity
import com.duoc.visionsyncc1.ui.components.EstadoConexion
import com.duoc.visionsyncc1.viewmodel.AppViewModelProvider
import com.duoc.visionsyncc1.viewmodel.DashTecnologoViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashTecnologoScreen(
    onNuevoExamen: () -> Unit,
    onGestionarPacientes: () -> Unit,
    onCerrarSesion: () -> Unit,
    onVerFhir: () -> Unit = {},
    viewModel: DashTecnologoViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val listaExamenes by viewModel.examenesRecientes.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Panel del Tecnólogo", modifier = Modifier.semantics { heading() }) },
                actions = {
                    EstadoConexion()
                    TextButton(
                        onClick = onCerrarSesion,
                        modifier = Modifier.semantics { contentDescription = "Salir de la sesión" }
                    ) {
                        Text("Salir", color = MaterialTheme.colorScheme.error)
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .padding(20.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Bienvenido/a",
                        modifier = Modifier.semantics { heading() },
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Desde este panel puedes registrar nuevos exámenes oftalmológicos y asociar informes médicos con archivos adjuntos.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }

            Button(
                onClick = onNuevoExamen,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 54.dp)
                    .semantics { contentDescription = "Registrar nuevo examen" }
            ) {
                Text("+ Registrar Nuevo Examen", style = MaterialTheme.typography.titleMedium)
            }

            OutlinedButton(
                onClick = onGestionarPacientes,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 54.dp)
                    .semantics { contentDescription = "Gestionar pacientes" }
            ) {
                Text("Gestionar Pacientes", style = MaterialTheme.typography.titleMedium)
            }

            OutlinedButton(
                onClick = onVerFhir,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 54.dp)
                    .semantics { contentDescription = "Ver pacientes FHIR" }
            ) {
                Text("Ver Pacientes FHIR (API Externa)", style = MaterialTheme.typography.titleMedium)
            }

            OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Actividad reciente (${listaExamenes.size})",
                        modifier = Modifier.semantics { heading() },
                        style = MaterialTheme.typography.titleSmall
                    )
                    if (listaExamenes.isEmpty()) {
                        Text(
                            text = "Aún no se han registrado exámenes.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        listaExamenes.forEach { examen ->
                            ExamenItemCard(examen = examen)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ExamenItemCard(examen: ExamenEntity) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = examen.pacienteNombre,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "RUT: ${examen.pacienteRut} | Tipo: ${examen.tipoExamen}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "Fecha: ${examen.fecha} | Estado: ${examen.estado}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}
