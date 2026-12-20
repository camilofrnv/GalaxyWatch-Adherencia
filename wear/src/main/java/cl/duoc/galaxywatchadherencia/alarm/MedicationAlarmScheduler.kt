package cl.duoc.galaxywatchadherencia.alarm

import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import cl.duoc.galaxywatchadherencia.data.Estado
import cl.duoc.galaxywatchadherencia.data.RegistroToma
import java.util.Calendar

/**
 * T18: Programador de alarmas exactas para múltiples horarios de medicación en Wear OS.
 * Usa requestCode único por idRegistro para evitar que una alarma sobrescriba otra.
 */
object MedicationAlarmScheduler {

    private const val TAG = "MedicationAlarmScheduler"
    const val ACTION_TRIGGER_AVISO = "cl.duoc.galaxywatchadherencia.ACTION_TRIGGER_AVISO"
    const val EXTRA_SCHEDULED_TIME = "extra_scheduled_time"
    const val EXTRA_REGISTRO_ID = "extra_registro_id"
    const val TEST_ALARM_REQUEST_CODE = 9999

    @SuppressLint("ScheduleExactAlarm")
    fun scheduleExactAlarm(
        context: Context,
        requestCode: Int,
        triggerAtMillis: Long,
        timeLabel: String
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
            ?: run {
                Log.e(TAG, "AlarmManager no disponible.")
                return
            }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
            Log.w(TAG, "Permiso SCHEDULE_EXACT_ALARM no concedido; se intentará fallback inexacto.")
        }

        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = ACTION_TRIGGER_AVISO
            putExtra(EXTRA_SCHEDULED_TIME, timeLabel)
            putExtra(EXTRA_REGISTRO_ID, requestCode.toLong())
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        try {
            alarmManager.setExactAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pendingIntent
            )
            Log.d(TAG, "Alarma #$requestCode programada para $timeLabel (millis=$triggerAtMillis)")
        } catch (e: SecurityException) {
            Log.w(TAG, "SecurityException al programar alarma exacta #$requestCode; usando fallback.", e)
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pendingIntent
            )
        } catch (e: Exception) {
            Log.e(TAG, "Error al programar alarma #$requestCode: ${e.message}", e)
        }
    }

    /**
     * Programa alarmas para todas las tomas PENDIENTES del esquema.
     * Si la hora de hoy ya pasó, programa automáticamente para mañana.
     */
    fun scheduleSchemeAlarms(context: Context, tomas: List<RegistroToma>) {
        tomas.filter { it.estado == Estado.PENDIENTE }.forEach { toma ->
            val parts = toma.horaProgramada.split(":")
            val hour = parts.getOrNull(0)?.toIntOrNull() ?: return@forEach
            val minute = parts.getOrNull(1)?.toIntOrNull() ?: return@forEach

            val cal = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, hour)
                set(Calendar.MINUTE, minute)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
                if (timeInMillis <= System.currentTimeMillis()) {
                    add(Calendar.DAY_OF_YEAR, 1)
                }
            }
            scheduleExactAlarm(
                context = context,
                requestCode = toma.idRegistro.toInt(),
                triggerAtMillis = cal.timeInMillis,
                timeLabel = toma.horaProgramada
            )
        }
    }

    /**
     * Deseable #6 (Ficha): Reprograma un aviso real 15 minutos después al elegir "Ocupado / Olvido".
     */
    fun scheduleSnooze15Minutes(
        context: Context,
        idRegistro: Long,
        timeLabel: String
    ): Long {
        val triggerTime = System.currentTimeMillis() + 15L * 60L * 1000L
        scheduleExactAlarm(
            context = context,
            requestCode = idRegistro.toInt(),
            triggerAtMillis = triggerTime,
            timeLabel = "$timeLabel (+15 min)"
        )
        return triggerTime
    }

    /**
     * Botón de prueba rápida para demostración en vivo (5 segundos).
     */
    fun scheduleTestAlarmIn5Seconds(
        context: Context,
        timeLabel: String = "Demo"
    ): Long {
        val triggerTime = System.currentTimeMillis() + 5_000L
        scheduleExactAlarm(
            context = context,
            requestCode = TEST_ALARM_REQUEST_CODE,
            triggerAtMillis = triggerTime,
            timeLabel = timeLabel
        )
        return triggerTime
    }

    fun cancelAlarm(context: Context, requestCode: Int) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = ACTION_TRIGGER_AVISO
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent)
            Log.d(TAG, "Alarma #$requestCode cancelada.")
        }
    }
}
