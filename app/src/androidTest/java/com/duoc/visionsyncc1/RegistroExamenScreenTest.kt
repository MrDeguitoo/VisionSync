package com.duoc.visionsyncc1

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.duoc.visionsyncc1.ui.screens.RegistroExamenScreen
import com.duoc.visionsyncc1.ui.theme.VisionSyncTheme
import com.duoc.visionsyncc1.viewmodel.RegistroExamenViewModel
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Compose UI Test funcional para el formulario de Registro de Examen.
 * Valida mensajes de error accesibles, validación de RUT y etiquetas semánticas.
 */
@RunWith(AndroidJUnit4::class)
class RegistroExamenScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var viewModel: RegistroExamenViewModel

    @Before
    fun setUp() {
        val app = ApplicationProvider.getApplicationContext<VisionSyncApp>()
        viewModel = RegistroExamenViewModel(app.examenRepository)
    }

    @Test
    fun testFormularioConDatosInvalidos_MuestraErrores() {
        composeRule.setContent {
            VisionSyncTheme {
                RegistroExamenScreen(
                    onVolver = {},
                    onGuardadoExitoso = {},
                    viewModel = viewModel
                )
            }
        }

        composeRule.onNodeWithText("Registrar Examen").performClick()

        composeRule.onNodeWithText("El nombre es obligatorio").assertExists()
        composeRule.onNodeWithText("El RUT es obligatorio").assertExists()
        composeRule.onNodeWithText("Seleccione un tipo de examen").assertExists()
        composeRule.onNodeWithText("Seleccione un ojo").assertExists()
    }

    @Test
    fun testFormularioConRutInvalido_MuestraErrorRut() {
        composeRule.setContent {
            VisionSyncTheme {
                RegistroExamenScreen(
                    onVolver = {},
                    onGuardadoExitoso = {},
                    viewModel = viewModel
                )
            }
        }

        composeRule.onNodeWithText("Nombre Completo *").performClick()
        composeRule.onNode(hasText("Nombre Completo *")).performTextInput("Juan Pérez")

        composeRule.onNodeWithText("RUT del Paciente *").performClick()
        composeRule.onNode(hasText("RUT del Paciente *")).performTextInput("12345")

        composeRule.onNodeWithText("Registrar Examen").performClick()
        composeRule.onNodeWithText("RUT inválido").assertExists()
    }

    @Test
    fun testAccesibilidad_EtiquetasYBotonHabilitado() {
        composeRule.setContent {
            VisionSyncTheme {
                RegistroExamenScreen(
                    onVolver = {},
                    onGuardadoExitoso = {},
                    viewModel = viewModel
                )
            }
        }

        composeRule.onNodeWithText("Nombre Completo *").assertExists()
        composeRule.onNodeWithText("RUT del Paciente *").assertExists()
        composeRule.onNodeWithContentDescription("Volver").assertExists()
        composeRule.onNodeWithText("Registrar Examen").assertIsEnabled()
    }
}
