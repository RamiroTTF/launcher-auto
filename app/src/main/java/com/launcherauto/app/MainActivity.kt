package com.launcherauto.app

import android.app.ActivityOptions
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.Display
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.mutableStateOf
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.launcherauto.app.apps.AppsInstaladas
import com.launcherauto.app.ui.AccionesAuto
import com.launcherauto.app.ui.PantallaPrincipal

/**
 * La misma pantalla sirve para el celular y para la camioneta.
 * Android Auto (Android 15 o más) abre esta actividad en la pantalla del auto,
 * que para Android es una "segunda pantalla": así sabemos dónde estamos.
 */
class MainActivity : ComponentActivity() {

    private val vm: LauncherViewModel by viewModels()

    // Si Android pasa la app del celular al auto sin reiniciarla, esto se actualiza solo.
    private val enElAuto = mutableStateOf(false)

    private fun pantallaId(): Int =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) display?.displayId ?: Display.DEFAULT_DISPLAY
        else Display.DEFAULT_DISPLAY

    private fun enAuto() = pantallaId() != Display.DEFAULT_DISPLAY

    /** Abre otra app en una pantalla (la del auto o la del celular). Si no se pudo, devuelve false. */
    private fun abrirEnPantalla(intent: Intent?, pantalla: Int): Boolean {
        if (intent == null) return false
        return try {
            val opciones = ActivityOptions.makeBasic().setLaunchDisplayId(pantalla)
            startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), opciones.toBundle())
            true
        } catch (e: Exception) {
            false
        }
    }

    private val acciones = object : AccionesAuto {
        // Waze y Google Maps no se pueden abrir adentro de otra app en el auto: se abren en el celular
        // para elegir el destino, y Android Auto muestra el viaje con su propia pantalla.
        override fun abrirMapa(paquete: String) =
            abrirEnPantalla(packageManager.getLaunchIntentForPackage(paquete), Display.DEFAULT_DISPLAY)
        override fun abrirTelefono() = false
        override fun abrirApp(paquete: String) =
            abrirEnPantalla(AppsInstaladas.intentAuto(this@MainActivity, paquete), pantallaId())
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val auto = enAuto()
        enElAuto.value = auto
        // En el celular, siempre horizontal. En el auto manda la pantalla de la camioneta.
        if (!auto) requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        enableEdgeToEdge()
        // Pantalla siempre prendida y sin barras del sistema, como en el auto.
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        WindowCompat.getInsetsController(window, window.decorView).apply {
            hide(WindowInsetsCompat.Type.systemBars())
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
        setContent {
            if (enElAuto.value) PantallaPrincipal(vm, enAuto = true, acciones = acciones)
            else PantallaPrincipal(vm)
        }
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        enElAuto.value = enAuto()
    }

    override fun onResume() {
        super.onResume()
        vm.alVolver()
    }

    override fun onPause() {
        super.onPause()
        vm.alPausar()
    }
}
