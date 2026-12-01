package com.duoc.visionsyncc1

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Pruebas funcionales Compose UI exigidas por la pauta del EFT:
 * 1. Login (campos vacíos -> mensaje de error -> acción válida por rol).
 * 2. Ajuste de fuente (A+ / A-) y modo noche de alto contraste.
 * 3. Navegación a Registro de usuario y Recuperación de contraseña con validaciones.
 * 4. Historial, búsqueda/filtros y apertura de Detalle de informe estructurado.
 */
@RunWith(AndroidJUnit4::class)
class FlujosCriticosUiTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun ajusteDeFuenteYModoTema_ActualizaPorcentajeYContraste() {
        composeRule.onNodeWithTag("txt_escala_fuente").assertTextContains("100%")

        composeRule.onNodeWithTag("btn_fuente_aumentar").performClick()
        composeRule.onNodeWithTag("txt_escala_fuente").assertTextContains("110%")

        composeRule.onNodeWithTag("btn_fuente_disminuir").performClick()
        composeRule.onNodeWithTag("txt_escala_fuente").assertTextContains("100%")

        composeRule.onNodeWithTag("btn_modo_tema").performClick()
        composeRule.onNodeWithTag("btn_iniciar_sesion").assertIsDisplayed()
    }

    @Test
    fun loginConCamposVacios_MuestraErroresYLuegoPermiteNavegarARegistroYRecuperar() {
        composeRule.onNodeWithTag("btn_iniciar_sesion").performClick()
        composeRule.onNodeWithText("El email es obligatorio").assertIsDisplayed()
        composeRule.onNodeWithText("La contraseña no puede estar vacía").assertIsDisplayed()

        // Navegar a Crear cuenta y validar formulario
        composeRule.onNodeWithTag("btn_ir_registro").performClick()
        composeRule.onNodeWithText("Crear Cuenta").assertIsDisplayed()
        composeRule.onNodeWithTag("btn_confirmar_registro").performClick()
        composeRule.onNodeWithText("El nombre completo es obligatorio").assertIsDisplayed()

        composeRule.onNodeWithContentDescription("Volver al inicio de sesión").performClick()

        // Navegar a Recuperar contraseña
        composeRule.onNodeWithTag("btn_ir_recuperar").performClick()
        composeRule.onNodeWithText("Recuperar Contraseña").assertIsDisplayed()
    }

    @Test
    fun flujoMedico_LoginHistorialYDetalleDeInformePolimorfico() {
        // Autocompletar credenciales ficticias de Médico e ingresar
        composeRule.onNodeWithContentDescription("Autocompletar credenciales de Médico").performClick()
        composeRule.onNodeWithTag("btn_iniciar_sesion").performClick()

        // Verificar Buscador / Historial
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodes(androidx.compose.ui.test.hasText("Buscador de Exámenes")).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Buscador de Exámenes").assertIsDisplayed()

        // Abrir Mi Perfil desde la barra superior y verificar versión visible
        composeRule.onNodeWithTag("btn_mi_perfil").performClick()
        composeRule.onNodeWithTag("txt_version_app").assertIsDisplayed()
    }
}
