package com.duoc.visionsyncc1.util

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.duoc.visionsyncc1.MainActivity
import com.duoc.visionsyncc1.R
import com.duoc.visionsyncc1.navigation.Rutas

/**
 * Helper para notificaciones locales.
 * Canal: "sync_channel" - para sincronización y actualizaciones de exámenes.
 */
class NotificationHelper(private val context: Context) {

    companion object {
        const val CHANNEL_ID = "sync_channel"
        const val CHANNEL_NAME = "Sincronización VisionSync"
        const val CHANNEL_DESCRIPTION = "Notificaciones de sincronización y estado de exámenes"
    }

    /**
     * Crea el canal de notificaciones (llamar al inicio de la app, ej. en VisionSyncApp.onCreate)
     */
    fun crearCanal() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = CHANNEL_DESCRIPTION
                // Sin sonido/vibración por defecto para no molestar
                enableVibration(false)
                setSound(null, null)
            }

            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }

    /**
     * Notifica que hay exámenes pendientes de sincronizar
     */
    fun notificarPendientesSincronizacion(count: Int) {
        val intent = Intent(context, MainActivity::class.java).apply {
            action = Intent.ACTION_VIEW
            // Deep link al dashboard del tecnólogo para ver pendientes
            putExtra("nav_destination", Rutas.DASH_TECNOLOGO)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }

        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_sync)
            .setContentTitle("Sincronización pendiente")
            .setContentText("$count examen(es) esperando sincronización")
            .setStyle(NotificationCompat.BigTextStyle().bigText(
                "$count examen(es) están pendientes de sincronizar con el servidor. " +
                "Se sincronizarán automáticamente al recuperar conexión."
            ))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        NotificationManagerCompat.from(context).notify(1001, notification)
    }

    /**
     * Notifica que la sincronización falló con errores
     */
    fun notificarErrorSincronizacion(count: Int, mensaje: String) {
        val intent = Intent(context, MainActivity::class.java).apply {
            action = Intent.ACTION_VIEW
            putExtra("nav_destination", Rutas.DASH_TECNOLOGO)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }

        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_error)
            .setContentTitle("Error de sincronización")
            .setContentText("$count examen(es) con error: $mensaje")
            .setStyle(NotificationCompat.BigTextStyle().bigText(
                "No se pudieron sincronizar $count examen(es).\nError: $mensaje\n\n" +
                "Revisa la conexión e intenta de nuevo desde la app."
            ))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        NotificationManagerCompat.from(context).notify(1002, notification)
    }

    /**
     * Notifica que un examen cambió de estado (ej. autorizado, observado)
     * Deep link directo al detalle del examen
     */
    fun notificarCambioEstadoExamen(examenId: Int, nuevoEstado: String, titulo: String = "Actualización de examen") {
        val intent = Intent(context, MainActivity::class.java).apply {
            action = Intent.ACTION_VIEW
            // Deep link al detalle del examen
            putExtra("nav_destination", "${Rutas.DETALLE.replace("{id}", examenId.toString())}")
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }

        val pendingIntent = PendingIntent.getActivity(
            context,
            examenId,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_examen)
            .setContentTitle(titulo)
            .setContentText("El examen #$examenId cambió a: $nuevoEstado")
            .setStyle(NotificationCompat.BigTextStyle().bigText(
                "Tu examen #$examenId ha sido actualizado.\nNuevo estado: $nuevoEstado\n\n" +
                "Toca para ver el detalle."
            ))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        NotificationManagerCompat.from(context).notify(2000 + examenId, notification)
    }

    /**
     * Notifica sincronización completada exitosamente
     */
    fun notificarSincronizacionCompleta(count: Int) {
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_sync_done)
            .setContentTitle("Sincronización completada")
            .setContentText("$count examen(es) sincronizado(s) correctamente")
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setAutoCancel(true)
            .build()

        NotificationManagerCompat.from(context).notify(1003, notification)
    }
}

/**
 * Extensión para acceso fácil desde Application/Context
 */
fun Context.notificationHelper(): NotificationHelper = NotificationHelper(this)