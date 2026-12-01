package com.duoc.visionsyncc1.viewmodel

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.roundToInt

/**
 * ViewModel desacoplado para accesibilidad visual:
 * - Ajuste de tamaño de fuente dentro de la app (0.8x a 1.6x) multiplicado por la escala del sistema.
 * - Selector de modo Día / Noche de alto contraste en escala azul sobria.
 */
class AccesibilidadViewModel(
    escalaInicial: Float = ESCALA_POR_DEFECTO,
    modoOscuroInicial: Boolean? = null,
    private val onGuardarEscala: (Float) -> Unit = {},
    private val onGuardarModoOscuro: (Boolean?) -> Unit = {}
) : ViewModel() {

    companion object {
        const val ESCALA_MINIMA = 0.8f
        const val ESCALA_MAXIMA = 1.6f
        const val ESCALA_POR_DEFECTO = 1.0f
        const val PASO = 0.1f
    }

    private val _escalaFuente = MutableStateFlow(normalizar(escalaInicial))
    val escalaFuente: StateFlow<Float> = _escalaFuente.asStateFlow()

    private val _modoOscuro = MutableStateFlow(modoOscuroInicial)
    val modoOscuro: StateFlow<Boolean?> = _modoOscuro.asStateFlow()

    fun aumentarFuente() {
        actualizar(_escalaFuente.value + PASO)
    }

    fun disminuirFuente() {
        actualizar(_escalaFuente.value - PASO)
    }

    fun restablecerFuente() {
        actualizar(ESCALA_POR_DEFECTO)
    }

    fun fijarEscala(nuevaEscala: Float) {
        actualizar(nuevaEscala)
    }

    fun alternarModoOscuro(oscuroActualEfectivo: Boolean) {
        val nuevo = !oscuroActualEfectivo
        _modoOscuro.value = nuevo
        onGuardarModoOscuro(nuevo)
    }

    private fun actualizar(valor: Float) {
        val normalizado = normalizar(valor)
        _escalaFuente.value = normalizado
        onGuardarEscala(normalizado)
    }

    private fun normalizar(valor: Float): Float {
        val acotado = valor.coerceIn(ESCALA_MINIMA, ESCALA_MAXIMA)
        return (acotado * 10f).roundToInt() / 10f
    }
}
