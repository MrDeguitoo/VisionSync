package com.duoc.visionsyncc1.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import java.io.File
import java.io.FileOutputStream

/**
 * Generador local de documentos e imágenes clínicas sintéticas para Modo Demostración.
 * Garantiza que los visores de PDF e Imagen siempre tengan archivos válidos y nítidos en el dispositivo.
 */
object DemoMediaGenerator {

    fun asegurarArchivosDemo(context: Context): Pair<File, File> {
        val dir = File(context.filesDir, "demo_docs")
        if (!dir.exists()) dir.mkdirs()
        val pdf = generarPdfDemo(context, File(dir, "informe_oftalmologico_demo.pdf"))
        val img = generarImagenDemo(File(dir, "retinografia_fondo_ojo_demo.png"))
        return pdf to img
    }

    fun generarPdfDemo(
        context: Context,
        destino: File = File(File(context.filesDir, "demo_docs").apply { mkdirs() }, "informe_oftalmologico_demo.pdf")
    ): File {
        if (destino.exists() && destino.length() > 100) return destino

        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = doc.startPage(pageInfo)
        val canvas = page.canvas

        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(2, 119, 189)
        }
        canvas.drawRect(0f, 0f, 595f, 110f, headerPaint)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 24f
            isFakeBoldText = true
        }
        canvas.drawText("VisionSync · Informe Clínico Demostrativo", 40f, 55f, titlePaint)

        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 14f
        }
        canvas.drawText("Documento sintético de evaluación oftalmológica (Datos ficticios)", 40f, 82f, subPaint)

        val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(11, 79, 138)
            textSize = 16f
            isFakeBoldText = true
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(15, 35, 55)
            textSize = 14f
        }

        var y = 160f
        canvas.drawText("1. Identificación del Paciente Ficticio", 40f, y, sectionPaint)
        y += 28f
        canvas.drawText("• Paciente: Paciente Ficticio Uno   |   RUT: 11.111.111-1", 50f, y, bodyPaint)
        y += 24f
        canvas.drawText("• Sucursal: Sede Central VisionSync   |   Estado: Autorizado", 50f, y, bodyPaint)

        y += 45f
        canvas.drawText("2. Parámetros Evaluados", 40f, y, sectionPaint)
        y += 28f
        canvas.drawText("• Agudeza Visual con corrección: OD 20/20  |  OI 20/25", 50f, y, bodyPaint)
        y += 24f
        canvas.drawText("• Tonometría aplanática (PIO): OD 14 mmHg  |  OI 15 mmHg (Normal)", 50f, y, bodyPaint)
        y += 24f
        canvas.drawText("• Biomicroscopía: Córnea transparente, cámara anterior formada.", 50f, y, bodyPaint)

        y += 45f
        canvas.drawText("3. Conclusión y Observaciones Médicas", 40f, y, sectionPaint)
        y += 28f
        canvas.drawText("Examen dentro de límites fisiológicos normales. Control anual preventivo.", 50f, y, bodyPaint)

        y += 80f
        canvas.drawText("Validado digitalmente por: Dr. Médico Oftalmólogo Demo", 40f, y, sectionPaint)

        doc.finishPage(page)
        FileOutputStream(destino).use { out -> doc.writeTo(out) }
        doc.close()
        return destino
    }

    fun generarImagenDemo(destino: File): File {
        if (destino.exists() && destino.length() > 100) return destino

        val bmp = Bitmap.createBitmap(900, 900, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(Color.rgb(10, 24, 40))

        // Fondo de ojo sintético ilustrativo en escala clínica
        val retinaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(185, 72, 45) }
        canvas.drawCircle(450f, 450f, 360f, retinaPaint)

        val maculaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(145, 45, 30) }
        canvas.drawCircle(470f, 460f, 75f, maculaPaint)

        val papilaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(250, 215, 140) }
        canvas.drawCircle(310f, 430f, 58f, papilaPaint)

        val vesselPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(115, 20, 20)
            strokeWidth = 7f
            style = Paint.Style.STROKE
        }
        canvas.drawLine(310f, 430f, 560f, 270f, vesselPaint)
        canvas.drawLine(310f, 430f, 610f, 620f, vesselPaint)
        canvas.drawLine(310f, 430f, 200f, 280f, vesselPaint)
        canvas.drawLine(310f, 430f, 210f, 600f, vesselPaint)

        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 28f
            isFakeBoldText = true
        }
        canvas.drawText("Retinografía Sintética · VisionSync Demo (Use pellizco para zoom)", 45f, 860f, labelPaint)

        FileOutputStream(destino).use { out ->
            bmp.compress(Bitmap.CompressFormat.PNG, 95, out)
        }
        return destino
    }
}
