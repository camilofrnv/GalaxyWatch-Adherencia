package cl.duoc.galaxywatchadherencia.alarm

import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import cl.duoc.galaxywatchadherencia.haptics.HapticVibrationManager
import cl.duoc.galaxywatchadherencia.presentation.MainActivity

/**
 * T18: Receiver disparado por AlarmManager.
 * - Emite vibración discreta (2 pulsos suaves).
 * - Publica notificación con privacidad neutra (sin nombre ni dosis del medicamento).
 * - Intenta abrir la pantalla de aviso en Wear OS.
 */
class AlarmReceiver : BroadcastReceiver() {

    @SuppressLint("MissingPermission", "POST_NOTIFICATIONS")
    override fun onReceive(context: Context, intent: Intent) {
        val timeLabel = intent.getStringExtra(MedicationAlarmScheduler.EXTRA_SCHEDULED_TIME) ?: "08:00"
        val registroId = intent.getLongExtra(MedicationAlarmScheduler.EXTRA_REGISTRO_ID, -1L)
        Log.d(TAG, "onReceive activado para horario=$timeLabel (id=$registroId)")

        HapticVibrationManager.triggerDiscreteVibration(context)
        createNotificationChannel(context)

        val activityIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_SHOW_AVISO, true)
            putExtra(MedicationAlarmScheduler.EXTRA_SCHEDULED_TIME, timeLabel)
            putExtra(MedicationAlarmScheduler.EXTRA_REGISTRO_ID, registroId)
        }

        val notificationId = if (registroId > 0) NOTIFICATION_ID_BASE + registroId.toInt() else NOTIFICATION_ID_BASE
        val pendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            activityIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("Aviso de Toma")
            .setContentText("Es hora de tu toma programada ($timeLabel)")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setContentIntent(pendingIntent)
            .setFullScreenIntent(pendingIntent, true)
            .setAutoCancel(true)
            .build()

        val notificationManager =
            context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        notificationManager?.notify(notificationId, notification)

        try {
            context.startActivity(activityIntent)
        } catch (e: Exception) {
            Log.e(TAG, "Error al abrir MainActivity desde AlarmReceiver: ${e.message}", e)
        }
    }

    private fun createNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Avisos de Toma",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Canal para notificaciones discretas de toma de medicamentos"
                enableVibration(true)
            }
            val notificationManager =
                context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            notificationManager?.createNotificationChannel(channel)
        }
    }

    companion object {
        private const val TAG = "AlarmReceiver"
        const val CHANNEL_ID = "medication_reminder_channel"
        const val NOTIFICATION_ID_BASE = 2000
        const val EXTRA_SHOW_AVISO = "extra_show_aviso"
    }
}
