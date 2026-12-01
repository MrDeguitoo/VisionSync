package com.duoc.visionsyncc1.model

import com.duoc.visionsyncc1.exception.AppException
import com.duoc.visionsyncc1.exception.aAppException
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException

class InformeExcepcionesTest {

    @Test
    fun `polimorfismo de Informe entrega resumen accesible y parsea cada subclase`() {
        val informes = listOf(
            Informe.parsear("Agudeza visual", """{"od":"20/20","oi":"20/30"}"""),
            Informe.parsear("Tonometría", """{"pioOd":14,"pioOi":16}"""),
            Informe.parsear("Campimetría", """{"md":-1.5,"psd":2.1}"""),
            Informe.parsear("Topografía corneal", """{"k1":43.2,"k2":44.5}"""),
            Informe.parsear("Retinografía", """{"descripcion":"Mácula conservada"}"""),
            Informe.parsear("Informe clínico general", """{"texto":"Control anual normal"}"""),
            Informe.parsear("Otro", "Observación libre")
        )

        assertEquals(7, informes.size)
        assertTrue(informes[0] is Informe.AgudezaVisual)
        assertTrue(informes[0].resumenAccesible().contains("ojo derecho 20/20"))
        assertTrue(informes[1].resumenAccesible().contains("14"))
        assertTrue(informes[2].resumenAccesible().contains("decibeles"))
        assertTrue(informes[3].resumenAccesible().contains("dioptrías"))
        assertTrue(informes[4].resumenAccesible().contains("Mácula conservada"))
        assertTrue(informes[5].resumenAccesible().contains("Control anual normal"))
        assertTrue(informes[6].resumenAccesible().contains("Observación libre"))
    }

    @Test
    fun `jerarquia AppException mapea IOException codigos HTTP y excepciones propias`() {
        val body = "err".toResponseBody("text/plain".toMediaType())

        assertTrue(IOException("red").aAppException() is AppException.SinConexion)
        assertTrue(HttpException(Response.error<Any>(401, body)).aAppException() is AppException.NoAutorizado)
        assertTrue(HttpException(Response.error<Any>(403, body)).aAppException() is AppException.SinPermiso)
        assertTrue(HttpException(Response.error<Any>(404, body)).aAppException() is AppException.NoEncontrado)
        assertTrue(HttpException(Response.error<Any>(500, body)).aAppException() is AppException.Servidor)
        assertTrue(IllegalStateException("fallo").aAppException() is AppException.Servidor)

        val valEx = AppException.Validacion("Campo inválido")
        assertEquals(valEx, valEx.aAppException())
    }
}
