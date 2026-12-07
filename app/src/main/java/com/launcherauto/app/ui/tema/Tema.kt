package com.launcherauto.app.ui.tema

import android.graphics.Typeface
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.FontFamily

/*
 * ACÁ SE CAMBIAN LOS COLORES Y LAS TIPOGRAFÍAS.
 *
 * Cada paleta tiene cuatro colores:
 *  - fondo:  el color de atrás de todo
 *  - acento: el color de lo activo (ícono marcado, play, barras)
 *  - texto:  el texto principal
 *  - suave:  textos secundarios (artista, etiquetas)
 *
 * Los colores van en formato 0xFF + hex. Ej: #7CC4FF se escribe Color(0xFF7CC4FF).
 * Para probar una paleta nueva, copiá una línea, cambiale id, nombre y colores,
 * y agregala a la lista "todas". Aparece sola en Configuración.
 */
data class Paleta(
    val id: String,
    val nombre: String,
    val fondo: Color,
    val acento: Color,
    val texto: Color,
    val suave: Color,
)

object Paletas {
    val hielo = Paleta("hielo", "Hielo", Color(0xFF0A0E14), Color(0xFF7CC4FF), Color(0xFFE6EEF7), Color(0xFF93A3B8))
    val agua = Paleta("agua", "Verde agua", Color(0xFF061112), Color(0xFF4FE3C8), Color(0xFFDDF6F2), Color(0xFF8DB3AE))
    val violeta = Paleta("violeta", "Violeta", Color(0xFF0F0D1A), Color(0xFF9D8CFF), Color(0xFFECEAFF), Color(0xFFA39FC6))
    val grafito = Paleta("grafito", "Grafito", Color(0xFF0E1012), Color(0xFFC9D4E0), Color(0xFFEEF1F4), Color(0xFF9AA3AD))

    val todas = listOf(hielo, agua, violeta, grafito)
    fun porId(id: String) = todas.firstOrNull { it.id == id } ?: hielo
}

/*
 * Tipografías. Por ahora usan las letras que ya trae Android.
 * Para usar otra (por ejemplo Inter): poner el archivo .ttf en app/src/main/res/font/
 * (nombre en minúsculas, ej. inter.ttf) y agregar una línea así:
 *   val inter = Tipografia("inter", "Inter", FontFamily(Font(R.font.inter)))
 */
data class Tipografia(val id: String, val nombre: String, val familia: FontFamily)

object Tipografias {
    val sans = Tipografia("sans", "Sans", FontFamily.SansSerif)
    val condensada = Tipografia("condensada", "Condensada", FontFamily(Typeface.create("sans-serif-condensed", Typeface.NORMAL)))
    val fina = Tipografia("fina", "Fina", FontFamily(Typeface.create("sans-serif-light", Typeface.NORMAL)))

    val todas = listOf(sans, condensada, fina)
    fun porId(id: String) = todas.firstOrNull { it.id == id } ?: sans
}

/** Los colores que usa la pantalla en este momento (ya con el modo noche aplicado). */
data class Tema(
    val fondo: Color,
    val acento: Color,
    val texto: Color,
    val suave: Color,
    val linea: Color,
    val vidrio: Color,
    val familia: FontFamily,
)

fun construirTema(p: Paleta, t: Tipografia, noche: Boolean): Tema {
    // De noche el acento y el texto se apagan un poco para no encandilar.
    val acento = if (noche) lerp(p.acento, p.fondo, 0.3f) else p.acento
    val texto = if (noche) lerp(p.texto, p.fondo, 0.15f) else p.texto
    return Tema(
        fondo = p.fondo,
        acento = acento,
        texto = texto,
        suave = p.suave,
        linea = p.acento.copy(alpha = 0.2f),
        vidrio = p.fondo.copy(alpha = 0.62f),
        familia = t.familia,
    )
}

val LocalTema = staticCompositionLocalOf { construirTema(Paletas.hielo, Tipografias.sans, false) }
