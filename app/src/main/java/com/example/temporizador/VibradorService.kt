package com.example.temporizador

import android.app.*
import android.content.Context
import android.content.Intent
import android.os.*

class VibradorService : Service() {

    private val CHANNEL_ID = "VibradorServiceChannel"
    private var timer: CountDownTimer? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private var contadorCiclos = 0

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val ms = intent?.getLongExtra("intervalo", 30000L) ?: 30000L
        val duracionVibe = intent?.getLongExtra("duracionVibe", 500L) ?: 500L

        contadorCiclos = 0 // Reiniciar contador al empezar

        val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
        wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "VibradorApp::WakeLock")
        wakeLock?.acquire(24*60*60*1000L) // 24 horas max

        startForeground(1, crearNotificacion("Empezando..."))
        iniciarCronometro(ms, duracionVibe)

        return START_STICKY
    }

    private fun iniciarCronometro(intervalo: Long, duracionVibe: Long) {
        timer?.cancel()
        timer = object : CountDownTimer(intervalo, 1000) {
            override fun onTick(millisUntilFinished: Long) {
                val intent = Intent("ACTUALIZAR_CRONOMETRO")
                intent.putExtra("tiempo", millisUntilFinished)
                intent.putExtra("ciclos", contadorCiclos)
                sendBroadcast(intent)
            }

            override fun onFinish() {
                contadorCiclos++
                vibrar(duracionVibe)
                actualizarNotificacion("Ciclo: $contadorCiclos completado")
                iniciarCronometro(intervalo, duracionVibe)
            }
        }.start()
    }

    private fun vibrar(duracion: Long) {
        val v = getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        v.vibrate(VibrationEffect.createOneShot(duracion, VibrationEffect.DEFAULT_AMPLITUDE))
    }

    private fun crearNotificacion(texto: String): Notification {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(CHANNEL_ID, "Vibrador", NotificationManager.IMPORTANCE_LOW)
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
        return androidx.core.app.NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Temporizador Activo")
            .setContentText(texto)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .build()
    }

    private fun actualizarNotificacion(texto: String) {
        val notification = crearNotificacion(texto)
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(1, notification)
    }

    override fun onDestroy() {
        timer?.cancel()
        if (wakeLock?.isHeld == true) wakeLock?.release()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}