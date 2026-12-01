package com.duoc.visionsyncc1.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
    primary = AzulPrimarioOscuro,
    onPrimary = SobreAzulPrimarioOscuro,
    primaryContainer = CelesteContenedorOscuro,
    onPrimaryContainer = SobreCelesteOscuroBlanco,
    secondary = AzulSecundarioOscuro,
    onSecondary = Color(0xFF05294A),
    secondaryContainer = AzulSecundarioContOscuro,
    onSecondaryContainer = SobreSecundarioContOscuro,
    tertiary = AzulTerciarioOscuro,
    onTertiary = Color(0xFF002A30),
    background = FondoOscuro,
    onBackground = TextoPrincipalOscuro,
    surface = SuperficieOscura,
    onSurface = TextoPrincipalOscuro,
    surfaceVariant = SuperficieVarianteOscura,
    onSurfaceVariant = TextoSecundarioOscuro,
    surfaceContainerLowest = Color(0xFF050C15),
    surfaceContainerLow = SuperficieOscura,
    surfaceContainer = Color(0xFF13263A),
    surfaceContainerHigh = Color(0xFF182F47),
    surfaceContainerHighest = SuperficieVarianteOscura,
    outline = BordeOscuro,
    outlineVariant = Color(0xFF2D4B6B),
    error = RojoErrorOscuro,
    onError = Color(0xFF690005)
)

private val LightColorScheme = lightColorScheme(
    primary = AzulPrimario,
    onPrimary = Color.White,
    primaryContainer = CelesteContenedor,
    onPrimaryContainer = SobreCelesteBlanco,
    secondary = AzulSecundario,
    onSecondary = Color.White,
    secondaryContainer = CelesteSuaveContenedor,
    onSecondaryContainer = SobreCelesteSuave,
    tertiary = AzulTerciarioExito,
    onTertiary = Color.White,
    background = FondoClaro,
    onBackground = TextoPrincipal,
    surface = SuperficieClara,
    onSurface = TextoPrincipal,
    surfaceVariant = SuperficieVarianteClara,
    onSurfaceVariant = TextoSecundario,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = FondoClaro,
    surfaceContainer = Color(0xFFEAF3FB),
    surfaceContainerHigh = SuperficieVarianteClara,
    surfaceContainerHighest = Color(0xFFD6E8F7),
    outline = BordeClaro,
    outlineVariant = Color(0xFFBBD3EA),
    error = RojoError,
    onError = Color.White
)

@Composable
fun VisionSyncTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
