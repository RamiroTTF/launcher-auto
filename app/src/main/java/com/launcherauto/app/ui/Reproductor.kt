package com.launcherauto.app.ui

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.launcherauto.app.LauncherViewModel
import com.launcherauto.app.media.EstadoMedia
import com.launcherauto.app.ui.tema.LocalTema
import kotlinx.coroutines.delay

@Composable
fun Reproductor(vm: LauncherViewModel) {
    val acceso by vm.accesoNotificaciones.collectAsStateWithLifecycle()
    val estado by vm.reproduccion.estado.collectAsStateWithLifecycle()
    val context = LocalContext.current

    // El volumen se relee cada segundo, por si se cambia con los botones del celular o del auto.
    LaunchedEffect(Unit) {
        while (true) {
            vm.refrescarVolumen()
            delay(1000)
        }
    }

    val e = estado
    when {
        !acceso -> Mensaje(
            titulo = "Falta un permiso para ver lo que suena",
            texto = "Activá \"Launcher Auto\" en Acceso a notificaciones. Si Android no te deja, " +
                "andá a Ajustes > Apps > Launcher Auto > menú de tres puntos > Permitir ajustes restringidos, y volvé a intentar.",
            boton = "Abrir acceso a notificaciones",
        ) { context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }

        e == null -> Mensaje(
            titulo = "No hay nada sonando",
            texto = "Poné música en Spotify, YouTube Music u otra app y aparece acá.",
            boton = null,
        ) {}

        else -> ReproductorLleno(vm, e)
    }
}

@Composable
private fun ReproductorLleno(vm: LauncherViewModel, e: EstadoMedia) {
    val tema = LocalTema.current
    val volumen by vm.volumen.collectAsStateWithLifecycle()
    var posicion by remember { mutableLongStateOf(vm.reproduccion.posicionAhora(e)) }
    LaunchedEffect(e) {
        while (true) {
            posicion = vm.reproduccion.posicionAhora(e)
            delay(500)
        }
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val lado: Dp = min(maxHeight, maxWidth * 0.42f)
        val chico = maxHeight < 360.dp
        Row(
            Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(if (chico) 28.dp else 52.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Portada
            val forma = RoundedCornerShape(20.dp)
            Box(
                Modifier.size(lado).clip(forma).background(tema.linea).border(1.dp, tema.linea, forma),
                contentAlignment = Alignment.Center,
            ) {
                val portada = e.portada
                if (portada != null) {
                    Image(portada.asImageBitmap(), contentDescription = "Portada", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                } else {
                    IconoLinea(Iconos.musica, tema.suave, lado * 0.3f, grosor = 1f)
                }
            }

            // Datos y controles
            Column(
                Modifier.weight(1f).fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(if (chico) 12.dp else 22.dp, Alignment.CenterVertically),
            ) {
                Etiqueta("Reproduciendo · ${e.app}", color = tema.acento)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Texto(e.titulo, if (chico) 28.sp else 38.sp, peso = FontWeight.SemiBold, lineas = 2)
                    Texto(e.artista, if (chico) 18.sp else 24.sp, color = tema.suave)
                }
                BarraProgreso(posicion, e.duracionMs) { vm.reproduccion.irA(it) }
                Row(horizontalArrangement = Arrangement.spacedBy(32.dp), verticalAlignment = Alignment.CenterVertically) {
                    BotonControl(Iconos.anterior, "Anterior", 68.dp, 36.dp, borde = false) { vm.reproduccion.anterior() }
                    BotonControl(
                        if (e.reproduciendo) Iconos.pausa else Iconos.play,
                        if (e.reproduciendo) "Pausa" else "Reproducir",
                        if (chico) 80.dp else 96.dp, 38.dp, borde = true,
                    ) { vm.reproduccion.playPausa() }
                    BotonControl(Iconos.siguiente, "Siguiente", 68.dp, 36.dp, borde = false) { vm.reproduccion.siguiente() }
                }
                // Barrita de volumen: se desliza sin salir del reproductor.
                Row(
                    Modifier.widthIn(max = 480.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    IconoLinea(Iconos.volumen, tema.suave, 26.dp)
                    Slider(
                        value = volumen,
                        onValueChange = { vm.fijarVolumen(it) },
                        modifier = Modifier.weight(1f).semantics { contentDescription = "Volumen" },
                        colors = SliderDefaults.colors(
                            thumbColor = tema.acento,
                            activeTrackColor = tema.acento,
                            inactiveTrackColor = tema.linea,
                        ),
                    )
                    Texto("${(volumen * 100).toInt()}", 18.sp, color = tema.texto)
                }
            }
        }
    }
}

@Composable
private fun BarraProgreso(posicionMs: Long, duracionMs: Long, alIr: (Long) -> Unit) {
    val tema = LocalTema.current
    val fraccion = if (duracionMs > 0) (posicionMs.toFloat() / duracionMs).coerceIn(0f, 1f) else 0f
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(28.dp)
                .pointerInput(duracionMs) {
                    detectTapGestures { p ->
                        if (duracionMs > 0) alIr((p.x / size.width * duracionMs).toLong())
                    }
                },
            contentAlignment = Alignment.CenterStart,
        ) {
            Box(Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)).background(tema.linea))
            Box(Modifier.fillMaxWidth(fraccion).height(4.dp).clip(RoundedCornerShape(2.dp)).background(tema.acento))
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Texto(mmss(posicionMs), 16.sp, color = tema.suave)
            Texto(if (duracionMs > 0) mmss(duracionMs) else "--:--", 16.sp, color = tema.suave)
        }
    }
}

@Composable
private fun BotonControl(trazo: String, nombre: String, tam: Dp, icono: Dp, borde: Boolean, alTocar: () -> Unit) {
    val tema = LocalTema.current
    val color = if (borde) tema.acento else tema.texto
    Box(
        Modifier
            .size(tam)
            .clip(CircleShape)
            .then(if (borde) Modifier.border(1.5.dp, tema.acento, CircleShape) else Modifier)
            .clickable(onClick = alTocar)
            .semantics { contentDescription = nombre },
        contentAlignment = Alignment.Center,
    ) { IconoLinea(trazo, color, icono) }
}

@Composable
fun Mensaje(titulo: String, texto: String, boton: String?, alTocar: () -> Unit) {
    val tema = LocalTema.current
    Column(
        Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(18.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        IconoLinea(Iconos.musica, tema.acento, 64.dp, grosor = 1f)
        Texto(titulo, 26.sp, peso = FontWeight.Medium)
        Texto(texto, 18.sp, Modifier.widthIn(max = 620.dp), color = tema.suave, lineas = 4,
            alineacion = androidx.compose.ui.text.style.TextAlign.Center)
        if (boton != null) Opcion(boton, elegida = true, alTocar = alTocar)
    }
}

private fun mmss(ms: Long): String {
    val s = ms / 1000
    return "${s / 60}:${(s % 60).toString().padStart(2, '0')}"
}
