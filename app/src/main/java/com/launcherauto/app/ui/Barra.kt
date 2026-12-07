package com.launcherauto.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.launcherauto.app.ui.tema.LocalTema

data class ItemBarra(
    val clave: String,
    val etiqueta: String,
    /** Trazo del ícono de línea, o null para mostrar la inicial en un círculo fino. */
    val icono: String?,
    val inicial: String,
    val activo: Boolean,
    val alTocar: () -> Unit,
)

/** Barra translúcida, solo con íconos. Abajo (horizontal) o a la izquierda (vertical). */
@Composable
fun Barra(items: List<ItemBarra>, vertical: Boolean, modifier: Modifier = Modifier) {
    val tema = LocalTema.current
    val forma = RoundedCornerShape(26.dp)
    val contenedor = modifier
        .clip(forma)
        .background(tema.vidrio)
        .border(1.dp, tema.linea, forma)
        .padding(10.dp)

    if (vertical) {
        Column(
            contenedor.fillMaxHeight().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) { items.forEach { BotonBarra(it, vertical = true) } }
    } else {
        Row(
            contenedor.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) { items.forEach { BotonBarra(it, vertical = false) } }
    }
}

@Composable
private fun BotonBarra(item: ItemBarra, vertical: Boolean) {
    val tema = LocalTema.current
    val color = if (item.activo) tema.acento else tema.texto.copy(alpha = 0.75f)
    Box(
        modifier = Modifier
            .size(62.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(if (item.activo) tema.acento.copy(alpha = 0.12f) else Color.Transparent)
            .drawBehind {
                // Marca de la sección activa: rayita abajo o a la izquierda.
                if (item.activo) {
                    val g = 2.dp.toPx()
                    if (vertical) {
                        drawLine(tema.acento, Offset(g / 2, size.height * 0.25f), Offset(g / 2, size.height * 0.75f), g)
                    } else {
                        drawLine(tema.acento, Offset(size.width * 0.25f, size.height - g / 2), Offset(size.width * 0.75f, size.height - g / 2), g)
                    }
                }
            }
            .clickable(onClick = item.alTocar)
            .semantics { contentDescription = item.etiqueta },
        contentAlignment = Alignment.Center,
    ) {
        if (item.icono != null) {
            IconoLinea(item.icono, color, 30.dp)
        } else {
            Box(
                Modifier.size(32.dp).border(1.2.dp, color, CircleShape),
                contentAlignment = Alignment.Center,
            ) { Texto(item.inicial, 15.sp, color = color) }
        }
    }
}
