package com.launcherauto.app.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.launcherauto.app.BuildConfig
import com.launcherauto.app.LauncherViewModel
import com.launcherauto.app.ajustes.ATAJO_MUSICA
import com.launcherauto.app.auto.EventosAuto
import com.launcherauto.app.ajustes.ModoNoche
import com.launcherauto.app.ajustes.PosicionBarra
import com.launcherauto.app.ui.tema.LocalTema
import com.launcherauto.app.ui.tema.Paletas
import com.launcherauto.app.ui.tema.Tipografias
import com.launcherauto.app.ui.tema.construirTema
import kotlinx.coroutines.delay
import java.util.Calendar

enum class Seccion { MUSICA, LLAMADAS, APPS, CONFIG }

/**
 * Lo que se puede abrir directo en la pantalla de la camioneta.
 * Android Auto solo deja abrir su navegador y su teléfono; devuelven false si no se pudo.
 */
interface AccionesAuto {
    fun abrirMapa(paquete: String): Boolean
    fun abrirTelefono(): Boolean
    fun abrirApp(paquete: String): Boolean = false
}

private const val ALTO_BARRA = 84
private const val ANCHO_BARRA = 92

@Composable
/** enAuto = se está dibujando en la pantalla de la camioneta (Android Auto), no en el celular. */
fun PantallaPrincipal(vm: LauncherViewModel, enAuto: Boolean = false, acciones: AccionesAuto? = null) {
    val ajustes = vm.ajustes.collectAsStateWithLifecycle().value
    if (ajustes == null) {
        Box(Modifier.fillMaxSize().background(Color.Black))
        return
    }
    val context = LocalContext.current
    val apps by vm.apps.collectAsStateWithLifecycle()
    val fondo by vm.imagenFondo.collectAsStateWithLifecycle()
    val novedad by vm.novedad.collectAsStateWithLifecycle()

    // Hora, para el modo noche automático (se revisa cada minuto).
    val hora by produceState(Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
        while (true) {
            delay(60_000)
            value = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        }
    }
    val noche = when (ajustes.noche) {
        ModoNoche.SIEMPRE -> true
        ModoNoche.NUNCA -> false
        ModoNoche.AUTO -> hora >= 19 || hora < 7
    }
    val tema = construirTema(Paletas.porId(ajustes.paleta), Tipografias.porId(ajustes.tipografia), noche)

    var seccion by rememberSaveable { mutableStateOf(Seccion.MUSICA) }
    var cajonVelocidad by rememberSaveable { mutableStateOf(false) }
    var avisoCerrado by rememberSaveable { mutableStateOf(false) }

    // Aviso corto arriba (por ejemplo, "esta app todavía no se abre en el auto").
    var aviso by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(aviso) {
        if (aviso != null) {
            delay(5000)
            aviso = null
        }
    }

    // Abrir una app: en el celular, normal. En el auto, solo mapa y teléfono van a la pantalla de la camioneta.
    val abrir: (String) -> Unit = { paquete ->
        if (iconoParaPaquete(paquete) == Iconos.llamadas) {
            // Llamadas: marcador propio, en el celular y en el auto.
            seccion = Seccion.LLAMADAS
        } else if (!enAuto || acciones == null) {
            vm.abrirApp(paquete)
        } else {
            val nombre = apps.firstOrNull { it.paquete == paquete }?.nombre ?: "Esa app"
            when (iconoParaPaquete(paquete)) {
                Iconos.mapa -> aviso = if (acciones.abrirMapa(paquete)) {
                    "$nombre se abrió en el celular: elegí el destino ahí (con el auto parado). El viaje aparece en Android Auto."
                } else {
                    "No se pudo abrir $nombre. Abrilo desde el menú de Android Auto."
                }
                else -> if (!acciones.abrirApp(paquete)) aviso = "$nombre no se puede abrir en la pantalla del auto."
            }
        }
    }

    // Botón de Android Auto (arriba a la derecha): vuelve al reproductor.
    LaunchedEffect(enAuto) {
        if (enAuto) EventosAuto.inicio.collect { seccion = Seccion.MUSICA }
    }

    CompositionLocalProvider(LocalTema provides tema) {
        BoxWithConstraints(Modifier.fillMaxSize().background(tema.fondo)) {
            val abajo = ajustes.barra == PosicionBarra.ABAJO

            // Fondo de pantalla, con un velo para que se lea todo encima.
            fondo?.let { img ->
                Image(img, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                Box(Modifier.fillMaxSize().background(tema.fondo.copy(alpha = 0.6f)))
            }

            val relleno = if (abajo) {
                PaddingValues(start = 40.dp, end = 48.dp, top = 28.dp, bottom = (ALTO_BARRA + 32).dp)
            } else {
                PaddingValues(start = (ANCHO_BARRA + 36).dp, end = 48.dp, top = 28.dp, bottom = 28.dp)
            }
            Box(Modifier.fillMaxSize().padding(relleno)) {
                when (seccion) {
                    Seccion.MUSICA -> Reproductor(vm)
                    Seccion.LLAMADAS -> PantallaLlamadas(alAvisar = { aviso = it })
                    Seccion.APPS -> PantallaApps(if (enAuto) apps.filter { it.enAuto } else apps, enAuto, alAbrir = abrir, alConfigurar = { seccion = Seccion.CONFIG })
                    Seccion.CONFIG -> Configuracion(vm, ajustes, apps)
                }
            }

            // Barra de atajos.
            val items = (ajustes.atajos ?: listOf(ATAJO_MUSICA)).mapNotNull { clave ->
                if (clave == ATAJO_MUSICA) {
                    ItemBarra(clave, "Música", Iconos.musica, "M", seccion == Seccion.MUSICA) { seccion = Seccion.MUSICA }
                } else {
                    val app = apps.firstOrNull { it.paquete == clave } ?: return@mapNotNull null
                    val icono = iconoParaPaquete(clave)
                    // En el auto solo quedan los atajos que funcionan ahí.
                    if (enAuto && icono != Iconos.mapa && icono != Iconos.llamadas && !app.enAuto) return@mapNotNull null
                    val activo = icono == Iconos.llamadas && seccion == Seccion.LLAMADAS
                    ItemBarra(clave, app.nombre, icono, app.nombre.take(1).uppercase(), activo) {
                        abrir(clave)
                    }
                }
            } + ItemBarra("menu", "Apps y configuración", Iconos.menu, "", seccion == Seccion.APPS || seccion == Seccion.CONFIG) {
                seccion = if (seccion == Seccion.APPS) Seccion.MUSICA else Seccion.APPS
            }
            Barra(
                items = items,
                vertical = !abajo,
                modifier = if (abajo) {
                    Modifier.align(Alignment.BottomCenter).padding(start = 24.dp, end = 24.dp, bottom = 14.dp).height(ALTO_BARRA.dp)
                } else {
                    Modifier.align(Alignment.CenterStart).padding(start = 14.dp, top = 14.dp, bottom = 14.dp).width(ANCHO_BARRA.dp)
                },
            )

            // Velocímetro escondido a la derecha.
            if (ajustes.velocimetro) {
                AnimatedVisibility(
                    visible = cajonVelocidad,
                    enter = slideInHorizontally { it } + fadeIn(),
                    exit = slideOutHorizontally { it } + fadeOut(),
                    modifier = Modifier.align(Alignment.CenterEnd).padding(end = 28.dp),
                ) {
                    Velocimetro(vm, alPedirPermiso = { seccion = Seccion.CONFIG })
                }
                Pestania(
                    abierta = cajonVelocidad,
                    alCambiar = { cajonVelocidad = it },
                    modifier = Modifier.align(Alignment.CenterEnd),
                )
            }

            // Aviso corto.
            aviso?.let { texto ->
                Box(
                    Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 16.dp)
                        .widthIn(max = 720.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(tema.vidrio)
                        .border(1.dp, tema.linea, RoundedCornerShape(18.dp))
                        .clickable { aviso = null }
                        .padding(horizontal = 22.dp, vertical = 14.dp),
                ) { Texto(texto, 17.sp, lineas = 3) }
            }

            // Aviso de versión nueva.
            val n = novedad
            if (n != null && !avisoCerrado) {
                AvisoActualizacion(
                    version = n.version,
                    alDescargar = { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(n.url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) },
                    alCerrar = { avisoCerrado = true },
                    modifier = Modifier.align(Alignment.TopCenter).padding(top = 16.dp),
                )
            }

            // Brillo propio de la app: una capa negra encima de todo (no bloquea los toques).
            val oscuridad = ((1f - ajustes.brillo) * 0.75f + if (noche) 0.1f else 0f).coerceIn(0f, 0.85f)
            if (oscuridad > 0f) Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = oscuridad)))
        }
    }
}

/** Pestañita fina del borde derecho: se toca o se desliza para mostrar u ocultar el velocímetro. */
@Composable
private fun Pestania(abierta: Boolean, alCambiar: (Boolean) -> Unit, modifier: Modifier) {
    val tema = LocalTema.current
    val arrastre = remember { floatArrayOf(0f) }
    Box(
        modifier = modifier
            .width(28.dp)
            .height(150.dp)
            .pointerInput(abierta) {
                detectHorizontalDragGestures(
                    onDragStart = { arrastre[0] = 0f },
                    onDragEnd = {
                        if (arrastre[0] < -30f) alCambiar(true) else if (arrastre[0] > 30f) alCambiar(false)
                    },
                ) { _, d -> arrastre[0] += d }
            }
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { alCambiar(!abierta) },
        contentAlignment = Alignment.CenterEnd,
    ) {
        Box(
            Modifier
                .width(4.dp)
                .height(56.dp)
                .clip(RoundedCornerShape(topStart = 2.dp, bottomStart = 2.dp))
                .background(tema.suave.copy(alpha = 0.6f)),
        )
    }
}

@Composable
private fun AvisoActualizacion(version: String, alDescargar: () -> Unit, alCerrar: () -> Unit, modifier: Modifier) {
    val tema = LocalTema.current
    val forma = RoundedCornerShape(18.dp)
    Row(
        modifier = modifier
            .widthIn(max = 720.dp)
            .clip(forma)
            .background(tema.vidrio)
            .border(1.dp, tema.acento, forma)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Texto("Hay una versión nueva: $version (tenés la ${BuildConfig.VERSION_NAME})", 16.sp, peso = FontWeight.Medium)
            Texto("Actualizala: los cambios de Android Auto pueden dejar de funcionar con esta.", 14.sp, color = tema.suave, lineas = 2)
        }
        Opcion("Descargar", elegida = true, alTocar = alDescargar)
        Opcion("Después", elegida = false, alTocar = alCerrar)
    }
}
