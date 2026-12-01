package com.duoc.visionsyncc1.ui.theme

import androidx.compose.ui.graphics.Color

/*
 * Paleta clínica VisionSync en escala azul sobria (WCAG 2.2 AA/AAA).
 * - Modo Día: tonos azules clínicos sobrios, superficies limpias y tarjetas destacadas
 *   en celeste clínico (#0277BD) con texto blanco puro (#FFFFFF, contraste 4.8:1).
 * - Modo Noche: escala azul marino/pizarra profunda con alto contraste luminoso.
 */

// ---------- Modo Día (Escala Azul Sobria + Blanco sobre Celeste) ----------
val AzulPrimario = Color(0xFF0B4F8A)            // Azul clínico sobrio (8.4:1 con blanco)
val CelesteContenedor = Color(0xFF0277BD)       // Celeste clínico con texto blanco (4.8:1 WCAG AA)
val SobreCelesteBlanco = Color(0xFFFFFFFF)      // Blanco puro sobre fondo celeste
val AzulSecundario = Color(0xFF1E6091)          // Azul acero sobrio (6.7:1 con blanco)
val CelesteSuaveContenedor = Color(0xFFDDF0FC)  // Celeste hielo para chips/contenedores secundarios
val SobreCelesteSuave = Color(0xFF072B47)       // Azul profundo sobre celeste hielo (13.4:1)
val AzulTerciarioExito = Color(0xFF0A6C74)      // Azul petróleo clínico (5.9:1 con blanco)
val RojoError = Color(0xFFB3261E)               // Rojo clínico accesible (6.5:1 con blanco)

val FondoClaro = Color(0xFFF2F7FC)              // Blanco hielo azulado muy sutil
val SuperficieClara = Color(0xFFFFFFFF)         // Blanco puro
val SuperficieVarianteClara = Color(0xFFE3EFFA) // Escala azul tenue para barras y divisores
val TextoPrincipal = Color(0xFF0A2239)          // Azul marino casi negro (15.2:1)
val TextoSecundario = Color(0xFF334E68)         // Azul pizarra sobrio (8.3:1)
val BordeClaro = Color(0xFF5C7A99)              // Borde acero sobrio (>= 4.2:1)

// ---------- Modo Noche (Escala Azul Nocturna de Alto Contraste) ----------
val AzulPrimarioOscuro = Color(0xFF7CC4FA)      // Celeste luminoso sobre fondo oscuro (10.1:1)
val SobreAzulPrimarioOscuro = Color(0xFF04243D) // Azul marino profundo sobre botón primario (10.4:1)
val CelesteContenedorOscuro = Color(0xFF035388) // Celeste profundo sobrio con texto blanco (7.6:1)
val SobreCelesteOscuroBlanco = Color(0xFFFFFFFF)// Blanco puro de alto contraste
val AzulSecundarioOscuro = Color(0xFF98CEFF)    // Azul cielo claro (11.8:1)
val AzulSecundarioContOscuro = Color(0xFF163A5F)// Contenedor secundario azul pizarra
val SobreSecundarioContOscuro = Color(0xFFE6F2FF)
val AzulTerciarioOscuro = Color(0xFF66D9E8)     // Cian clínico luminoso
val RojoErrorOscuro = Color(0xFFFFB4AB)

val FondoOscuro = Color(0xFF08121E)             // Azul noche profundo
val SuperficieOscura = Color(0xFF0F1E2E)        // Azul pizarra oscuro
val SuperficieVarianteOscura = Color(0xFF1B324B)// Barra/contenedor azul nocturno diferenciado
val TextoPrincipalOscuro = Color(0xFFF0F6FC)    // Blanco hielo (17.4:1 sobre fondo oscuro)
val TextoSecundarioOscuro = Color(0xFFC2D6EA)   // Azul plata claro (11.6:1 sobre fondo oscuro)
val BordeOscuro = Color(0xFF6B8EAE)             // Borde azul acero visible en modo noche (4.9:1)
