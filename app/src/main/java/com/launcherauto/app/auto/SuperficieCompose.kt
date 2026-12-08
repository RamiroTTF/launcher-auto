package com.launcherauto.app.auto

import android.app.Application
import android.app.Presentation
import android.content.Intent
import android.net.Uri
import androidx.car.app.CarContext
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.InputDevice
import android.view.MotionEvent
import android.view.Surface
import android.view.View
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.result.ActivityResultRegistry
import androidx.activity.result.ActivityResultRegistryOwner
import androidx.activity.result.contract.ActivityResultContract
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.ComposeView
import androidx.core.app.ActivityOptionsCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.launcherauto.app.LauncherViewModel
import com.launcherauto.app.MainActivity
import com.launcherauto.app.ui.AccionesAuto
import com.launcherauto.app.ui.PantallaPrincipal

/**
 * Dibuja la misma pantalla del celular (PantallaPrincipal) sobre la superficie que da
 * Android Auto: se crea una pantalla virtual con esa superficie y se muestra ahí.
 * Los toques del auto llegan como "clic" y "arrastre" y se reenvían a la pantalla.
 */
class SuperficieCompose(private val carContext: CarContext) : LifecycleOwner, SavedStateRegistryOwner, ViewModelStoreOwner {

    private val app = carContext.applicationContext as Application

    private val acciones = object : AccionesAuto {
        override fun abrirMapa(paquete: String) = intentar {
            carContext.startCarApp(Intent(CarContext.ACTION_NAVIGATE, Uri.parse("geo:0,0?q=")))
        }

        override fun abrirTelefono() = intentar {
            carContext.startCarApp(Intent(Intent.ACTION_DIAL, Uri.parse("tel:")))
        }

        private fun intentar(accion: () -> Unit): Boolean = try {
            accion()
            true
        } catch (e: Exception) {
            false
        }
    }

    private val registro = LifecycleRegistry(this)
    private val guardado = SavedStateRegistryController.create(this)
    override val lifecycle: Lifecycle get() = registro
    override val savedStateRegistry: SavedStateRegistry get() = guardado.savedStateRegistry
    override val viewModelStore = ViewModelStore()

    private val vm: LauncherViewModel by lazy {
        ViewModelProvider(this, ViewModelProvider.AndroidViewModelFactory.getInstance(app))[LauncherViewModel::class.java]
    }

    private var pantallaVirtual: VirtualDisplay? = null
    private var presentacion: Presentation? = null
    private var ancho = 0
    private var alto = 0
    private var dpi = 0

    // En el auto no se pueden mostrar los pedidos de permiso: se abre la app en el celular.
    private val resultados = object : ActivityResultRegistryOwner {
        override val activityResultRegistry: ActivityResultRegistry = object : ActivityResultRegistry() {
            override fun <I, O> onLaunch(
                requestCode: Int,
                contract: ActivityResultContract<I, O>,
                input: I,
                options: ActivityOptionsCompat?,
            ) {
                app.startActivity(Intent(app, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
        }
    }

    init {
        guardado.performAttach()
        guardado.performRestore(null)
        registro.currentState = Lifecycle.State.CREATED
    }

    fun mostrar(superficie: Surface, w: Int, h: Int, densidad: Int) {
        val mismoTamanio = w == ancho && h == alto && densidad == dpi
        val vd = pantallaVirtual
        if (vd != null && mismoTamanio) {
            vd.surface = superficie
        } else {
            cerrarPantalla()
            ancho = w
            alto = h
            dpi = densidad
            crearPantalla(superficie)
        }
        registro.currentState = Lifecycle.State.RESUMED
        vm.alVolver()
    }

    fun ocultar() {
        pantallaVirtual?.surface = null
        if (registro.currentState.isAtLeast(Lifecycle.State.STARTED)) registro.currentState = Lifecycle.State.CREATED
        vm.alPausar()
    }

    fun destruir() {
        cerrarPantalla()
        registro.currentState = Lifecycle.State.DESTROYED
        viewModelStore.clear()
    }

    private fun crearPantalla(superficie: Surface) {
        val dm = app.getSystemService(DisplayManager::class.java)
        val vd = dm.createVirtualDisplay(
            "LauncherAuto", ancho, alto, dpi, superficie,
            DisplayManager.VIRTUAL_DISPLAY_FLAG_PRESENTATION or DisplayManager.VIRTUAL_DISPLAY_FLAG_OWN_CONTENT_ONLY,
        )
        pantallaVirtual = vd
        val p = Presentation(app, vd.display, android.R.style.Theme_Material_NoActionBar_Fullscreen)
        val vista = ComposeView(p.context).apply {
            setViewTreeLifecycleOwner(this@SuperficieCompose)
            setViewTreeSavedStateRegistryOwner(this@SuperficieCompose)
            setViewTreeViewModelStoreOwner(this@SuperficieCompose)
            setContent {
                CompositionLocalProvider(LocalActivityResultRegistryOwner provides resultados) {
                    PantallaPrincipal(vm, enAuto = true, acciones = acciones)
                }
            }
        }
        p.setContentView(vista)
        p.window?.decorView?.let {
            it.setViewTreeLifecycleOwner(this)
            it.setViewTreeSavedStateRegistryOwner(this)
            it.setViewTreeViewModelStoreOwner(this)
        }
        p.show()
        presentacion = p
    }

    private fun cerrarPantalla() {
        presentacion?.dismiss()
        presentacion = null
        pantallaVirtual?.release()
        pantallaVirtual = null
    }

    // ---------- Toques ----------

    private val principal = Handler(Looper.getMainLooper())
    private var arrastrando = false
    private var inicioArrastre = 0L
    private var ax = 0f
    private var ay = 0f
    private val soltar = Runnable {
        val v = vista()
        if (arrastrando && v != null) enviar(v, inicioArrastre, SystemClock.uptimeMillis(), MotionEvent.ACTION_UP, ax, ay)
        arrastrando = false
    }

    private fun vista(): View? = presentacion?.window?.decorView

    fun tocar(x: Float, y: Float) {
        val v = vista() ?: return
        val t = SystemClock.uptimeMillis()
        enviar(v, t, t, MotionEvent.ACTION_DOWN, x, y)
        enviar(v, t, t + 60, MotionEvent.ACTION_UP, x, y)
    }

    /** Android Auto solo dice cuánto se movió el dedo, no dónde empezó: se arrastra desde el centro. */
    fun arrastrar(dx: Float, dy: Float) {
        val v = vista() ?: return
        val t = SystemClock.uptimeMillis()
        if (!arrastrando) {
            ax = ancho / 2f
            ay = alto / 2f
            inicioArrastre = t
            enviar(v, t, t, MotionEvent.ACTION_DOWN, ax, ay)
            arrastrando = true
        }
        ax -= dx
        ay -= dy
        enviar(v, inicioArrastre, t, MotionEvent.ACTION_MOVE, ax, ay)
        principal.removeCallbacks(soltar)
        principal.postDelayed(soltar, 300)
    }

    private fun enviar(v: View, abajo: Long, ahora: Long, accion: Int, x: Float, y: Float) {
        val e = MotionEvent.obtain(abajo, ahora, accion, x, y, 0)
        e.source = InputDevice.SOURCE_TOUCHSCREEN
        v.dispatchTouchEvent(e)
        e.recycle()
    }
}
