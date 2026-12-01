package com.duoc.visionsyncc1.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.duoc.visionsyncc1.viewmodel.AppViewModelProvider
import com.duoc.visionsyncc1.viewmodel.GuardadoState
import com.duoc.visionsyncc1.viewmodel.RegistroExamenViewModel
import androidx.compose.material3.ExposedDropdownMenuAnchorType

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RegistroExamenScreen(
    onVolver: () -> Unit,
    onGuardadoExitoso: () -> Unit,
    viewModel: RegistroExamenViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val context = LocalContext.current
    val formState by viewModel.form.collectAsState()
    val guardadoState by viewModel.guardado.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    // Estado local para recordar el nombre amigable del archivo seleccionado
    var nombreArchivoSeleccionado by remember { mutableStateOf<String?>(null) }

    // Recurso Nativo 1: Storage Access Framework (SAF) mediante OpenDocument
    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let {
            try {
                context.contentResolver.takePersistableUriPermission(
                    it,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (e: SecurityException) {
                // Previene caídas si el proveedor del archivo no soporta permisos persistentes
            }

            // Extraer nombre legible desde el ContentResolver
            val nombreExtraido = obtenerNombreArchivo(context, it)
            nombreArchivoSeleccionado = nombreExtraido
            viewModel.onArchivoSeleccionado(it.toString())
        }
    }

    LaunchedEffect(guardadoState) {
        when (guardadoState) {
            is GuardadoState.Exito -> {
                snackbarHostState.showSnackbar("Examen registrado exitosamente")
                viewModel.limpiarFormulario()
                nombreArchivoSeleccionado = null
                onGuardadoExitoso()
            }
            is GuardadoState.Error -> {
                snackbarHostState.showSnackbar((guardadoState as GuardadoState.Error).mensaje)
                viewModel.reiniciarEstadoGuardado()
            }
            else -> {}
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Registrar Examen Oftalmológico", modifier = Modifier.semantics { heading() }) },
                navigationIcon = {
                    IconButton(onClick = onVolver) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Volver"
                        )
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Datos del Paciente y Estudio",
                modifier = Modifier.semantics { heading() },
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )

            // Campo Nombre
            OutlinedTextField(
                value = formState.nombre,
                onValueChange = { viewModel.onNombreChange(it) },
                label = { Text("Nombre Completo *") },
                placeholder = { Text("Ej. Juan Pérez González") },
                isError = formState.nombreError != null,
                supportingText = { formState.nombreError?.let { Text(it) } },
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics { formState.nombreError?.let { error(it) } }
            )

            // Campo RUT
            OutlinedTextField(
                value = formState.rut,
                onValueChange = { viewModel.onRutChange(it) },
                label = { Text("RUT del Paciente *") },
                placeholder = { Text("12.345.678-9") },
                isError = formState.rutError != null,
                supportingText = { formState.rutError?.let { Text(it) } },
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics { formState.rutError?.let { error(it) } }
            )

            // Selector Tipo de Examen (Material 3 Exposed Dropdown)
            var expanded by remember { mutableStateOf(false) }
            val tiposExamen = listOf(
                "Campimetría Computarizada",
                "Topografía Corneal",
                "Agudeza Visual y Refracción",
                "Tomografía de Coherencia Óptica (OCT)",
                "Tonometría y Curva de Tensión"
            )

            ExposedDropdownMenuBox(
                expanded = expanded,
                onExpandedChange = { expanded = it }
            ) {
                OutlinedTextField(
                    value = formState.tipoExamen,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Tipo de Examen *") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                    isError = formState.tipoError != null,
                    supportingText = { formState.tipoError?.let { Text(it) } },
                    modifier = Modifier
                        .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                        .fillMaxWidth()
                        .semantics { formState.tipoError?.let { error(it) } }
                )
                ExposedDropdownMenu(
                    expanded = expanded,
                    onDismissRequest = { expanded = false }
                ) {
                    tiposExamen.forEach { tipo ->
                        DropdownMenuItem(
                            text = { Text(tipo) },
                            onClick = {
                                viewModel.onTipoChange(tipo)
                                expanded = false
                            }
                        )
                    }
                }
            }

            // Selector Ojo (Material 3 Exposed Dropdown)
            var expandedOjo by remember { mutableStateOf(false) }
            val opcionesOjo = listOf("Derecho", "Izquierdo", "Ambos")

            ExposedDropdownMenuBox(
                expanded = expandedOjo,
                onExpandedChange = { expandedOjo = it }
            ) {
                OutlinedTextField(
                    value = formState.ojo,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Ojo *") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedOjo) },
                    isError = formState.ojoError != null,
                    supportingText = { formState.ojoError?.let { Text(it) } },
                    modifier = Modifier
                        .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                        .fillMaxWidth()
                        .semantics { formState.ojoError?.let { error(it) } }
                )
                ExposedDropdownMenu(
                    expanded = expandedOjo,
                    onDismissRequest = { expandedOjo = false }
                ) {
                    opcionesOjo.forEach { ojo ->
                        DropdownMenuItem(
                            text = { Text(ojo) },
                            onClick = {
                                viewModel.onOjoChange(ojo)
                                expandedOjo = false
                            }
                        )
                    }
                }
            }

            // Campo Profesional
            OutlinedTextField(
                value = formState.profesional,
                onValueChange = { viewModel.onProfesionalChange(it) },
                label = { Text("Profesional Responsable *") },
                placeholder = { Text("Ej. Dr. María González") },
                isError = formState.profesionalError != null,
                supportingText = { formState.profesionalError?.let { Text(it) } },
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics { formState.profesionalError?.let { error(it) } }
            )

            // Campo Sucursal
            OutlinedTextField(
                value = formState.sucursal,
                onValueChange = { viewModel.onSucursalChange(it) },
                label = { Text("Sucursal *") },
                placeholder = { Text("Ej. Clínica Central") },
                isError = formState.sucursalError != null,
                supportingText = { formState.sucursalError?.let { Text(it) } },
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics { formState.sucursalError?.let { error(it) } }
            )

            // Campo Fecha y Hora
            OutlinedTextField(
                value = formState.fecha,
                onValueChange = { viewModel.onFechaChange(it) },
                label = { Text("Fecha y Hora *") },
                placeholder = { Text("YYYY-MM-DD HH:MM") },
                isError = formState.fechaError != null,
                supportingText = { formState.fechaError?.let { Text(it) } },
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Text),
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics { formState.fechaError?.let { error(it) } }
            )

            // Tarjeta de Selector de Archivo Nativo (SAF)
            OutlinedCard(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.outlinedCardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Informe o Archivo Clínico *",
                        modifier = Modifier.semantics { heading() },
                        style = MaterialTheme.typography.titleSmall
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    Button(
                        onClick = { launcher.launch(arrayOf("application/pdf", "image/*")) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Adjuntar Informe (PDF o Imagen)")
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    OutlinedButton(
                        onClick = {
                            val pdfDemo = com.duoc.visionsyncc1.util.DemoMediaGenerator.generarPdfDemo(context)
                            viewModel.onArchivoSeleccionado(pdfDemo.absolutePath)
                            nombreArchivoSeleccionado = pdfDemo.name
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Usar informe PDF demostrativo")
                    }

                    // Despliegue del nombre legible
                    if (formState.archivoUri != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Archivo seleccionado: ${nombreArchivoSeleccionado ?: "Archivo cargado"}",
                            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    if (formState.archivoError != null) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = formState.archivoError!!,
                            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Botón de Envío / Guardado
            Button(
                onClick = { viewModel.guardar() },
                enabled = guardadoState !is GuardadoState.Guardando,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
            ) {
                if (guardadoState is GuardadoState.Guardando) {
                    CircularProgressIndicator(
                        modifier = Modifier
                            .size(24.dp)
                            .semantics { contentDescription = "Guardando examen" },
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                } else {
                    Text("Registrar Examen")
                }
            }
        }
    }
}

/**
 * Consulta el ContentResolver del sistema para obtener el nombre real y legible
 * del archivo seleccionado mediante Storage Access Framework (SAF).
 */
private fun obtenerNombreArchivo(context: Context, uri: Uri): String {
    var resultado = "documento_adjunto"
    context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
        val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
        if (cursor.moveToFirst() && nameIndex != -1) {
            resultado = cursor.getString(nameIndex)
        }
    }
    return resultado
}