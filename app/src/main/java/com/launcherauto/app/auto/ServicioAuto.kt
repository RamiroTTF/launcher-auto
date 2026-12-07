package com.launcherauto.app.auto

import android.app.Application
import android.content.Intent
import androidx.car.app.AppManager
import androidx.car.app.CarAppService
import androidx.car.app.CarContext
import androidx.car.app.Screen
import androidx.car.app.Session
import androidx.car.app.SessionInfo
import androidx.car.app.SurfaceCallback
import androidx.car.app.SurfaceContainer
import androidx.car.app.model.Action
import androidx.car.app.model.ActionStrip
import androidx.car.app.model.CarIcon
import androidx.car.app.model.Template
import androidx.car.app.navigation.model.NavigationTemplate
import androidx.car.app.validation.HostValidator
import androidx.core.graphics.drawable.IconCompat
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import com.launcherauto.app.R
import kotlinx.coroutines.flow.MutableSharedFlow

/**
 * Lo que hace aparecer la app dentro de Android Auto.
 *
 * Truco (el mismo que usa Fermata en su modo pantalla completa): la app se presenta
 * como app de "navegación". Android Auto les da a esas apps una superficie en blanco
 * para dibujar el mapa, y ahí dibujamos nuestra propia pantalla.
 * Como no viene de la Play Store, en Android Auto tiene que estar activado
 * Ajustes para desarrolladores > Fuentes desconocidas.
 */
class ServicioAuto : CarAppService() {

    override fun createHostValidator(): HostValidator = HostValidator.ALLOW_ALL_HOSTS_VALIDATOR

    override fun onCreateSession(sessionInfo: SessionInfo): Session = object : Session() {
        override fun onCreateScreen(intent: Intent): Screen = PantallaAuto(carContext)
    }
}

/** Avisos desde los botones de Android Auto hacia nuestra pantalla. */
object EventosAuto {
    val inicio = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
}

private class PantallaAuto(ctx: CarContext) : Screen(ctx), SurfaceCallback {

    private val superficie = SuperficieCompose(ctx.applicationContext as Application)

    init {
        ctx.getCarService(AppManager::class.java).setSurfaceCallback(this)
        lifecycle.addObserver(object : DefaultLifecycleObserver {
            override fun onDestroy(owner: LifecycleOwner) {
                superficie.destruir()
            }
        })
    }

    override fun onSurfaceAvailable(surfaceContainer: SurfaceContainer) {
        val s = surfaceContainer.surface ?: return
        superficie.mostrar(s, surfaceContainer.width, surfaceContainer.height, surfaceContainer.dpi)
    }

    override fun onSurfaceDestroyed(surfaceContainer: SurfaceContainer) {
        superficie.ocultar()
    }

    override fun onClick(x: Float, y: Float) {
        superficie.tocar(x, y)
    }

    override fun onScroll(distanceX: Float, distanceY: Float) {
        superficie.arrastrar(distanceX, distanceY)
    }

    override fun onGetTemplate(): Template {
        // Android Auto exige al menos un botón propio arriba a la derecha: lo usamos para volver al reproductor.
        val inicio = Action.Builder()
            .setIcon(CarIcon.Builder(IconCompat.createWithResource(carContext, R.drawable.ic_inicio)).build())
            .setOnClickListener { EventosAuto.inicio.tryEmit(Unit) }
            .build()
        return NavigationTemplate.Builder()
            .setActionStrip(ActionStrip.Builder().addAction(inicio).build())
            .setMapActionStrip(ActionStrip.Builder().addAction(Action.PAN).build())
            .build()
    }
}
