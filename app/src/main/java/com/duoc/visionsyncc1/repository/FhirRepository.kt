package com.duoc.visionsyncc1.repository

import com.duoc.visionsyncc1.network.FhirApi
import kotlin.runCatching

/**
 * Repositorio para API externa HAPI FHIR.
 * Si el servidor público externo demora o no hay red en modo demostración,
 * provee pacientes sintéticos FHIR R4 de respaldo para garantizar continuidad en la interfaz.
 */
class FhirRepository(
    private val api: FhirApi,
    private val usarRespaldoDemo: Boolean = false
) {

    suspend fun obtenerPacientes(cantidad: Int = 10): Result<List<FhirPacienteUi>> {
        val remoto = runCatching {
            val bundle = api.pacientes(cantidad)
            bundle.entry.map { entry ->
                val patient = entry.resource
                val name = patient.name.firstOrNull()
                FhirPacienteUi(
                    id = patient.id,
                    nombre = name?.given?.firstOrNull() ?: "Paciente",
                    apellido = name?.family ?: "FHIR",
                    fechaNacimiento = patient.birthDate ?: "1985-06-15"
                )
            }
        }

        val listaRemota = remoto.getOrNull()
        if (!listaRemota.isNullOrEmpty()) {
            return Result.success(listaRemota)
        }

        if (usarRespaldoDemo) {
            return Result.success(pacientesFhirSinteticos().take(cantidad))
        }

        return remoto
    }

    private fun pacientesFhirSinteticos(): List<FhirPacienteUi> = listOf(
        FhirPacienteUi("fhir-r4-1001", "Camila", "Valdés Rojas", "1988-03-14"),
        FhirPacienteUi("fhir-r4-1002", "Roberto", "Mendoza Silva", "1974-11-02"),
        FhirPacienteUi("fhir-r4-1003", "Elena", "Fuentes Castro", "1992-07-21"),
        FhirPacienteUi("fhir-r4-1004", "Mateo", "Contreras Díaz", "1969-01-30"),
        FhirPacienteUi("fhir-r4-1005", "Valentina", "Herrera Muñoz", "1996-09-18"),
        FhirPacienteUi("fhir-r4-1006", "Andrés", "Paredes Soto", "1981-05-09")
    )
}

data class FhirPacienteUi(
    val id: String,
    val nombre: String,
    val apellido: String,
    val fechaNacimiento: String
) {
    val nombreCompleto: String
        get() = "$nombre $apellido".trim()
}
