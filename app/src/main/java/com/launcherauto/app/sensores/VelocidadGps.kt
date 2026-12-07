package com.launcherauto.app.sensores

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationListener
import android.location.LocationManager
import android.os.Looper
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlin.math.roundToInt

/** Velocidad en km/h tomada del GPS del celular. null = todavía sin señal. */
class VelocidadGps(private val context: Context) {

    private val ubicacion = context.getSystemService(LocationManager::class.java)
    private val _kmh = MutableStateFlow<Int?>(null)
    val kmh: StateFlow<Int?> = _kmh
    private var activo = false

    private val escucha = LocationListener { loc ->
        _kmh.value = if (loc.hasSpeed()) (loc.speed * 3.6f).roundToInt() else 0
    }

    fun tienePermiso(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED

    @SuppressLint("MissingPermission")
    fun iniciar() {
        if (activo || !tienePermiso() || ubicacion == null) return
        try {
            ubicacion.requestLocationUpdates(LocationManager.GPS_PROVIDER, 500L, 0f, escucha, Looper.getMainLooper())
            activo = true
        } catch (e: Exception) {
            // GPS apagado o no disponible.
        }
    }

    fun detener() {
        if (!activo) return
        ubicacion?.removeUpdates(escucha)
        activo = false
    }
}
