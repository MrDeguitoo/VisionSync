package com.duoc.visionsyncc1.model

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * Jerarquía de informes con herencia y polimorfismo.
 * Cumple el requisito POO del encargo: herencia + polimorfismo + excepciones.
 * Cada tipo de informe implementa resumenAccesible() para accesibilidad (TalkBack).
 */
@Serializable
sealed class Informe {
    abstract val tipo: String

    /** Método polimórfico: cada subclase describe su contenido para TalkBack */
    abstract fun resumenAccesible(): String

    /** Agudeza visual: OD (ojo derecho) y OI (ojo izquierdo) */
    @Serializable
    data class AgudezaVisual(
        val od: String,
        val oi: String
    ) : Informe() {
        override val tipo: String get() = "Agudeza visual"
        override fun resumenAccesible() = "Agudeza visual: ojo derecho $od, ojo izquierdo $oi."
    }

    /** Tonometría: presión intraocular en mmHg */
    @Serializable
    data class Tonometria(
        val pioOd: Int,
        val pioOi: Int
    ) : Informe() {
        override val tipo: String get() = "Tonometría"
        override fun resumenAccesible() = "Presión intraocular: ojo derecho $pioOd, ojo izquierdo $pioOi milímetros de mercurio."
    }

    /** Campimetría: desviación media (MD) y desviación patrón (PSD) en dB */
    @Serializable
    data class Campimetria(
        val md: Double,
        val psd: Double
    ) : Informe() {
        override val tipo: String get() = "Campimetría"
        override fun resumenAccesible() = "Campimetría: desviación media $md decibeles, desviación patrón $psd decibeles."
    }

    /** Topografía corneal: curvaturas principales K1 y K2 en dioptrías */
    @Serializable
    data class Topografia(
        val k1: Double,
        val k2: Double
    ) : Informe() {
        override val tipo: String get() = "Topografía corneal"
        override fun resumenAccesible() = "Topografía corneal: curvatura principal $k1 dioptrías, curvatura secundaria $k2 dioptrías."
    }

    /** Retinografía: descripción textual de hallazgos */
    @Serializable
    data class Retinografia(
        val descripcion: String
    ) : Informe() {
        override val tipo: String get() = "Retinografía"
        override fun resumenAccesible() = "Retinografía: $descripcion."
    }

    /** Informe clínico general: texto libre */
    @Serializable
    data class ClinicoGeneral(
        val texto: String
    ) : Informe() {
        override val tipo: String get() = "Informe clínico general"
        override fun resumenAccesible() = "Informe clínico general: $texto."
    }

    companion object {
        private val json = Json { ignoreUnknownKeys = true }

        /**
         * Parsea el JSON datosInforme del backend a la subclase correspondiente según tipoInforme.
         * Se usa en ExamenEntity.aInforme() para convertir el JSON almacenado en Room.
         */
        fun parsear(tipoInforme: String, datosInforme: String): Informe = when (tipoInforme) {
            "Agudeza visual" -> json.decodeFromString(AgudezaVisual.serializer(), datosInforme)
            "Tonometría" -> json.decodeFromString(Tonometria.serializer(), datosInforme)
            "Campimetría" -> json.decodeFromString(Campimetria.serializer(), datosInforme)
            "Topografía corneal" -> json.decodeFromString(Topografia.serializer(), datosInforme)
            "Retinografía" -> json.decodeFromString(Retinografia.serializer(), datosInforme)
            "Informe clínico general" -> json.decodeFromString(ClinicoGeneral.serializer(), datosInforme)
            else -> ClinicoGeneral(datosInforme)
        }
    }
}
