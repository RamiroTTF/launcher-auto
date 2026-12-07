package com.launcherauto.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.launcherauto.app.ui.tema.LocalTema

/*
 * Íconos de línea fina. Cada uno es un trazo en una grilla de 24×24
 * (el mismo formato que los SVG). Para cambiar uno, reemplazá su texto.
 */
object Iconos {
    const val musica = "M9 18V5l12-2v13 M9 18a3 3 0 1 1-6 0a3 3 0 1 1 6 0 M21 16a3 3 0 1 1-6 0a3 3 0 1 1 6 0"
    const val mapa = "M3 11l19-9-9 19-2-8-8-2z"
    const val llamadas = "M5 4h4l2 5-2.5 1.5a11 11 0 0 0 5 5L15 13l5 2v4a2 2 0 0 1-2 2A16 16 0 0 1 3 6a2 2 0 0 1 2-2"
    const val mensajes = "M21 15a2 2 0 0 1-2 2H7l-4 4V5a2 2 0 0 1 2-2h14a2 2 0 0 1 2 2z"
    const val menu = "M4 4h6v6H4z M14 4h6v6h-6z M4 14h6v6H4z M14 14h6v6h-6z"
    const val ajustes = "M4 21v-7 M4 10V3 M12 21v-9 M12 8V3 M20 21v-5 M20 12V3 M1 14h6 M9 8h6 M17 16h6"
    const val anterior = "M19 20L9 12l10-8v16z M5 19V5"
    const val siguiente = "M5 4l10 8-10 8V4z M19 5v14"
    const val play = "M7 4l13 8-13 8z"
    const val pausa = "M7 4h3v16H7z M14 4h3v16h-3z"
    const val volumen = "M11 5L6 9H2v6h4l5 4V5z M15.5 8.5a5 5 0 0 1 0 7 M19 5a10 10 0 0 1 0 14"
    const val subir = "M18 15l-6-6-6 6"
    const val bajar = "M6 9l6 6 6-6"
    const val quitar = "M6 6l12 12 M18 6L6 18"
    const val agregar = "M12 5v14 M5 12h14"
}

/** Ícono para un atajo según el tipo de app (si no se reconoce, devuelve null y se usa la inicial). */
fun iconoParaPaquete(paquete: String): String? {
    val p = paquete.lowercase()
    return when {
        listOf("spotify", "music", "deezer", "tidal", "radio", "podcast").any { it in p } -> Iconos.musica
        listOf("maps", "waze", "navigation", "osmand").any { it in p } -> Iconos.mapa
        listOf("dialer", "phone", "contacts").any { it in p } -> Iconos.llamadas
        listOf("whatsapp", "messag", "telegram", "mms", "sms").any { it in p } -> Iconos.mensajes
        else -> null
    }
}

@Composable
fun IconoLinea(
    trazo: String,
    color: Color,
    tam: Dp,
    modifier: Modifier = Modifier,
    grosor: Float = 1.4f,
) {
    val path = remember(trazo) { PathParser().parsePathString(trazo).toPath() }
    Canvas(modifier.size(tam)) {
        val s = size.minDimension / 24f
        scale(s, pivot = Offset.Zero) {
            drawPath(path, color, style = Stroke(width = grosor, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

@Composable
fun Texto(
    texto: String,
    tam: TextUnit,
    modifier: Modifier = Modifier,
    color: Color = LocalTema.current.texto,
    peso: FontWeight = FontWeight.Normal,
    espaciado: TextUnit = 0.sp,
    lineas: Int = 1,
    alineacion: TextAlign = TextAlign.Start,
) {
    val tema = LocalTema.current
    BasicText(
        text = texto,
        modifier = modifier,
        style = TextStyle(
            color = color,
            fontSize = tam,
            fontWeight = peso,
            fontFamily = tema.familia,
            letterSpacing = espaciado,
            textAlign = alineacion,
        ),
        maxLines = lineas,
        overflow = TextOverflow.Ellipsis,
    )
}

/** Etiqueta chica en mayúsculas espaciadas (títulos de sección). */
@Composable
fun Etiqueta(texto: String, modifier: Modifier = Modifier, color: Color = LocalTema.current.suave) {
    Texto(texto.uppercase(), 12.sp, modifier, color = color, peso = FontWeight.Medium, espaciado = 2.sp)
}

/** Botón de opción (tipo "chip"): marcado cuando está elegido. */
@Composable
fun Opcion(texto: String, elegida: Boolean, alTocar: () -> Unit) {
    val tema = LocalTema.current
    val forma = RoundedCornerShape(12.dp)
    Box(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(forma)
            .border(1.dp, if (elegida) tema.acento else tema.linea, forma)
            .clickable(onClick = alTocar)
            .padding(horizontal = 18.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Texto(texto, 16.sp, color = if (elegida) tema.acento else tema.texto)
    }
}
