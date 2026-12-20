package cl.duoc.galaxywatchadherencia.haptics

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log

/**
 * T18: Gestor de vibración háptica discreta para Wear OS.
 * Patrón suave, progresivo y no estridente (2 pulsos cortos).
 */
object HapticVibrationManager {

    private const val TAG = "HapticVibrationManager"

    fun triggerDiscreteVibration(context: Context) {
        val vibrator = getVibrator(context) ?: run {
            Log.w(TAG, "El dispositivo no cuenta con servicio de vibración.")
            return
        }

        if (!vibrator.hasVibrator()) {
            Log.w(TAG, "Vibrador no disponible en este dispositivo.")
            return
        }

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val timings = longArrayOf(0, 80, 120, 140)
                val amplitudes = intArrayOf(0, 100, 0, 180)

                val effect = if (vibrator.hasAmplitudeControl()) {
                    VibrationEffect.createWaveform(timings, amplitudes, -1)
                } else {
                    VibrationEffect.createWaveform(timings, -1)
                }
                vibrator.vibrate(effect)
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(longArrayOf(0, 80, 120, 140), -1)
            }
            Log.d(TAG, "Vibración háptica discreta ejecutada con éxito.")
        } catch (e: Exception) {
            Log.e(TAG, "Error al ejecutar vibración háptica: ${e.message}", e)
        }
    }

    private fun getVibrator(context: Context): Vibrator? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vibratorManager =
                context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vibratorManager?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }
}
