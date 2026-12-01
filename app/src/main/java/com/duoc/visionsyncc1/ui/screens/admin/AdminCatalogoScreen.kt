package com.duoc.visionsyncc1.ui.screens.admin

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.duoc.visionsyncc1.viewmodel.AdminViewModel
import com.duoc.visionsyncc1.viewmodel.AppViewModelProvider

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminCatalogoScreen(
    onVolver: () -> Unit,
    viewModel: AdminViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val sucursales by viewModel.sucursales.collectAsState(initial = emptyList())
    val profesionales by viewModel.profesionales.collectAsState(initial = emptyList())

    var showSucursalDialog by remember { mutableStateOf(false) }
    var editingSucursal by remember { mutableStateOf<String?>(null) }
    var sucursalInput by remember { mutableStateOf("") }

    var showProfesionalDialog by remember { mutableStateOf(false) }
    var editingProfesional by remember { mutableStateOf<String?>(null) }
    var profesionalInput by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Catálogo") },
                navigationIcon = {
                    IconButton(onClick = onVolver) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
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
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            CatalogSection(
                title = "Sucursales",
                icon = Icons.Default.Business,
                items = sucursales,
                emptyMessage = "No hay sucursales registradas",
                onAdd = {
                    editingSucursal = null
                    sucursalInput = ""
                    showSucursalDialog = true
                },
                onEdit = { item ->
                    editingSucursal = item
                    sucursalInput = item
                    showSucursalDialog = true
                },
                onDelete = { item -> viewModel.eliminarSucursal(item) }
            )

            CatalogSection(
                title = "Profesionales",
                icon = Icons.Default.MedicalServices,
                items = profesionales,
                emptyMessage = "No hay profesionales registrados",
                onAdd = {
                    editingProfesional = null
                    profesionalInput = ""
                    showProfesionalDialog = true
                },
                onEdit = { item ->
                    editingProfesional = item
                    profesionalInput = item
                    showProfesionalDialog = true
                },
                onDelete = { item -> viewModel.eliminarProfesional(item) }
            )
        }
    }

    if (showSucursalDialog) {
        CatalogDialog(
            title = if (editingSucursal != null) "Editar Sucursal" else "Nueva Sucursal",
            input = sucursalInput,
            onInputChange = { sucursalInput = it },
            onConfirm = {
                viewModel.guardarSucursal(editingSucursal, sucursalInput)
                showSucursalDialog = false
            },
            onDismiss = { showSucursalDialog = false }
        )
    }

    if (showProfesionalDialog) {
        CatalogDialog(
            title = if (editingProfesional != null) "Editar Profesional" else "Nuevo Profesional",
            input = profesionalInput,
            onInputChange = { profesionalInput = it },
            onConfirm = {
                viewModel.guardarProfesional(editingProfesional, profesionalInput)
                showProfesionalDialog = false
            },
            onDismiss = { showProfesionalDialog = false }
        )
    }
}

@Composable
private fun CatalogSection(
    title: String,
    icon: ImageVector,
    items: List<String>,
    emptyMessage: String,
    onAdd: () -> Unit,
    onEdit: (String) -> Unit,
    onDelete: (String) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                OutlinedButton(onClick = onAdd) {
                    Text("Agregar")
                }
            }
            if (items.isEmpty()) {
                Text(
                    text = emptyMessage,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items.forEach { item ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = item,
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 8.dp),
                                style = MaterialTheme.typography.bodyLarge
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedButton(onClick = { onEdit(item) }) {
                                    Text("Editar")
                                }
                                OutlinedButton(
                                    onClick = { onDelete(item) },
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        contentColor = MaterialTheme.colorScheme.error
                                    )
                                ) {
                                    Text("Eliminar")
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
private fun CatalogDialog(
    title: String,
    input: String,
    onInputChange: (String) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = input,
                onValueChange = onInputChange,
                label = { Text("Nombre") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text("Guardar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}
