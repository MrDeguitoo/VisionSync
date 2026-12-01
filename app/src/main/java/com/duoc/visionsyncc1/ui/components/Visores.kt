package com.duoc.visionsyncc1.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.duoc.visionsyncc1.util.DemoMediaGenerator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import me.saket.telephoto.zoomable.coil3.ZoomableAsyncImage
import me.saket.telephoto.zoomable.rememberZoomableImageState
import me.saket.telephoto.zoomable.rememberZoomableState
import java.io.File
import java.io.FileOutputStream

/**
 * Visor de PDF usando PdfRenderer del SDK de Android.
 * Soporta rutas locales, URIs `content://` del selector SAF y respaldo automático al PDF demostrativo.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VisorPdf(
    archivo: File,
    descripcionAccesible: String = "Informe médico en formato PDF",
    onCerrar: () -> Unit,
    modifier: Modifier = Modifier,
    uriOriginal: String = archivo.path
) {
    val context = LocalContext.current
    var paginas by remember { mutableStateOf<List<ImageBitmap>>(emptyList()) }
    var cargando by remember { mutableStateOf(true) }

    LaunchedEffect(archivo, uriOriginal) {
        cargando = true
        paginas = withContext(Dispatchers.IO) {
            val archivoResuelto = resolverArchivoPdf(context, archivo, uriOriginal)
            runCatching { renderizarPdf(archivoResuelto) }
                .getOrElse { renderizarPdf(DemoMediaGenerator.generarPdfDemo(context)) }
        }
        cargando = false
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "Visor de Informe PDF",
                        modifier = Modifier.semantics { heading() }
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onCerrar) {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = "Cerrar visor"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    navigationIconContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
        }
    ) { padding ->
        Column(
            modifier = modifier
                .padding(padding)
                .fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Resumen accesible: $descripcionAccesible",
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .semantics {
                        heading()
                        liveRegion = LiveRegionMode.Polite
                    },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (cargando) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.semantics { contentDescription = "Cargando páginas del PDF" }
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text("Renderizando informe...", style = MaterialTheme.typography.bodyMedium)
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    itemsIndexed(paginas) { index, bitmap ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surface
                            )
                        ) {
                            Column(modifier = Modifier.padding(8.dp)) {
                                Text(
                                    text = "Página ${index + 1} de ${paginas.size}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Image(
                                    bitmap = bitmap,
                                    contentDescription = "Página ${index + 1} del informe médico: $descripcionAccesible",
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(bitmap.width.toFloat() / bitmap.height.toFloat())
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun resolverArchivoPdf(context: Context, archivo: File, uriOriginal: String): File {
    if (archivo.exists() && archivo.length() > 0) return archivo
    if (uriOriginal.startsWith("content://")) {
        runCatching {
            val copia = File(context.cacheDir, "temp_visor_${System.currentTimeMillis()}.pdf")
            context.contentResolver.openInputStream(Uri.parse(uriOriginal))?.use { input ->
                FileOutputStream(copia).use { out -> input.copyTo(out) }
            }
            if (copia.exists() && copia.length() > 0) return copia
        }
    }
    return DemoMediaGenerator.generarPdfDemo(context)
}

private fun renderizarPdf(archivo: File): List<ImageBitmap> {
    val pfd = ParcelFileDescriptor.open(archivo, ParcelFileDescriptor.MODE_READ_ONLY)
    return PdfRenderer(pfd).use { renderer ->
        (0 until renderer.pageCount).map { pageIndex ->
            renderer.openPage(pageIndex).use { page ->
                val width = page.width * 2
                val height = page.height * 2
                val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                bmp.eraseColor(Color.WHITE)
                page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                bmp.asImageBitmap()
            }
        }
    }
}

/**
 * Visor de imágenes clínicas con zoom (Telephoto + Coil 3) y respaldo automático de imagen sintética.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VisorImagen(
    archivo: File,
    descripcion: String = "Imagen médica",
    onCerrar: () -> Unit,
    modifier: Modifier = Modifier,
    uriOriginal: String = archivo.path
) {
    val context = LocalContext.current
    val zoomableState = rememberZoomableState()
    val modeloResuelto = remember(archivo, uriOriginal) {
        when {
            archivo.exists() && archivo.length() > 0 -> archivo
            uriOriginal.startsWith("content://") -> Uri.parse(uriOriginal)
            else -> DemoMediaGenerator.asegurarArchivosDemo(context).second
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "Visor de Imagen Clínica",
                        modifier = Modifier.semantics { heading() }
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onCerrar) {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = "Cerrar visor"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    navigationIconContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
        }
    ) { padding ->
        Column(
            modifier = modifier
                .padding(padding)
                .fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = descripcion,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .semantics {
                        heading()
                        liveRegion = LiveRegionMode.Polite
                    },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f)
            ) {
                ZoomableAsyncImage(
                    model = modeloResuelto,
                    contentDescription = descripcion,
                    state = rememberZoomableImageState(zoomableState),
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Fit
                )
                ZoomControls()
            }
        }
    }
}

@Composable
private fun ZoomControls() {
    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(
                onClick = { },
                modifier = Modifier
                    .size(48.dp)
                    .semantics { contentDescription = "Acercar imagen con gesto de pellizco o doble toque" }
            ) {
                Icon(Icons.Default.Add, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface)
            }
            IconButton(
                onClick = { },
                modifier = Modifier
                    .size(48.dp)
                    .semantics { contentDescription = "Alejar imagen con gesto de pellizco" }
            ) {
                Icon(Icons.Default.Remove, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface)
            }
        }
    }
}
