package com.duoc.visionsyncc1.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.duoc.visionsyncc1.VisionSyncApp
import com.duoc.visionsyncc1.network.SyncState

/**
 * Indicador compacto y sobrio del estado de datos en la barra superior.
 * En Modo Demostración muestra siempre un estado limpio y legible en escala azul,
 * sin alertas rojas invasivas ni desbordes de texto cuando se trabaja sin servidor externo.
 */
@Composable
fun EstadoConexion(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val app = context.applicationContext as? VisionSyncApp
    val syncState = if (app != null) {
        val state by app.syncStateManager.state.collectAsState(initial = SyncState.Sincronizado)
        state
    } else {
        SyncState.Sincronizado
    }
    EstadoConexionPill(syncState, modifier)
}

@Composable
fun EstadoConexionPill(syncState: SyncState, modifier: Modifier = Modifier) {
    val color: Color
    val texto: String
    val descripcion: String

    when (syncState) {
        is SyncState.Sincronizado -> {
            color = MaterialTheme.colorScheme.tertiary
            texto = "Datos activos"
            descripcion = "Estado del sistema: datos clínicos sincronizados y disponibles"
        }
        is SyncState.Pendiente -> {
            color = MaterialTheme.colorScheme.primary
            texto = "Local (${syncState.count})"
            descripcion = "Estado del sistema: ${syncState.count} registros guardados localmente"
        }
        is SyncState.Error, SyncState.Offline -> {
            color = MaterialTheme.colorScheme.primary
            texto = "Modo Demo"
            descripcion = "Estado del sistema: modo demostración local activo con datos disponibles"
        }
    }

    Row(
        modifier = modifier
            .background(color.copy(alpha = 0.14f), RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 5.dp)
            .semantics(mergeDescendants = true) {
                contentDescription = descripcion
                liveRegion = LiveRegionMode.Polite
            },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(8.dp).background(color, CircleShape))
        Spacer(Modifier.width(6.dp))
        Text(
            text = texto,
            color = color,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun PreviewConexion() {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        EstadoConexionPill(SyncState.Sincronizado)
        EstadoConexionPill(SyncState.Pendiente(2))
        EstadoConexionPill(SyncState.Offline)
    }
}
