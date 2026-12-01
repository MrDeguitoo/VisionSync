package com.duoc.visionsyncc1.ui.components

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/**
 * Barra superior accesible para ajustar tamaño de fuente (A- / A+),
 * alternar entre modo Día y Noche de alto contraste, y abrir Mi Perfil.
 */
@Composable
fun BarraAccesibilidadFuente(
    escalaActual: Float,
    esModoOscuro: Boolean = false,
    onDisminuir: () -> Unit,
    onAumentar: () -> Unit,
    onRestablecer: () -> Unit,
    onAlternarTema: () -> Unit = {},
    mostrarMiPerfil: Boolean = false,
    onIrAMiPerfil: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val porcentaje = (escalaActual * 100).roundToInt()

    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        tonalElevation = 2.dp,
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .animateContentSize()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onDisminuir,
                    enabled = escalaActual > 0.8f,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier
                        .heightIn(min = 40.dp)
                        .testTag("btn_fuente_disminuir")
                        .semantics {
                            contentDescription = "Disminuir tamaño de fuente"
                        }
                ) {
                    Text("A−", maxLines = 1)
                }

                TextButton(
                    onClick = onRestablecer,
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                    modifier = Modifier
                        .heightIn(min = 40.dp)
                        .testTag("txt_escala_fuente")
                        .semantics {
                            contentDescription = "Tamaño de fuente actual $porcentaje por ciento. Toca para restablecer al cien por ciento"
                            liveRegion = LiveRegionMode.Polite
                        }
                ) {
                    Text("$porcentaje%", maxLines = 1)
                }

                OutlinedButton(
                    onClick = onAumentar,
                    enabled = escalaActual < 1.6f,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier
                        .heightIn(min = 40.dp)
                        .testTag("btn_fuente_aumentar")
                        .semantics {
                            contentDescription = "Aumentar tamaño de fuente"
                        }
                ) {
                    Text("A+", maxLines = 1)
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onAlternarTema,
                    modifier = Modifier
                        .testTag("btn_modo_tema")
                        .semantics {
                            contentDescription = if (esModoOscuro) {
                                "Cambiar a modo día"
                            } else {
                                "Cambiar a modo noche de alto contraste"
                            }
                        }
                ) {
                    Icon(
                        imageVector = if (esModoOscuro) Icons.Default.LightMode else Icons.Default.DarkMode,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }

                if (mostrarMiPerfil) {
                    TextButton(
                        onClick = onIrAMiPerfil,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier
                            .heightIn(min = 40.dp)
                            .testTag("btn_mi_perfil")
                            .semantics {
                                contentDescription = "Abrir mi perfil y configuración de cuenta"
                            }
                    ) {
                        Text("Perfil", maxLines = 1)
                    }
                }
            }
        }
    }
}
