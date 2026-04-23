package com.example.temporizador

import android.content.*
import android.content.res.ColorStateList
import android.graphics.Color
import android.os.*
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import java.util.*

class MainActivity : AppCompatActivity() {

    private var activo = false
    private lateinit var tvCronometro: TextView
    private lateinit var tvContador: TextView

    private val receptorTiempo = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val ms = intent?.getLongExtra("tiempo", 0L) ?: 0L
            val ciclos = intent?.getIntExtra("ciclos", 0) ?: 0

            val seg = (ms / 1000) % 60
            val min = (ms / (1000 * 60)) % 60
            tvCronometro.text = String.format(Locale.getDefault(), "%02d:%02d", min, seg)
            tvContador.text = "Ciclo: $ciclos"
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        tvCronometro = findViewById(R.id.tvCronometro)
        tvContador = findViewById(R.id.tvContador)
        val etMinutos = findViewById<EditText>(R.id.etMinutos)
        val etSegundos = findViewById<EditText>(R.id.etSegundos)
        val btnAccion = findViewById<Button>(R.id.btnAccion)
        val sbVibracion = findViewById<SeekBar>(R.id.sbVibracion)

        registerReceiver(receptorTiempo, IntentFilter("ACTUALIZAR_CRONOMETRO"), RECEIVER_EXPORTED)

        btnAccion.setOnClickListener {
            if (!activo) {
                val mins = etMinutos.text.toString().ifEmpty { "0" }.toFloat()
                val segs = etSegundos.text.toString().ifEmpty { "0" }.toFloat()
                val msTotales = ((mins * 60) + segs).toLong() * 1000

                if (msTotales > 0) {
                    val serviceIntent = Intent(this, VibradorService::class.java)
                    serviceIntent.putExtra("intervalo", msTotales)
                    serviceIntent.putExtra("duracionVibe", sbVibracion.progress.toLong())

                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        startForegroundService(serviceIntent)
                    } else {
                        startService(serviceIntent)
                    }

                    btnAccion.text = "DETENER"
                    btnAccion.backgroundTintList = ColorStateList.valueOf(Color.RED)
                    activo = true
                }
            } else {
                stopService(Intent(this, VibradorService::class.java))
                btnAccion.text = "INICIAR"
                btnAccion.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#4CAF50"))
                tvCronometro.text = "00:00"
                tvContador.text = "Ciclo: 0"
                activo = false
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        try { unregisterReceiver(receptorTiempo) } catch (e: Exception) {}
    }
}