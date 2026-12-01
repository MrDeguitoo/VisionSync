package com.duoc.visionsyncc1.network

import com.google.gson.annotations.SerializedName

// ==================== FHIR DTOs (separados de VisionSyncApi para evitar dependencia circular) ====================

data class FhirBundle(
    @SerializedName("entry") val entry: List<FhirEntry> = emptyList()
)

data class FhirEntry(
    @SerializedName("resource") val resource: FhirPatient
)

data class FhirPatient(
    @SerializedName("id") val id: String,
    @SerializedName("name") val name: List<FhirName> = emptyList(),
    @SerializedName("birthDate") val birthDate: String?
)

data class FhirName(
    @SerializedName("given") val given: List<String> = emptyList(),
    @SerializedName("family") val family: String?
)

// ==================== Mappers ====================

fun ExamenDto.toEntity(
    syncState: String = "SINCRONIZADO",
    remoteId: Long? = id,
    documentoLocalPath: String? = null,
    actualizadoEn: String = this.actualizadoEn
) = com.duoc.visionsyncc1.model.ExamenEntity(
    id = if (remoteId != null) remoteId.toInt() else 0,
    pacienteNombre = pacienteNombre,
    pacienteRut = pacienteRut,
    tipoExamen = tipoExamen,
    fecha = fecha,
    archivoUri = archivoUri,
    observaciones = observaciones,
    estado = estado,
    remoteId = remoteId,
    syncState = syncState,
    documentoLocalPath = documentoLocalPath,
    actualizadoEn = actualizadoEn,
    tipoInforme = tipoInforme ?: "",
    datosInforme = datosInforme ?: ""
)

fun com.duoc.visionsyncc1.model.ExamenEntity.toDto(): ExamenDto = ExamenDto(
    id = remoteId ?: id.toLong(),
    pacienteNombre = pacienteNombre,
    pacienteRut = pacienteRut,
    tipoExamen = tipoExamen,
    fecha = fecha,
    archivoUri = archivoUri,
    observaciones = observaciones,
    estado = estado,
    pacienteId = null,
    actualizadoEn = actualizadoEn,
    tipoInforme = tipoInforme,
    datosInforme = datosInforme
)