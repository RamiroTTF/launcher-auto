package com.launcherauto.app.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.launcherauto.app.apps.AppInfo
import com.launcherauto.app.ui.tema.LocalTema

/** Grilla con todas las apps del celular, y el acceso a Configuración. */
@Composable
fun PantallaApps(apps: List<AppInfo>, enAuto: Boolean, alAbrir: (String) -> Unit, alConfigurar: () -> Unit) {
    val tema = LocalTema.current
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(22.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Etiqueta("Apps", color = tema.texto)
            val forma = RoundedCornerShape(14.dp)
            Row(
                Modifier
                    .clip(forma)
                    .border(1.dp, tema.linea, forma)
                    .clickable(onClick = alConfigurar)
                    .heightIn(min = 52.dp)
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                IconoLinea(Iconos.ajustes, tema.acento, 22.dp)
                Etiqueta("Configuración", color = tema.texto)
            }
        }
        if (enAuto && apps.isEmpty()) {
            Texto(
                "Ninguna app del celular está preparada para abrirse en el auto. Las que modifiques con AA Anything van a aparecer acá.",
                17.sp, color = tema.suave, lineas = 3,
            )
            return@Column
        }
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 128.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            items(apps, key = { it.paquete }) { app ->
                val forma = RoundedCornerShape(18.dp)
                Column(
                    Modifier
                        .height(128.dp)
                        .clip(forma)
                        .border(1.dp, tema.linea, forma)
                        .clickable { alAbrir(app.paquete) }
                        .padding(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
                ) {
                    Image(app.icono, contentDescription = null, modifier = Modifier.size(48.dp))
                    Texto(app.nombre, 15.sp, lineas = 2, alineacion = TextAlign.Center)
                }
            }
        }
    }
}
