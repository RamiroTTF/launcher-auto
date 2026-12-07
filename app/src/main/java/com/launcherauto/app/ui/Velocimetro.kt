package com.launcherauto.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.launcherauto.app.LauncherViewModel
import com.launcherauto.app.ui.tema.LocalTema

/** Tope de la escala del arco, en km/h. */
private const val ESCALA_MAX = 160f
private const val SEGMENTOS = 30

/** Velocímetro: lo único con estética retro (números de puntos, como los displays de los 80). */
@Composable
fun Velocimetro(vm: LauncherViewModel, alPedirPermiso: () -> Unit) {
    val tema = LocalTema.current
    val kmh by vm.gps.kmh.collectAsStateWithLifecycle()
    val permiso by vm.permisoUbicacion.collectAsStateWithLifecycle()
    val forma = RoundedCornerShape(26.dp)

    Column(
        Modifier
            .clip(forma)
            .background(tema.vidrio)
            .border(1.dp, tema.linea, forma)
            .padding(22.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(Modifier.size(210.dp), contentAlignment = Alignment.Center) {
            val valor = kmh
            Canvas(Modifier.size(210.dp)) {
                dibujarArco(((valor ?: 0) / ESCALA_MAX).coerceIn(0f, 1f), tema.acento, tema.linea)
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val texto = valor?.toString() ?: "--"
                Canvas(Modifier.size(width = (texto.length * 53).dp, height = 62.dp)) {
                    dibujarPuntos(texto, tema.texto)
                }
                Texto("KM/H", 13.sp, color = tema.acento, espaciado = 3.sp)
            }
        }
        if (!permiso) {
            Opcion("Activar GPS", elegida = true, alTocar = alPedirPermiso)
        } else {
            Texto(if (kmh == null) "Buscando señal GPS" else "GPS del celular", 14.sp, color = tema.suave)
        }
    }
}

/** Arco de 270° hecho de segmentos, como en los tableros de LED. */
private fun DrawScope.dibujarArco(fraccion: Float, encendido: Color, apagado: Color) {
    val prendidos = (fraccion * SEGMENTOS).toInt()
    val largo = size.minDimension * 0.085f
    val ancho = size.minDimension * 0.028f
    val centro = Offset(size.width / 2, size.height / 2)
    val radio = size.minDimension / 2 - ancho
    for (i in 0 until SEGMENTOS) {
        val angulo = -135f + i * 270f / (SEGMENTOS - 1)
        rotate(angulo, pivot = centro) {
            drawLine(
                color = if (i < prendidos) encendido else apagado,
                start = Offset(centro.x, centro.y - radio),
                end = Offset(centro.x, centro.y - radio + largo),
                strokeWidth = ancho,
                cap = StrokeCap.Round,
            )
        }
    }
}

/* Números de 5×7 puntos. Cada fila es una línea; "1" = punto prendido. */
private val DIGITOS = mapOf(
    '0' to listOf("01110", "10001", "10011", "10101", "11001", "10001", "01110"),
    '1' to listOf("00100", "01100", "00100", "00100", "00100", "00100", "01110"),
    '2' to listOf("01110", "10001", "00001", "00010", "00100", "01000", "11111"),
    '3' to listOf("11111", "00010", "00100", "00010", "00001", "10001", "01110"),
    '4' to listOf("00010", "00110", "01010", "10010", "11111", "00010", "00010"),
    '5' to listOf("11111", "10000", "11110", "00001", "00001", "10001", "01110"),
    '6' to listOf("00110", "01000", "10000", "11110", "10001", "10001", "01110"),
    '7' to listOf("11111", "00001", "00010", "00100", "01000", "01000", "01000"),
    '8' to listOf("01110", "10001", "10001", "01110", "10001", "10001", "01110"),
    '9' to listOf("01110", "10001", "10001", "01111", "00001", "00010", "01100"),
    '-' to listOf("00000", "00000", "00000", "11111", "00000", "00000", "00000"),
)

private fun DrawScope.dibujarPuntos(texto: String, color: Color) {
    val paso = size.height / 7f
    val radio = paso * 0.38f
    val anchoDigito = paso * 6f
    val inicio = (size.width - texto.length * anchoDigito + paso) / 2f
    texto.forEachIndexed { n, c ->
        val filas = DIGITOS[c] ?: return@forEachIndexed
        for (f in 0 until 7) for (k in 0 until 5) {
            val prendido = filas[f][k] == '1'
            drawCircle(
                color = if (prendido) color else color.copy(alpha = 0.07f),
                radius = radio,
                center = Offset(inicio + n * anchoDigito + k * paso + paso / 2, f * paso + paso / 2),
            )
        }
    }
}
