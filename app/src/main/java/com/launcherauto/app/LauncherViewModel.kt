package com.launcherauto.app

import android.app.Application
import android.net.Uri
import androidx.compose.ui.graphics.ImageBitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.launcherauto.app.actualizaciones.Actualizaciones
import com.launcherauto.app.actualizaciones.Novedad
import com.launcherauto.app.ajustes.Ajustes
import com.launcherauto.app.ajustes.ModoFondo
import com.launcherauto.app.ajustes.RepositorioAjustes
import com.launcherauto.app.apps.AppInfo
import com.launcherauto.app.apps.AppsInstaladas
import com.launcherauto.app.fondo.Fondo
import com.launcherauto.app.media.Reproduccion
import com.launcherauto.app.media.Volumen
import com.launcherauto.app.sensores.VelocidadGps
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** El "cerebro" de la pantalla: junta ajustes, reproductor, GPS, volumen, apps y fondo. */
class LauncherViewModel(private val app: Application) : AndroidViewModel(app) {

    private val repo = RepositorioAjustes(app)
    private val volumenSistema = Volumen(app)

    /** null mientras se cargan los ajustes guardados (una fracción de segundo al abrir). */
    val ajustes: StateFlow<Ajustes?> = repo.ajustes.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val reproduccion = Reproduccion(app)
    val gps = VelocidadGps(app)

    val accesoNotificaciones = MutableStateFlow(reproduccion.tieneAcceso())
    val volumen = MutableStateFlow(volumenSistema.fraccion())
    val apps = MutableStateFlow<List<AppInfo>>(emptyList())
    val imagenFondo = MutableStateFlow<ImageBitmap?>(null)
    val novedad = MutableStateFlow<Novedad?>(null)
    val permisoUbicacion = MutableStateFlow(gps.tienePermiso())
    val permisoFondoCelular = MutableStateFlow(Fondo.puedeLeerCelular(app))

    init {
        viewModelScope.launch {
            apps.value = withContext(Dispatchers.Default) { AppsInstaladas.listar(app) }
        }
        viewModelScope.launch { novedad.value = Actualizaciones.buscar() }
        viewModelScope.launch {
            // La primera vez se arman los atajos con lo que haya instalado.
            if (repo.ajustes.first().atajos == null) {
                val iniciales = withContext(Dispatchers.Default) { AppsInstaladas.atajosIniciales(app) }
                repo.actualizar { if (it.atajos == null) it.copy(atajos = iniciales) else it }
            }
        }
        viewModelScope.launch {
            repo.ajustes.map { it.fondo }.distinctUntilChanged().collect { cargarFondo(it) }
        }
        viewModelScope.launch {
            repo.ajustes.map { it.velocimetro }.distinctUntilChanged().collect { activo ->
                if (activo) gps.iniciar() else gps.detener()
            }
        }
    }

    fun cambiar(cambio: (Ajustes) -> Ajustes) {
        viewModelScope.launch { repo.actualizar(cambio) }
    }

    /** Se llama cada vez que la app vuelve a primer plano (por ejemplo, después de dar un permiso). */
    fun alVolver() {
        accesoNotificaciones.value = reproduccion.tieneAcceso()
        reproduccion.iniciar()
        refrescarVolumen()
        permisoUbicacion.value = gps.tienePermiso()
        if (ajustes.value?.velocimetro != false) gps.iniciar()
        val puedeFondo = Fondo.puedeLeerCelular(app)
        if (puedeFondo != permisoFondoCelular.value) {
            permisoFondoCelular.value = puedeFondo
            ajustes.value?.fondo?.let { modo -> viewModelScope.launch { cargarFondo(modo) } }
        }
    }

    fun alPausar() {
        gps.detener()
    }

    fun permisoUbicacionDado() {
        permisoUbicacion.value = gps.tienePermiso()
        gps.iniciar()
    }

    fun refrescarVolumen() {
        volumen.value = volumenSistema.fraccion()
    }

    fun fijarVolumen(f: Float) {
        volumenSistema.fijar(f)
        volumen.value = f
    }

    fun abrirApp(paquete: String) = AppsInstaladas.abrir(app, paquete)

    fun elegirImagen(uri: Uri) {
        viewModelScope.launch {
            if (Fondo.guardarPropia(app, uri)) {
                imagenFondo.value = Fondo.cargarPropia(app)
                repo.actualizar { it.copy(fondo = ModoFondo.PROPIA) }
            }
        }
    }

    private suspend fun cargarFondo(modo: ModoFondo) {
        imagenFondo.value = when (modo) {
            ModoFondo.LISO -> null
            ModoFondo.PROPIA -> Fondo.cargarPropia(app)
            ModoFondo.CELULAR -> if (Fondo.puedeLeerCelular(app)) Fondo.cargarCelular(app) else null
        }
    }

    override fun onCleared() {
        reproduccion.detener()
        gps.detener()
    }
}
